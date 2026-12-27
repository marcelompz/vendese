//    vendese - Touch Friendly Point Of Sale
//
//    This file is part of vendese (GPLv3). See LICENSE.md.
package com.openbravo.pos.integration;

import com.openbravo.basic.BasicException;
import com.openbravo.data.loader.DataParams;
import com.openbravo.data.loader.PreparedSentence;
import com.openbravo.data.loader.SerializerWriteParams;
import com.openbravo.data.loader.Session;
import com.openbravo.pos.ticket.TicketInfo;
import java.sql.Connection;
import java.sql.Statement;
import java.util.Date;
import java.util.UUID;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Transactional outbox writer. Rows are inserted with the POS session so
 * they commit (or roll back) together with the sale / cash close that
 * originated them, inside the caller's transaction.
 *
 * <p>Offline-first rule: when the integration is not enabled this is a
 * no-op. When it is enabled but the insert fails (for example the table
 * has not been created by the upgrade script yet) the failure is logged
 * loudly but never propagated: a missing integration row must not block
 * a sale at the till. The dispatcher drains whatever was written.</p>
 */
public final class OutboxWriter {

    private static final Logger logger = Logger.getLogger("com.openbravo.pos.integration.OutboxWriter");

    private OutboxWriter() {
    }

    public static void enqueueSaleCompleted(Session session, final TicketInfo ticket) {
        enqueue(session, IntegrationEventFactory.SALE_COMPLETED, new EnvelopeSupplier() {
            @Override
            public String build() {
                return IntegrationEventFactory.saleCompleted(ticket, IntegrationConfig.current());
            }
        });
    }

    public static void enqueueSaleVoided(Session session, final TicketInfo ticket) {
        enqueue(session, IntegrationEventFactory.SALE_VOIDED, new EnvelopeSupplier() {
            @Override
            public String build() {
                return IntegrationEventFactory.saleVoided(ticket, IntegrationConfig.current());
            }
        });
    }

    public static void enqueueShiftOpened(Session session, final String posSessionId, final String host, final Date openedAt) {
        enqueue(session, IntegrationEventFactory.SHIFT_OPENED, new EnvelopeSupplier() {
            @Override
            public String build() {
                return IntegrationEventFactory.shiftOpened(posSessionId, host, openedAt, IntegrationConfig.current());
            }
        });
    }

    public static void enqueueShiftClosed(Session session, final String posSessionId, final String host, final Date closedAt) {
        enqueue(session, IntegrationEventFactory.SHIFT_CLOSED, new EnvelopeSupplier() {
            @Override
            public String build() {
                return IntegrationEventFactory.shiftClosed(posSessionId, host, closedAt, IntegrationConfig.current());
            }
        });
    }

    private interface EnvelopeSupplier {
        String build();
    }

    private static void enqueue(Session session, final String eventType, EnvelopeSupplier supplier) {
        final IntegrationConfig config = IntegrationConfig.current();
        if (session == null || config == null || !config.isEnabled()) {
            return;
        }
        try {
            final Connection conn = session.getConnection();
            final boolean postgres = isPostgres(conn);
            if (postgres) {
                statement(conn, "SAVEPOINT outbox_enqueue");
            }
            try {
                final String envelope = supplier.build();
            final Date now = new Date();
            new PreparedSentence(session,
                    "INSERT INTO INTEGRATION_OUTBOX "
                    + "(ID, EVENT_ID, IDEMPOTENCY_KEY, EVENT_TYPE, TENANT_ID, TERMINAL_ID, "
                    + "CORRELATION_ID, PAYLOAD, STATUS, ATTEMPTS, CREATED_AT, UPDATED_AT) "
                    + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, 'PENDING', 0, ?, ?)",
                    SerializerWriteParams.INSTANCE)
                    .exec(new DataParams() {
                        @Override
                        public void writeValues() throws BasicException {
                            setString(1, UUID.randomUUID().toString());
                            setString(2, extract(envelope, "event_id"));
                            setString(3, extract(envelope, "idempotency_key"));
                            setString(4, eventType);
                            setString(5, config.getTenantId());
                            setString(6, config.getTerminalId());
                            setString(7, extract(envelope, "correlation_id"));
                            setString(8, envelope);
                            setTimestamp(9, now);
                            setTimestamp(10, now);
                        }
                    });
            } catch (Exception e) {
                if (postgres) {
                    try {
                        statement(conn, "ROLLBACK TO SAVEPOINT outbox_enqueue");
                    } catch (Exception ignored) {
                    }
                }
                throw e;
            } finally {
                if (postgres) {
                    try {
                        statement(conn, "RELEASE SAVEPOINT outbox_enqueue");
                    } catch (Exception ignored) {
                    }
                }
            }
        } catch (Exception e) {
            // Never let the integration break a sale (offline-first).
            logger.log(Level.SEVERE, "Cannot enqueue " + eventType
                    + " in INTEGRATION_OUTBOX (sale continues without the event)", e);
        }
    }


    private static boolean isPostgres(Connection conn) {
        try {
            String product = conn.getMetaData().getDatabaseProductName();
            return product != null && product.toLowerCase().contains("postgresql");
        } catch (Exception e) {
            return false;
        }
    }

    private static void statement(Connection conn, String sql) throws Exception {
        Statement st = conn.createStatement();
        try {
            st.execute(sql);
        } finally {
            st.close();
        }
    }

    /** Minimal field extraction for values this factory just generated (quoted, no escapes inside ids). */
    static String extract(String json, String field) {
        String needle = "\"" + field + "\":\"";
        int start = json.indexOf(needle);
        if (start < 0) {
            return null;
        }
        int valueStart = start + needle.length();
        int valueEnd = json.indexOf('"', valueStart);
        return valueEnd < 0 ? null : json.substring(valueStart, valueEnd);
    }
}
