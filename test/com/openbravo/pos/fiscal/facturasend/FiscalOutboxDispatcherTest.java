//    vendese - Touch Friendly Point Of Sale
//
//    This file is part of vendese (GPLv3). See LICENSE.md.
//
//    Pruebas del dispatcher de outbox fiscal FacturaSend: sondeo de estado,
//    descarga de KuDE y tolerancia a endpoints no disponibles.

package com.openbravo.pos.fiscal.facturasend;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

import com.openbravo.basic.BasicException;
import com.openbravo.data.loader.BatchSentenceResource;
import com.openbravo.data.loader.Datas;
import com.openbravo.data.loader.PreparedSentence;
import com.openbravo.data.loader.SerializerReadBasic;
import com.openbravo.data.loader.SerializerWriteBasic;
import com.openbravo.data.loader.Session;
import com.openbravo.data.loader.StaticSentence;
import com.openbravo.pos.forms.AppProperties;
import com.sun.net.httpserver.HttpServer;
import java.io.File;
import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.junit.Test;

/**
 * Pruebas de FiscalOutboxDispatcher: sondeo de estado, descarga de KuDE y
 * reprogramacion cuando el endpoint no esta disponible.
 */
public class FiscalOutboxDispatcherTest {

    private static final String CDC_TEST = "01801206405001002000000122026122718419366395";

    private static FacturaSendConfig testConfig(String baseUrl) {
        Map<String, String> props = new HashMap<String, String>();
        props.put("facturasend.enabled", "true");
        props.put("facturasend.api.url", baseUrl);
        props.put("facturasend.tenant.id", "tenant-test");
        props.put("facturasend.tenant.inpath", "false");
        props.put("facturasend.api.key", "test-key");
        props.put("facturasend.establishment", "1");
        props.put("facturasend.point", "001");
        props.put("facturasend.poll.seconds", "30");
        props.put("facturasend.max.attempts", "3");
        return FacturaSendConfig.load(new StubProps(props));
    }

    @Test
    public void getDeKudeIntentaConexionAlHostConfigurado() {
        FacturaSendConfig config = testConfig("http://127.0.0.1:9");
        try {
            FacturaSendClient.getDeKude(config, CDC_TEST);
            fail("Esperaba IOException porque el puerto no esta escuchando");
        } catch (IOException expected) {
            assertNotNull("La excepcion de red no debe ser nula", expected.getMessage());
        }
    }

    @Test
    public void getDeKudeUsaRutaConCdc() throws Exception {
        try (StubServer server = new StubServer("Aprobado", "<kude>ok</kude>")) {
            FacturaSendConfig config = testConfig(server.baseUrl());
            FacturaSendClient.Response response = FacturaSendClient.getDeKude(config, CDC_TEST);
            assertEquals(200, response.status);
            assertEquals("<kude>ok</kude>", response.body);
            assertEquals(1, server.paths.size());
            assertEquals("/de/kude/" + CDC_TEST, server.paths.get(0));
        }
    }

    @Test
    public void pollStatusAprobadoDescargaYGuardaKude() throws Exception {
        FacturaSendConfig config;
        try (StubServer server = new StubServer("Aprobado", "<kude>generado</kude>")) {
            config = testConfig(server.baseUrl());
            FacturaSendConfig previous = FacturaSendConfig.current();
            FacturaSendConfig.activate(config);
            Session session = newSession();
            try {
                String documentId = "doc-test-kude-001";
                Date now = new Date();
                insertGeneratedDocument(session, documentId, CDC_TEST,
                        new Timestamp(now.getTime() - 60000L), null);

                new FiscalOutboxDispatcher().pollDocumentStatus(session, config, now);

                Object[] doc = loadDocument(session, documentId);
                assertEquals("APPROVED", doc[0]);
                assertEquals("<kude>generado</kude>", doc[1]);
                assertTrue("Debe consultar estado y KuDE",
                        server.paths.contains("/de/estado/" + CDC_TEST));
                assertTrue("Debe descargar KuDE",
                        server.paths.contains("/de/kude/" + CDC_TEST));
            } finally {
                session.close();
                FacturaSendConfig.activate(previous);
            }
        }
    }

    @Test
    public void pollStatusAprobadoConKudeExistenteNoLoReescribe() throws Exception {
        FacturaSendConfig config;
        try (StubServer server = new StubServer("Aprobado", "<kude>nuevo</kude>")) {
            config = testConfig(server.baseUrl());
            FacturaSendConfig previous = FacturaSendConfig.current();
            FacturaSendConfig.activate(config);
            Session session = newSession();
            try {
                String documentId = "doc-test-kude-002";
                Date now = new Date();
                insertGeneratedDocument(session, documentId, CDC_TEST,
                        new Timestamp(now.getTime() - 60000L), "<kude>ya-guardado</kude>");

                new FiscalOutboxDispatcher().pollDocumentStatus(session, config, now);

                Object[] doc = loadDocument(session, documentId);
                assertEquals("APPROVED", doc[0]);
                assertEquals("<kude>ya-guardado</kude>", doc[1]);
                assertTrue("Debe consultar estado",
                        server.paths.contains("/de/estado/" + CDC_TEST));
                assertTrue("No debe volver a descargar KuDE",
                        !server.paths.contains("/de/kude/" + CDC_TEST));
            } finally {
                session.close();
                FacturaSendConfig.activate(previous);
            }
        }
    }

