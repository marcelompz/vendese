//    vendese - Touch Friendly Point Of Sale
//
//    This file is part of vendese (GPLv3). See LICENSE.md.
package com.openbravo.pos.integration;

import com.openbravo.basic.BasicException;
import com.openbravo.data.loader.Session;
import com.openbravo.pos.forms.AppProperties;
import com.openbravo.pos.forms.AppViewConnection;
import java.io.IOException;
import java.sql.Clob;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Background outbox worker: polls {@code INTEGRATION_OUTBOX} on its own
 * session and POSTs each due envelope to OrderFlow. Transient failures
 * (network, 408/429/5xx) retry with exponential backoff up to
 * {@link #MAX_ATTEMPTS}; other 4xx are permanent operator errors and mark
 * the row FAILED without retries. The worker never touches the UI or the
 * till session, and any failure inside a poll cycle only logs — the POS
 * keeps selling offline.
 */
public final class OutboxDispatcher implements Runnable {

    private static final Logger logger = Logger.getLogger("com.openbravo.pos.integration.OutboxDispatcher");

    static final int MAX_ATTEMPTS = 10;
    private static final int BATCH_SIZE = 50;

    private final AppProperties props;
    private final IntegrationConfig config;
    private volatile boolean running;
    private Thread thread;

    public OutboxDispatcher(AppProperties props, IntegrationConfig config) {
        this.props = props;
        this.config = config;
    }

    public void start() {
        running = true;
        // Hilo daemon dedicado con su propia Session: nunca comparte la Session
        // de la UI ni toca Swing; el despacho es independiente del POS.
        thread = new Thread(this, "vendese-integration-outbox");
        thread.setDaemon(true);
        thread.start();
        logger.info("OmniFlow outbox dispatcher started (poll every " + config.getPollSeconds() + "s)");
    }

    public void stop() {
        running = false;
        if (thread != null) {
            thread.interrupt();
        }
    }

    @Override
    public void run() {
        Session session = null;
        try {
            session = AppViewConnection.createSession(props);
            while (running) {
                try {
                    pollOnce(session.getConnection());
                } catch (Exception e) {
                    logger.log(Level.WARNING, "Outbox poll cycle failed; will retry next cycle", e);
                }
                sleepQuietly(config.getPollSeconds() * 1000L);
            }
        } catch (BasicException e) {
            logger.log(Level.SEVERE, "Cannot open outbox session; OmniFlow dispatch disabled", e);
        } finally {
            if (session != null) {
                session.close();
            }
        }
    }

    /** One poll + dispatch pass. Package-private for tests. */
    void pollOnce(Connection conn) throws SQLException, IOException {
        List<Pending> batch = fetchDue(conn);
        for (Pending pending : batch) {
            if (!running) {
                return;
            }
            dispatch(conn, pending);
        }
    }

    private List<Pending> fetchDue(Connection conn) throws SQLException {
        List<Pending> result = new ArrayList<Pending>();
        String sql = "SELECT ID, EVENT_ID, CORRELATION_ID, PAYLOAD, ATTEMPTS FROM INTEGRATION_OUTBOX "
                + "WHERE STATUS = 'PENDING' AND (NEXT_ATTEMPT_AT IS NULL OR NEXT_ATTEMPT_AT <= ?) "
                + "ORDER BY CREATED_AT";
        try {
            String product = conn.getMetaData().getDatabaseProductName();
            if (product != null && product.toLowerCase().contains("postgresql")) {
                sql += " FOR UPDATE SKIP LOCKED";
            }
        } catch (Exception ignored) {
        }
        PreparedStatement ps = conn.prepareStatement(sql);
        try {
            ps.setTimestamp(1, new Timestamp(System.currentTimeMillis()));
            ResultSet rs = ps.executeQuery();
            try {
                while (rs.next() && result.size() < BATCH_SIZE) {
                    Pending pending = new Pending();
                    pending.id = rs.getString(1);
                    pending.eventId = rs.getString(2);
                    pending.correlationId = rs.getString(3);
                    pending.payload = readPayload(rs.getObject(4));
                    pending.attempts = rs.getInt(5);
                    result.add(pending);
                }
            } finally {
                rs.close();
            }
        } finally {
            ps.close();
        }
        return result;
    }

    private void dispatch(Connection conn, Pending pending) throws SQLException {
        Date now = new Date();
        try {
            VendeseHttpClient.Response response = VendeseHttpClient.postEvent(
                    config, pending.payload, pending.correlationId);
            if (response.status >= 200 && response.status < 300) {
                markSent(conn, pending, now);
            } else if (isTransient(response.status)) {
                scheduleRetry(conn, pending, now,
                        "HTTP " + response.status + ": " + snippet(response.body));
            } else {
                markFailed(conn, pending, now,
                        "HTTP " + response.status + ": " + snippet(response.body));
            }
        } catch (IOException e) {
            scheduleRetry(conn, pending, now, e.toString());
        }
    }

    private void markSent(Connection conn, Pending pending, Date now) throws SQLException {
        PreparedStatement ps = conn.prepareStatement(
                "UPDATE INTEGRATION_OUTBOX SET STATUS = 'SENT', UPDATED_AT = ?, LAST_ERROR = NULL "
                + "WHERE ID = ?");
        try {
            ps.setTimestamp(1, new Timestamp(now.getTime()));
            ps.setString(2, pending.id);
            ps.executeUpdate();
        } finally {
            ps.close();
        }
    }

    private void markFailed(Connection conn, Pending pending, Date now, String error) throws SQLException {
        PreparedStatement ps = conn.prepareStatement(
                "UPDATE INTEGRATION_OUTBOX SET STATUS = 'FAILED', UPDATED_AT = ?, LAST_ERROR = ? "
                + "WHERE ID = ?");
        try {
            ps.setTimestamp(1, new Timestamp(now.getTime()));
            ps.setString(2, truncate(error));
            ps.setString(3, pending.id);
            ps.executeUpdate();
        } finally {
            ps.close();
        }
        logger.log(Level.WARNING, "OmniFlow event {0} permanently rejected: {1}",
                new Object[]{pending.eventId, truncate(error)});
    }

    private void scheduleRetry(Connection conn, Pending pending, Date now, String error) throws SQLException {
        int attempts = pending.attempts + 1;
        String status = attempts >= MAX_ATTEMPTS ? "DEAD" : "PENDING";
        Timestamp next = new Timestamp(now.getTime() + backoffMillis(attempts));
        PreparedStatement ps = conn.prepareStatement(
                "UPDATE INTEGRATION_OUTBOX SET STATUS = ?, ATTEMPTS = ?, NEXT_ATTEMPT_AT = ?, "
                + "UPDATED_AT = ?, LAST_ERROR = ? WHERE ID = ?");
        try {
            ps.setString(1, status);
            ps.setInt(2, attempts);
            ps.setTimestamp(3, next);
            ps.setTimestamp(4, new Timestamp(now.getTime()));
            ps.setString(5, truncate(error));
            ps.setString(6, pending.id);
            ps.executeUpdate();
        } finally {
            ps.close();
        }
        logger.log(Level.WARNING, "OmniFlow event {0} retry {1}/{2} at {3}: {4}",
                new Object[]{pending.eventId, attempts, MAX_ATTEMPTS, next, truncate(error)});
    }

    static boolean isTransient(int status) {
        return status == 408 || status == 429 || status >= 500;
    }

    /** Exponential backoff: 30s, 1m, 2m, 4m... capped at 1h. */
    static long backoffMillis(int attempts) {
        long seconds = 30L * (1L << Math.min(Math.max(attempts - 1, 0), 7));
        return Math.min(seconds, 3600L) * 1000L;
    }

    private static String readPayload(Object value) throws SQLException {
        if (value == null) {
            return null;
        }
        if (value instanceof Clob) {
            Clob clob = (Clob) value;
            long length = clob.length();
            return clob.getSubString(1L, (int) Math.min(length, Integer.MAX_VALUE));
        }
        return value.toString();
    }

    private static String snippet(String body) {
        return body == null ? "" : body.replace('\n', ' ').trim();
    }

    private static String truncate(String value) {
        return value == null ? null : (value.length() > 512 ? value.substring(0, 512) : value);
    }

    private void sleepQuietly(long millis) {
        try {
            Thread.sleep(millis);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    private static final class Pending {
        String id;
        String eventId;
        String correlationId;
        String payload;
        int attempts;
    }
}
