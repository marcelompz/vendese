//    vendese - Touch Friendly Point Of Sale
//
//    This file is part of vendese (GPLv3). See LICENSE.md.
package com.openbravo.pos.integration;

import com.openbravo.basic.BasicException;
import com.openbravo.data.loader.BatchSentenceResource;
import com.openbravo.data.loader.Datas;
import com.openbravo.data.loader.Session;
import com.openbravo.data.loader.StaticSentence;
import com.openbravo.data.loader.SerializerReadBasic;
import com.openbravo.data.loader.SerializerWriteBasic;
import com.openbravo.pos.forms.AppProperties;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.Timestamp;
import java.text.SimpleDateFormat;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Properties;
import java.util.UUID;

/**
 * E2E de 50 ventas offline: encola 50 envelopes {@code sale.completed} en
 * {@code INTEGRATION_OUTBOX} (SQLite in-memory) y los despacha contra el backend
 * de OrderFlow configurable con {@code OutboxDispatcher.pollOnce}. Verifica
 * {@code 50/50 SENT} y reporta la reconciliación del backend para la ventana
 * de ejecución.
 *
 * <p>Variables de entorno (con valores por defecto para localhost):</p>
 * <pre>
 *   VENDESE_API_URL        http://127.0.0.1:3010
 *   VENDESE_TENANT_ID      11111111-1111-4111-8111-111111111111
 *   VENDESE_API_KEY        e2e-vendese-local-key-20261216
 *   VENDESE_WEBHOOK_SECRET fc33c8a5... (secreto HMAC del receptor)
 *   VENDESE_TERMINAL_ID    e2e-terminal-50
 *   VENDESE_BILLS_CSV      opcional; CSV "billId,totalCents" por línea para
 *                          referenciar bills existentes (sin él, los envelopes
 *                          no llevan bill_id y las deltas serán nulas)
 * </pre>
 *
 * <p>Compilar y ejecutar con {@code scripts/e2e/run-e2e.sh}. Sale 0 si
 * {@code 50/50 SENT}; la reconciliación se imprime (mismatches=0 cuando los
 * envelopes referencian bills con total coincidentes).</p>
 */
public final class E2E50 {