    @Test
    public void dispatchadorNoFallaConEndpointsNoDisponibles() throws Exception {
        FacturaSendConfig config = testConfig("http://127.0.0.1:9");
        FacturaSendConfig previous = FacturaSendConfig.current();
        FacturaSendConfig.activate(config);
        Session session = newSession();
        try {
            String documentId = "doc-test-kude-003";
            Date now = new Date();
            insertGeneratedDocument(session, documentId, CDC_TEST,
                    new Timestamp(now.getTime() - 60000L), null);

            new FiscalOutboxDispatcher().pollDocumentStatus(session, config, now);

            Object[] doc = loadDocument(session, documentId);
            assertEquals("GENERATED", doc[0]);
        } finally {
            session.close();
            FacturaSendConfig.activate(previous);
        }
    }

    private static void insertGeneratedDocument(Session session, String documentId, String cdc,
            Timestamp nextPoll, String kude) throws BasicException {
        Timestamp now = new Timestamp(System.currentTimeMillis());
        new PreparedSentence(session
                , "INSERT INTO FE_DOCUMENT (ID, TENANT_ID, ENVIRONMENT, DRAFT, TICKET_ID, TICKET_TYPE, "
                + "DOC_TYPE, ESTABLECIMIENTO, PUNTO, SERIE, DOC_NUMBER, NUMBER_TEXT, CDC, STATUS, SIFEN_ESTADO, "
                + "TOTAL, CURRENCY, CUSTOMER_ID, CUSTOMER_RUC, CUSTOMER_NAME, REQUEST_PAYLOAD, RESPONSE_PAYLOAD, "
                + "ERROR, CREATED_AT, UPDATED_AT, SENT_AT, APPROVED_AT, CANCELED_AT, NEXT_POLL_AT) "
                + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)"
                , new SerializerWriteBasic(new Datas[]{
                    Datas.STRING, Datas.STRING, Datas.STRING, Datas.INT,
                    Datas.STRING, Datas.INT, Datas.INT, Datas.INT,
                    Datas.STRING, Datas.STRING, Datas.INT, Datas.STRING,
                    Datas.STRING, Datas.STRING, Datas.STRING,
                    Datas.DOUBLE, Datas.STRING, Datas.STRING,
                    Datas.STRING, Datas.STRING, Datas.STRING,
                    Datas.STRING, Datas.TIMESTAMP, Datas.TIMESTAMP,
                    Datas.TIMESTAMP, Datas.TIMESTAMP, Datas.TIMESTAMP,
                    Datas.TIMESTAMP, Datas.TIMESTAMP}))
                .exec(new Object[]{
                    documentId, "tenant-test", "test", 1, null, 0,
                    SifenConstants.DOC_TYPE_FACTURA, 1, "001", null,
                    100, null, cdc, "GENERATED", null,
                    100000.0, "PYG", null, null, null, "test", null,
                    null, now, now, null, null, null, nextPoll});
        if (kude != null) {
            new PreparedSentence(session,
                    "UPDATE FE_DOCUMENT SET KUDE = ? WHERE ID = ?",
                    new SerializerWriteBasic(new Datas[]{Datas.STRING, Datas.STRING}))
                    .exec(new Object[]{kude, documentId});
        }
    }

    private static Object[] loadDocument(Session session, String documentId) throws BasicException {
        return (Object[]) new StaticSentence(session,
                "SELECT STATUS, KUDE FROM FE_DOCUMENT WHERE ID = ?",
                new SerializerWriteBasic(new Datas[]{Datas.STRING}),
                new SerializerReadBasic(new Datas[]{Datas.STRING, Datas.STRING}))
                .find(new Object[]{documentId});
    }

    private static Session newSession() throws Exception {
        Class.forName("org.sqlite.JDBC");
        Session session = new Session("jdbc:sqlite::memory:", "", "");
        BatchSentenceResource batch = new BatchSentenceResource(session,
                "/com/openbravo/pos/scripts/SQLite-create.sql");
        batch.putParameter("APP_ID", "vendese");
        batch.putParameter("APP_NAME", "vendese");
        batch.putParameter("APP_VERSION", "3.93.0");
        java.util.List errors = batch.list();
        assertTrue("Errores al crear esquema SQLite: " + errors, errors.isEmpty());
        return session;
    }

    static final class StubServer implements AutoCloseable {
        private final HttpServer server;
        final List<String> paths = Collections.synchronizedList(new ArrayList<String>());

        StubServer(final String estado, final String kude) throws IOException {
            server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
            server.createContext("/", exchange -> {
                String path = exchange.getRequestURI().getPath();
                paths.add(path);
                String body;
                int status;
                if (path.contains("/de/estado/")) {
                    body = estado;
                    status = 200;
                } else if (path.contains("/de/kude/")) {
                    body = kude;
                    status = 200;
                } else {
                    body = "";
                    status = 404;
                }
                byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
                exchange.sendResponseHeaders(status, bytes.length);
                OutputStream out = exchange.getResponseBody();
                out.write(bytes);
                out.close();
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
        private final Map<String, String> values;

        StubProps(Map<String, String> values) {
            this.values = values;
        }

        @Override
        public File getConfigFile() {
            return null;
        }

        @Override
        public String getHost() {
            return values.get("machine.hostname");
        }

        @Override
        public String getProperty(String key) {
            return values.get(key);
        }
    }
}
