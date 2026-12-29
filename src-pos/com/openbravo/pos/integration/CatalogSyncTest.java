//    vendese - Touch Friendly Point Of Sale
//
//    This file is part of vendese (GPLv3). See LICENSE.md.
package com.openbravo.pos.integration;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import com.openbravo.basic.BasicException;
import com.openbravo.data.loader.BatchSentenceResource;
import com.openbravo.data.loader.Datas;
import com.openbravo.data.loader.PreparedSentence;
import com.openbravo.data.loader.SerializerReadBasic;
import com.openbravo.data.loader.SerializerWriteBasic;
import com.openbravo.data.loader.Session;
import com.openbravo.data.loader.StaticSentence;
import com.openbravo.pos.forms.AppProperties;
import java.io.File;
import java.util.List;
import java.util.Properties;
import org.junit.Test;

/**
 * Pruebas de sincronización incremental de catálogo (OmniFlow Fase 3).
 * Usa servidor HTTP embebido para simular el feed de cambios de OmniFlow
 * sin dependencia de red externa.
 */
public class CatalogSyncTest {

    private static final String CATALOG_JSON = "{\"categories\":[{\"external_id\":\"cat-ext-1\",\"name\":\"Bebidas\",\"cat_show_name\":1}],"
        + "\"products\":[{\"external_id\":\"prod-ext-1\",\"name\":\"Coca Cola\",\"reference\":\"REF-001\",\"code\":\"CODE-001\","
        + "\"category_external_id\":\"cat-ext-1\",\"price_buy\":0.5,\"price_sell\":1.5}],"
        + "\"taxes\":[{\"external_id\":\"tax-ext-1\",\"name\":\"IVA 10\",\"rate\":0.10}]}";

    private static Properties testProps(String baseUrl) {
        Properties props = new Properties();
        props.put("omniflow.enabled", "true");
        props.put("omniflow.api.url", baseUrl);
        props.put("omniflow.tenant.id", "tenant-test");
        props.put("omniflow.api.key", "test-key");
        props.put("omniflow.poll.seconds", "30");
        return props;
    }

    @Test
    public void syncAplicaCategoriaProductoYImpuesto() throws Exception {
        try (StubServer server = new StubServer(200, CATALOG_JSON)) {
            Properties props = testProps(server.baseUrl());
            IntegrationConfig config = IntegrationConfig.load(new StubProps(props));
            IntegrationConfig.activate(config);

            Session session = newSession();
            try {
                CatalogSync.SyncResult _r = CatalogSync.sync(session, null);
                int synced = _r.count;
                assertEquals(3, synced);

                // Categoría creada
                assertEquals(1, countRows(session,
                        "SELECT COUNT(*) FROM CATEGORIES WHERE NAME = 'Bebidas'"));

                // Producto creado con categoría vinculada
                assertEquals(1, countRows(session,
                        "SELECT COUNT(*) FROM PRODUCTS WHERE NAME = 'Coca Cola' AND PRICESELL = 1.5"));

                // Impuesto creado
                assertEquals(1, countRows(session,
                        "SELECT COUNT(*) FROM TAXES WHERE NAME = 'IVA 10' AND RATE = 0.10"));

                // EXTERNAL_ENTITY_MAP tiene 3 entradas
                assertEquals(3, countRows(session, "SELECT COUNT(*) FROM EXTERNAL_ENTITY_MAP"));

            } finally {
                session.close();
                IntegrationConfig.activate(null);
            }
        }
    }

    @Test
    public void syncConServidorNoDisponibleDevuelveMenosUno() throws Exception {
        Properties props = testProps("http://127.0.0.1:9");
        IntegrationConfig config = IntegrationConfig.load(new StubProps(props));
        IntegrationConfig.activate(config);

        Session session = newSession();
        try {
            CatalogSync.SyncResult _r2 = CatalogSync.sync(session, null);
            int result = _r2.count;
            assertTrue("Esperaba -1 por error de red", result == -1);
        } finally {
            session.close();
            IntegrationConfig.activate(null);
        }
    }

    private static Session newSession() throws Exception {
        Class.forName("org.sqlite.JDBC");
        Session session = new Session("jdbc:sqlite::memory:", "", "");
        BatchSentenceResource batch = new BatchSentenceResource(session,
                "/com/openbravo/pos/scripts/SQLite-create.sql");
        batch.putParameter("APP_ID", "vendese");
        batch.putParameter("APP_NAME", "vendese");
        batch.putParameter("APP_VERSION", "3.93.0");
        List<Object> errors = batch.list();
        assertTrue("Errores al crear esquema SQLite: " + errors, errors.isEmpty());
        return session;
    }

    private static int countRows(Session session, String sql) throws BasicException {
        Object[] row = (Object[]) new StaticSentence(session, sql,
                new SerializerWriteBasic(new Datas[]{}),
                new SerializerReadBasic(new Datas[]{Datas.INT}))
                .find(new Object[]{});
        return ((Number) row[0]).intValue();
    }

    static final class StubServer implements AutoCloseable {
        private final com.sun.net.httpserver.HttpServer server;

        StubServer(int status, String body) throws Exception {
            server = com.sun.net.httpserver.HttpServer.create(new java.net.InetSocketAddress("127.0.0.1", 0), 0);
            server.createContext("/", exchange -> {
                byte[] bytes = body.getBytes(java.nio.charset.StandardCharsets.UTF_8);
                exchange.sendResponseHeaders(status, bytes.length);
                exchange.getResponseBody().write(bytes);
                exchange.getResponseBody().close();
            });
            server.start();
        }

        String baseUrl() {
            return "http://127.0.0.1:" + server.getAddress().getPort();
        }

        @Override
        public void close() {
            server.stop(0);
        }
    }

    static final class StubProps implements AppProperties {
        private final Properties values;

        StubProps(Properties values) {
            this.values = values;
        }

        @Override
        public File getConfigFile() {
            return null;
        }

        @Override
        public String getHost() {
            return values.getProperty("machine.hostname", "test-host");
        }

        @Override
        public String getProperty(String key) {
            return values.getProperty(key);
        }
    }
}