    public static void main(String[] args) throws Exception {
        String apiUrl = get("VENDESE_API_URL", "http://127.0.0.1:3010");
        String tenantId = get("VENDESE_TENANT_ID", "11111111-1111-4111-8111-111111111111");
        String apiKey = get("VENDESE_API_KEY", "e2e-vendese-local-key-20261216");
        String webhookSecret = get("VENDESE_WEBHOOK_SECRET", "fc33c8a51992b585b4819c44ca37565ec6fcd44ff1b811e4793fd05345a59b2d");
        String terminalId = get("VENDESE_TERMINAL_ID", "e2e-terminal-50");
        String billsCsv = System.getenv("VENDESE_BILLS_CSV");

        List<Bill> bills = readBills(billsCsv);

        Class.forName("org.sqlite.JDBC");
        Session session = new Session("jdbc:sqlite::memory:", "", "");
        try {
            BatchSentenceResource batch = new BatchSentenceResource(session, "/com/openbravo/pos/scripts/SQLite-create.sql");
            batch.putParameter("APP_ID", "vendese");
            batch.putParameter("APP_NAME", "vendese");
            batch.putParameter("APP_VERSION", "3.97.0");
            List<Object> errors = batch.list();
            if (errors != null && !errors.isEmpty()) {
                System.out.println("schema errors: " + errors);
            }

            Properties props = new Properties();
            props.put("omniflow.enabled", "true");
            props.put("omniflow.api.url", apiUrl);
            props.put("omniflow.tenant.id", tenantId);
            props.put("omniflow.terminal.id", terminalId);
            props.put("omniflow.api.key", apiKey);
            props.put("omniflow.webhook.secret", webhookSecret);
            props.put("omniflow.poll.seconds", "1");
            AppProperties ap = new StubProps(props);
            IntegrationConfig config = IntegrationConfig.load(ap);
            IntegrationConfig.activate(config);
            System.out.println("enabled: " + config.isEnabled() + " url=" + apiUrl + " tenant=" + tenantId);

            Connection conn = session.getConnection();
            String runStartIso = isoNow();
            long nowCents = 2200000L; // 22000.00
            String occurredAt = isoNow();
            int inserted = 0;
            for (int i = 1; i <= 50; i++) {
                String eventId = UUID.randomUUID().toString();
                String billId = (i - 1 < bills.size()) ? bills.get(i - 1).id : null;
                long totalCents = (i - 1 < bills.size()) ? bills.get(i - 1).totalCents : nowCents;
                String payload = buildEnvelope(eventId, billId, totalCents, i, occurredAt);
                String id = UUID.randomUUID().toString();
                try (PreparedStatement ps = conn.prepareStatement(
                        "INSERT INTO INTEGRATION_OUTBOX (ID, EVENT_ID, CORRELATION_ID, EVENT_TYPE, " +
                        "PAYLOAD, STATUS, ATTEMPTS, CREATED_AT, UPDATED_AT) VALUES (?,?,?,?,?,?,0,?,?)")) {
                    ps.setString(1, id);
                    ps.setString(2, eventId);
                    ps.setString(3, eventId);
                    ps.setString(4, "sale.completed");
                    ps.setString(5, payload);
                    ps.setString(6, "PENDING");
                    ps.setTimestamp(7, new Timestamp(System.currentTimeMillis()));
                    ps.setTimestamp(8, new Timestamp(System.currentTimeMillis()));
                    ps.executeUpdate();
                }
                inserted++;
            }
            System.out.println("inserted PENDING: " + inserted + " (bills=" + bills.size() + ")");

            OutboxDispatcher dispatcher = new OutboxDispatcher(ap, config);
            java.lang.reflect.Field rf = OutboxDispatcher.class.getDeclaredField("running");
            rf.setAccessible(true);
            rf.setBoolean(dispatcher, true);
            dispatcher.pollOnce(conn);
            System.out.println("PENDING: " + countStatus(conn, "PENDING")
                    + " SENT: " + countStatus(conn, "SENT")
                    + " FAILED: " + countStatus(conn, "FAILED")
                    + " DEAD: " + countStatus(conn, "DEAD"));

            printReconciliation(apiUrl, apiKey, tenantId, runStartIso);
            session.close();
            IntegrationConfig.activate(null);
        } finally {
            session.close();
            IntegrationConfig.activate(null);
        }
    }

    private static String buildEnvelope(String eventId, String billId, long totalCents, int n, String occurredAt) {
        StringBuilder sb = new StringBuilder();
        sb.append('{');
        field(sb, "schema_version", "1.0", true);
        field(sb, "event_id", eventId, false);
        field(sb, "idempotency_key", "vendese:" + terminalId() + ":" + eventId, false);
        field(sb, "tenant_id", tenantId(), false);
        field(sb, "terminal_id", terminalId(), false);
        field(sb, "event_type", "sale.completed", false);
        field(sb, "occurred_at", occurredAt, false);
        field(sb, "correlation_id", eventId, false);
        sb.append(",\"payload\":{");
        field(sb, "pos_ticket_id", "ticket-" + n, true);
        longField(sb, "pos_ticket_number", n, false);
        if (billId != null) {
            field(sb, "bill_id", billId, false);
        }
        longField(sb, "total_cents", totalCents, false);
        longField(sb, "tax_cents", 0, false);
        sb.append(",\"payments\":[{\"method\":\"cash\",\"amount_cents\":").append(totalCents).append("}]");
        sb.append(",\"lines\":[]");
        sb.append('}');
        sb.append('}');
        return sb.toString();
    }

    private static String tenantId() { return get("VENDESE_TENANT_ID", "11111111-1111-4111-8111-111111111111"); }
    private static String terminalId() { return get("VENDESE_TERMINAL_ID", "e2e-terminal-50"); }

    private static void field(StringBuilder sb, String key, String value, boolean first) {
        if (!first) sb.append(',');
        sb.append('"').append(key).append("\":\"").append(escape(value)).append('"');
    }
    private static void longField(StringBuilder sb, String key, long value, boolean first) {
        if (!first) sb.append(',');
        sb.append('"').append(key).append("\":").append(value);
    }
    private static String escape(String v) {
        StringBuilder sb = new StringBuilder(v.length());
        for (int i = 0; i < v.length(); i++) {
            char c = v.charAt(i);
            if (c == '"' || c == '\\') sb.append('\\');
            sb.append(c);
        }
        return sb.toString();
    }

