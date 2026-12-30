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
import java.util.List;
import java.util.Properties;

/**
 * E2E mínimo: sincroniza el catálogo incremental desde el backend de OrderFlow
 * configurable y verifica que las entradas quedan en {@code EXTERNAL_ENTITY_MAP}.
 *
 * <p>Uso (variables de entorno con valores por defecto para localhost):</p>
 * <pre>
 *   VENDESE_API_URL            http://127.0.0.1:3010
 *   VENDESE_TENANT_ID          11111111-1111-4111-8111-111111111111
 *   VENDESE_API_KEY            e2e-vendese-local-key-20261216
 * </pre>
 *
 * <p>Compilar y ejecutar con {@code scripts/e2e/run-e2e.sh}. Sale 0 si la
 * sincronización devuelve &gt;0 entidades y la tabla de mapeo está poblada.</p>
 */
public final class E2ECatalog {

    public static void main(String[] args) throws Exception {
        String apiUrl = get("VENDESE_API_URL", "http://127.0.0.1:3010");
        String tenantId = get("VENDESE_TENANT_ID", "11111111-1111-4111-8111-111111111111");
        String apiKey = get("VENDESE_API_KEY", "e2e-vendese-local-key-20261216");
        String terminalId = get("VENDESE_TERMINAL_ID", "e2e-terminal");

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
            props.put("omniflow.poll.seconds", "30");
            AppProperties ap = new StubProps(props);
            IntegrationConfig config = IntegrationConfig.load(ap);
            IntegrationConfig.activate(config);
            System.out.println("enabled: " + config.isEnabled() + " url=" + apiUrl);

            CatalogSync.SyncResult result = CatalogSync.sync(session, null);
            System.out.println("sync result: count=" + result.count
                    + " nextCursor=" + result.nextCursor + " hasMore=" + result.hasMore);

            int mapped = countRows(session, "SELECT COUNT(*) FROM EXTERNAL_ENTITY_MAP");
            System.out.println("external_entity_map entries: " + mapped);

            boolean ok = result.count > 0 && mapped > 0;
            System.out.println(ok ? "E2E CATALOG OK" : "E2E CATALOG FAIL");
            IntegrationConfig.activate(null);
            System.exit(ok ? 0 : 1);
        } finally {
            session.close();
            IntegrationConfig.activate(null);
        }
    }

    private static int countRows(Session session, String sql) throws Exception {
        Object[] row = (Object[]) new StaticSentence(session, sql,
                new SerializerWriteBasic(new Datas[]{}),
                new SerializerReadBasic(new Datas[]{Datas.INT})).find(new Object[]{});
        return ((Number) row[0]).intValue();
    }

    private static String get(String key, String defaultValue) {
        String value = System.getenv(key);
        return (value == null || value.trim().isEmpty()) ? defaultValue : value;
    }

    static final class StubProps implements AppProperties {
        private final Properties values;
        StubProps(Properties v) { this.values = v; }
        public java.io.File getConfigFile() { return null; }
        public String getHost() { return values.getProperty("machine.hostname", "test-host"); }
        public String getProperty(String key) { return values.getProperty(key); }
    }
}