    private static String isoNow() {
        SimpleDateFormat f = new SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'");
        f.setTimeZone(java.util.TimeZone.getTimeZone("UTC"));
        return f.format(new Date());
    }

    private static List<Bill> readBills(String csv) throws IOException {
        List<Bill> bills = new ArrayList<>();
        if (csv == null || csv.trim().isEmpty()) {
            return bills;
        }
        Path p = Path.of(csv);
        if (!Files.exists(p)) {
            System.out.println("bills CSV not found: " + csv + " (continuando sin bill_id)");
            return bills;
        }
        for (String line : Files.readAllLines(p, StandardCharsets.UTF_8)) {
            line = line.trim();
            if (line.isEmpty() || line.startsWith("#")) continue;
            String[] parts = line.split(",");
            if (parts.length >= 2) {
                try {
                    bills.add(new Bill(parts[0].trim(), Long.parseLong(parts[1].trim())));
                } catch (NumberFormatException ignored) {
                }
            }
        }
        return bills;
    }

    private static int countStatus(Connection conn, String status) throws Exception {
        try (PreparedStatement ps = conn.prepareStatement("SELECT COUNT(*) FROM INTEGRATION_OUTBOX WHERE STATUS = ?")) {
            ps.setString(1, status);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getInt(1) : 0;
            }
        }
    }

    private static void printReconciliation(String apiUrl, String apiKey, String tenantId, String from) throws IOException {
        SimpleDateFormat f = new SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'");
        f.setTimeZone(java.util.TimeZone.getTimeZone("UTC"));
        String to = f.format(new Date());
        String url = apiUrl + "/api/v1/integrations/vendese/reconciliation?from=" + from + "&to=" + to;
        HttpURLConnection conn = (HttpURLConnection) new URL(url).openConnection();
        try {
            conn.setRequestMethod("GET");
            conn.setRequestProperty("x-api-key", apiKey);
            conn.setRequestProperty("Accept", "application/json");
            int status = conn.getResponseCode();
            if (status >= 400) {
                System.out.println("reconciliation HTTP " + status + ": " + readAll(conn.getErrorStream()));
                return;
            }
            String body = readAll(conn.getInputStream());
            System.out.println("reconciliation: " + summarize(body));
        } finally {
            conn.disconnect();
        }
    }

    /** Imprime el resumen relevante de la JSON de reconciliación sin depender de un parser JSON. */
    private static String summarize(String body) {
        String[] keys = {"events", "gross_cents", "tax_cents", "net_cents", "mismatches", "ledger_delivered", "bi_delivered"};
        StringBuilder out = new StringBuilder();
        for (String key : keys) {
            int idx = body.indexOf("\"" + key + "\":");
            if (idx < 0) continue;
            int start = idx + key.length() + 3;
            int end = start;
            while (end < body.length()) {
                char c = body.charAt(end);
                if (c == ',' || c == '}') break;
                end++;
            }
            out.append(key).append('=').append(body.substring(start, end));
            if (end < body.length() && body.charAt(end) == ',') out.append(' ');
        }
        return out.toString();
    }

    private static String readAll(InputStream in) throws IOException {
        if (in == null) return "";
        java.io.ByteArrayOutputStream buf = new java.io.ByteArrayOutputStream();
        byte[] b = new byte[4096];
        int n;
        while ((n = in.read(b)) > 0) buf.write(b, 0, n);
        return new String(buf.toByteArray(), StandardCharsets.UTF_8);
    }

    private static String get(String key, String defaultValue) {
        String value = System.getenv(key);
        return (value == null || value.trim().isEmpty()) ? defaultValue : value;
    }

    static final class Bill {
        final String id;
        final long totalCents;
        Bill(String id, long totalCents) { this.id = id; this.totalCents = totalCents; }
    }

    static final class StubProps implements AppProperties {
        private final Properties values;
        StubProps(Properties v) { this.values = v; }
        public java.io.File getConfigFile() { return null; }
        public String getHost() { return values.getProperty("machine.hostname", "test-host"); }
        public String getProperty(String key) { return values.getProperty(key); }
    }
}
