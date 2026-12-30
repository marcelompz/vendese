//    vendese - Touch Friendly Point Of Sale
//
//    This file is part of vendese (GPLv3). See LICENSE.md.
//
//    Pruebas de flujo offline (servidor HTTP local simulado) para el outbox
//    fiscal FacturaSend: payload de cancelacion, despacho CANCEL/EMIT,
//    manejo de exito/rechazo SIFEN y emision de nota de credito tipo 5.

package com.openbravo.pos.fiscal.facturasend;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import com.openbravo.data.loader.BatchSentenceResource;
import com.openbravo.data.loader.Datas;
import com.openbravo.data.loader.PreparedSentence;
import com.openbravo.data.loader.SerializerReadBasic;
import com.openbravo.data.loader.SerializerWriteBasic;
import com.openbravo.data.loader.Session;
import com.openbravo.pos.customers.CustomerInfoExt;
import com.openbravo.pos.forms.AppProperties;
import com.openbravo.pos.ticket.TaxInfo;
import com.openbravo.pos.ticket.TicketInfo;
import com.openbravo.pos.ticket.TicketLineInfo;
import com.sun.net.httpserver.HttpServer;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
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
import java.util.UUID;
import org.junit.Test;

/**
 * Pruebas de integracion offline del flujo fiscal FacturaSend contra un
 * servidor HTTP local que imita las respuestas de la API.
 */
public class FiscalOutboxFlowTest {

    private static final String CDC_FACTURA = "01801206405001001299392422026122818478970230";
    private static final String CDC_NC = "018012064050010012993392422026122818478970231";
    private static final String SUCCESS_CANCEL =
            "{\"success\":true,\"result\":{\"ns2:rRetEnviEventoDe\":{\"ns2:gResProcEVe\":"
            + "{\"ns2:dEstRes\":\"Aprobado\",\"ns2:dCodRes\":\"0000\"}}}}";
    private static final String SUCCESS_SIFEN_REJECT =
            "{\"success\":true,\"result\":{\"ns2:rRetEnviEventoDe\":{\"ns2:gResProcEVe\":"
            + "{\"ns2:dEstRes\":\"Rechazado\",\"ns2:dCodRes\":\"0600\","
            + "\"ns2:dMsgRes\":\"FACTURASEND - Error SIFEN BIG-IP logout page\"}}}}";

    private static FacturaSendConfig testConfig(String baseUrl, boolean draftMode) {
        Map<String, String> props = new HashMap<String, String>();
        props.put("facturasend.enabled", "true");
        props.put("facturasend.api.url", baseUrl);
        props.put("facturasend.tenant.id", "tenant-test");
        props.put("facturasend.tenant.inpath", "false");
        props.put("facturasend.api.key", "test-key");
        props.put("facturasend.draft.mode", String.valueOf(draftMode));
        props.put("facturasend.establishment", "1");
        props.put("facturasend.point", "001");
        props.put("facturasend.poll.seconds", "30");
        props.put("facturasend.max.attempts", "3");
        return FacturaSendConfig.load(new StubProps(props));
    }

    @Test
    public void enqueueCancelGeneraPayloadConEventoYMotivoEscapado() throws Exception {
        FacturaSendConfig previous = FacturaSendConfig.current();
        FacturaSendConfig.activate(testConfig("http://127.0.0.1:9", false));
        Session session = newSession();
        try {
            String docId = "doc-cancel-payload";
            insertDocument(session, docId, SifenConstants.DOC_TYPE_FACTURA, "APPROVED", CDC_FACTURA, 1);
            FiscalOutboxWriter.enqueueCancel(session, docId, CDC_FACTURA, "Error \"grave\"\nlinea");

            Object[] outbox = loadOutbox(session, docId);
            String payload = (String) outbox[2];
            assertTrue("Debe incluir evento cancelacion",
                    payload.contains("\"evento\":\"cancelacion\""));
            assertTrue("Debe incluir CDC",
                    payload.contains("\"cdc\":\"" + CDC_FACTURA + "\""));
            assertTrue("Debe escapar comillas del motivo",
                    payload.contains("\"motivo\":\"Error \\\"grave\\\"\\nlinea\""));
            Object[] doc = loadDocument(session, docId);
            assertEquals("Error \"grave\"\nlinea", doc[6]);
        } finally {
            session.close();
            FacturaSendConfig.activate(previous);
        }
    }

    @Test
    public void dispatchCancelExitosoMarcaCanceladoYGuardaRespuesta() throws Exception {
        try (StubServer server = new StubServer(200, SUCCESS_CANCEL)) {
            FacturaSendConfig previous = FacturaSendConfig.current();
            FacturaSendConfig.activate(testConfig(server.baseUrl(), false));
            Session session = newSession();
            try {
                String docId = "doc-cancel-ok";
                insertDocument(session, docId, SifenConstants.DOC_TYPE_FACTURA, "APPROVED", CDC_FACTURA, 1);
                FiscalOutboxWriter.enqueueCancel(session, docId, CDC_FACTURA, "Error de facturacion");

                new FiscalOutboxDispatcher().pollOnce(session);

                assertEquals(1, server.requests.size());
                RecordedRequest req = server.requests.get(0);
                assertEquals("POST", req.method);
                assertEquals("/evento/cancelacion", req.path);
                assertEquals("Bearer test-key", req.authorization);
                assertTrue(req.body.contains("\"evento\":\"cancelacion\""));
                assertTrue(req.body.contains(CDC_FACTURA));
                assertTrue(req.body.contains("Error de facturacion"));

                Object[] doc = loadDocument(session, docId);
                assertEquals("CANCELLED", doc[1]);
                assertEquals(SUCCESS_CANCEL, doc[7]);
                assertNotNull("Debe registrar fecha de cancelacion", doc[9]);
                Object[] outbox = loadOutbox(session, docId);
                assertEquals("SENT", outbox[0]);
            } finally {
                session.close();
                FacturaSendConfig.activate(previous);
            }
        }
    }

    @Test
    public void dispatchCancelConRechazoSifenReintentaYNoMarcaCancelado() throws Exception {
        try (StubServer server = new StubServer(200, SUCCESS_SIFEN_REJECT)) {
            FacturaSendConfig previous = FacturaSendConfig.current();
            FacturaSendConfig.activate(testConfig(server.baseUrl(), false));
            Session session = newSession();
            try {
                String docId = "doc-cancel-sifen-reject";
                insertDocument(session, docId, SifenConstants.DOC_TYPE_FACTURA, "APPROVED", CDC_FACTURA, 1);
                FiscalOutboxWriter.enqueueCancel(session, docId, CDC_FACTURA, "Motivo");

                new FiscalOutboxDispatcher().pollOnce(session);

                Object[] doc = loadDocument(session, docId);
                assertEquals("APPROVED", doc[1]);
                assertTrue(((String) doc[7]).contains("0600"));
                assertNull("No debe marcar CANCELED_AT", doc[9]);
                Object[] outbox = loadOutbox(session, docId);
                assertEquals("PENDING", outbox[0]);
                assertEquals(1, ((Number) outbox[1]).intValue());
                assertTrue(((String) outbox[3]).contains("SIFEN no acepto la cancelacion"));
                assertNotNull(outbox[4]);
            } finally {
                session.close();
                FacturaSendConfig.activate(previous);
            }
        }
    }

    @Test
    public void dispatchCancelHttp400FallaPermanentemente() throws Exception {
        String body = "{\"success\":false,\"error\":\"crossnexioneastest_9085. Empresa no existe\"}";
        try (StubServer server = new StubServer(400, body)) {
            FacturaSendConfig previous = FacturaSendConfig.current();
            FacturaSendConfig.activate(testConfig(server.baseUrl(), false));
            Session session = newSession();
            try {
                String docId = "doc-cancel-400";
                insertDocument(session, docId, SifenConstants.DOC_TYPE_FACTURA, "APPROVED", CDC_FACTURA, 1);
                FiscalOutboxWriter.enqueueCancel(session, docId, CDC_FACTURA, "Motivo");

                new FiscalOutboxDispatcher().pollOnce(session);

                Object[] doc = loadDocument(session, docId);
                assertEquals("ERROR", doc[1]);
                assertTrue(((String) doc[7]).contains("Empresa no existe"));
                assertTrue(((String) doc[5]).contains("Cancelacion rechazada"));
                Object[] outbox = loadOutbox(session, docId);
                assertEquals("FAILED", outbox[0]);
            } finally {
                session.close();
                FacturaSendConfig.activate(previous);
            }
        }
    }

    @Test
    public void dispatchCancelHttp200SuccessFalseFallaPermanentemente() throws Exception {
        String body = "{\"success\":false,\"error\":\"Empresa no existe\"}";
        try (StubServer server = new StubServer(200, body)) {
            FacturaSendConfig previous = FacturaSendConfig.current();
            FacturaSendConfig.activate(testConfig(server.baseUrl(), false));
            Session session = newSession();
            try {
                String docId = "doc-cancel-false";
                insertDocument(session, docId, SifenConstants.DOC_TYPE_FACTURA, "APPROVED", CDC_FACTURA, 1);
                FiscalOutboxWriter.enqueueCancel(session, docId, CDC_FACTURA, "Motivo");

                new FiscalOutboxDispatcher().pollOnce(session);

                Object[] doc = loadDocument(session, docId);
                assertEquals("ERROR", doc[1]);
                assertEquals(body, doc[7]);
                assertTrue(((String) doc[5]).contains("sin exito")
                        || ((String) doc[5]).contains("rechazo la cancelacion"));
                assertNull(doc[9]);
                Object[] outbox = loadOutbox(session, docId);
                assertEquals("FAILED", outbox[0]);
            } finally {
                session.close();
                FacturaSendConfig.activate(previous);
            }
        }
    }

    @Test
    public void dispatchCancelHttp503ReintentaSinMarcarCancelado() throws Exception {
        String body = "{\"success\":false,\"error\":\"Servicio no disponible\"}";
        try (StubServer server = new StubServer(503, body)) {
            FacturaSendConfig previous = FacturaSendConfig.current();
            FacturaSendConfig.activate(testConfig(server.baseUrl(), false));
            Session session = newSession();
            try {
                String docId = "doc-cancel-503";
                insertDocument(session, docId, SifenConstants.DOC_TYPE_FACTURA, "APPROVED", CDC_FACTURA, 1);
                FiscalOutboxWriter.enqueueCancel(session, docId, CDC_FACTURA, "Motivo");

                new FiscalOutboxDispatcher().pollOnce(session);

                Object[] doc = loadDocument(session, docId);
                assertEquals("APPROVED", doc[1]);
                assertEquals(body, doc[7]);
                assertNull(doc[9]);
                Object[] outbox = loadOutbox(session, docId);
                assertEquals("PENDING", outbox[0]);
                assertEquals(1, ((Number) outbox[1]).intValue());
                assertTrue(((String) outbox[3]).contains("Error transitorio en cancelacion"));
                assertNotNull(outbox[4]);
            } finally {
                session.close();
                FacturaSendConfig.activate(previous);
            }
        }
    }

    @Test
    public void dispatchEmitConSuccessFalseNoMarcaGenerado() throws Exception {
        String body = "{\"success\":false,\"error\":\"Empresa no existe\"}";
        try (StubServer server = new StubServer(200, body)) {
            FacturaSendConfig previous = FacturaSendConfig.current();
            FacturaSendConfig.activate(testConfig(server.baseUrl(), false));
            Session session = newSession();
            try {
                String docId = "doc-emit-false";
                insertDocument(session, docId, SifenConstants.DOC_TYPE_FACTURA, "PENDING", null, 1);
                insertOutbox(session, docId, "EMIT", "[]");

                new FiscalOutboxDispatcher().pollOnce(session);

                Object[] doc = loadDocument(session, docId);
                assertEquals("ERROR", doc[1]);
                assertNull(doc[2]);
                assertTrue(((String) doc[5]).contains("sin exito"));
                Object[] outbox = loadOutbox(session, docId);
                assertEquals("FAILED", outbox[0]);
            } finally {
                session.close();
                FacturaSendConfig.activate(previous);
            }
        }
    }

    @Test
    public void dispatchEmitExitosoGuardaRespuestaYAgendaSondeo() throws Exception {
        String body = "{\"success\":true,\"result\":{\"cdc\":\"" + CDC_FACTURA + "\","
                + "\"xml\":\"<xml/>\",\"qr\":\"qr-data\"}}";
        try (StubServer server = new StubServer(200, body)) {
            FacturaSendConfig previous = FacturaSendConfig.current();
            FacturaSendConfig.activate(testConfig(server.baseUrl(), false));
            Session session = newSession();
            try {
                String docId = "doc-emit-ok";
                insertDocument(session, docId, SifenConstants.DOC_TYPE_FACTURA, "PENDING", null, 1);
                insertOutbox(session, docId, "EMIT", "[]");

                new FiscalOutboxDispatcher().pollOnce(session);

                assertEquals(1, server.requests.size());
                RecordedRequest req = server.requests.get(0);
                assertEquals("POST", req.method);
                assertEquals("/lote/create", req.path);
                assertTrue(req.query.contains("draft=false"));

                Object[] doc = loadDocument(session, docId);
                assertEquals("GENERATED", doc[1]);
                assertEquals(CDC_FACTURA, doc[2]);
                assertEquals("<xml/>", doc[3]);
                assertEquals("qr-data", doc[4]);
                assertEquals(body, doc[8]);
                assertNotNull("Debe agendar sondeo de estado", doc[11]);
                Object[] outbox = loadOutbox(session, docId);
                assertEquals("SENT", outbox[0]);
            } finally {
                session.close();
                FacturaSendConfig.activate(previous);
            }
        }
    }

    @Test
    public void enqueueInvoiceCreaDocumentoYOutboxEmit() throws Exception {
        FacturaSendConfig previous = FacturaSendConfig.current();
        FacturaSendConfig.activate(testConfig("http://127.0.0.1:9", true));
        Session session = newSession();
        try {
            FiscalOutboxWriter.enqueueInvoice(session, buildTicket());

            String docId = findDocumentId(session, SifenConstants.DOC_TYPE_FACTURA);
            assertNotNull("Debe crear FE_DOCUMENT de factura", docId);
            Object[] doc = loadDocument(session, docId);
            assertEquals(SifenConstants.DOC_TYPE_FACTURA, ((Number) doc[0]).intValue());
            assertEquals("PENDING", doc[1]);
            Object[] outbox = loadOutbox(session, docId);
            assertEquals("PENDING", outbox[0]);
            assertTrue(((String) outbox[2]).contains("\"tipoDocumento\":1"));
        } finally {
            session.close();
            FacturaSendConfig.activate(previous);
        }
    }

    @Test
    public void enqueueInvoiceInvalidoGuardaDocumentoEnErrorSinOutbox() throws Exception {
        FacturaSendConfig previous = FacturaSendConfig.current();
        FacturaSendConfig.activate(testConfig("http://127.0.0.1:9", true));
        Session session = newSession();
        try {
            TicketInfo invalid = buildTicket();
            invalid.getCustomer().setTaxid("3203042-8");
            FiscalOutboxWriter.enqueueInvoice(session, invalid);

            String docId = findDocumentId(session, SifenConstants.DOC_TYPE_FACTURA);
            assertNotNull("Debe crear FE_DOCUMENT en ERROR", docId);
            Object[] doc = loadDocument(session, docId);
            assertEquals("ERROR", doc[1]);
            assertTrue(((String) doc[5]).contains("RUC invalido"));
            assertNull("No debe encolar EMIT si la validacion local falla",
                    loadOutboxOrNull(session, docId));
        } finally {
            session.close();
            FacturaSendConfig.activate(previous);
        }
    }

    @Test
    public void notaCreditoEncolaYDespachaTipo5ConDocumentoAsociado() throws Exception {
        String body = "{\"success\":true,\"result\":{\"cdc\":\"" + CDC_NC + "\","
                + "\"xml\":\"<nc/>\",\"qr\":\"qr-nc\"}}";
        try (StubServer server = new StubServer(200, body)) {
            FacturaSendConfig previous = FacturaSendConfig.current();
            FacturaSendConfig.activate(testConfig(server.baseUrl(), false));
            Session session = newSession();
            try {
                FiscalOutboxWriter.enqueueCreditNote(session, buildTicket(), CDC_FACTURA,
                        "001-001-2993924", "2026-12-28T10:00:00");

                String docId = findDocumentId(session, SifenConstants.DOC_TYPE_NOTA_CREDITO);
                assertNotNull("Debe crear FE_DOCUMENT para la NC", docId);
                Object[] docPending = loadDocument(session, docId);
                assertEquals(SifenConstants.DOC_TYPE_NOTA_CREDITO, ((Number) docPending[0]).intValue());
                assertEquals("PENDING", docPending[1]);

                Object[] outbox = loadOutbox(session, docId);
                String payload = (String) outbox[2];
                assertTrue("Payload NC debe ser tipo 5", payload.contains("\"tipoDocumento\":5"));
                assertTrue("Payload NC debe referenciar factura original",
                        payload.contains("\"documentoAsociado\""));
                assertTrue(payload.contains(CDC_FACTURA));

                new FiscalOutboxDispatcher().pollOnce(session);

                RecordedRequest req = server.requests.get(0);
                assertEquals("POST", req.method);
                assertEquals("/lote/create", req.path);
                assertTrue(req.body.contains("\"tipoDocumento\":5"));
                assertTrue(req.body.contains("\"documentoAsociado\""));
                assertTrue(req.body.contains(CDC_FACTURA));

                Object[] doc = loadDocument(session, docId);
                assertEquals("GENERATED", doc[1]);
                assertEquals(CDC_NC, doc[2]);
                assertFalse(((String) doc[8]).isEmpty());
                assertEquals("SENT", loadOutbox(session, docId)[0]);
            } finally {
                session.close();
                FacturaSendConfig.activate(previous);
            }
        }
    }

    private static TicketInfo buildTicket() {
        CustomerInfoExt customer = new CustomerInfoExt("C-001");
        customer.setTaxid("80012345-2");
        customer.setName("Cliente Prueba SA");
        customer.setSifenCountryCode("PRY");
        customer.setSifenTaxpayerType(SifenConstants.TAXPAYER_TYPE_LEGAL);

        TicketInfo ticket = new TicketInfo();
        ticket.setDate(new Date());
        ticket.setTicketType(TicketInfo.RECEIPT_NORMAL);
        ticket.setCustomer(customer);

        TaxInfo tax = new TaxInfo("IVA0", "Exento", "CAT-EXENTO", null, null, 0.0, false, 0);
        TicketLineInfo line = new TicketLineInfo("PROD-001", "Producto de prueba",
                "CAT-EXENTO", 1.0, 100000.0, tax);
        List<TicketLineInfo> lines = new ArrayList<TicketLineInfo>();
        lines.add(line);
        ticket.setLines(lines);
        return ticket;
    }

    private static void insertDocument(Session session, String id, int docType, String status,
            String cdc, int docNumber) throws Exception {
        Timestamp now = new Timestamp(System.currentTimeMillis());
        new PreparedSentence(session
                , "INSERT INTO FE_DOCUMENT (ID, TENANT_ID, ENVIRONMENT, DRAFT, DOC_TYPE, ESTABLECIMIENTO, "
                + "PUNTO, DOC_NUMBER, CDC, STATUS, TOTAL, CURRENCY, CREATED_AT, UPDATED_AT) "
                + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)"
                , new SerializerWriteBasic(new Datas[]{
                    Datas.STRING, Datas.STRING, Datas.STRING, Datas.INT,
                    Datas.INT, Datas.INT, Datas.STRING, Datas.INT,
                    Datas.STRING, Datas.STRING, Datas.DOUBLE, Datas.STRING,
                    Datas.TIMESTAMP, Datas.TIMESTAMP}))
                .exec(new Object[]{id, "tenant-test", "test", 0, docType, 1,
                    "001", docNumber, cdc, status, 100000.0, "PYG", now, now});
    }

    private static void insertOutbox(Session session, String documentId, String operation,
            String payload) throws Exception {
        Timestamp now = new Timestamp(System.currentTimeMillis());
        new PreparedSentence(session
                , "INSERT INTO FE_OUTBOX (ID, DOCUMENT_ID, OPERATION, IDEMPOTENCY_KEY, PAYLOAD, "
                + "STATUS, ATTEMPTS, CREATED_AT, UPDATED_AT) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)"
                , new SerializerWriteBasic(new Datas[]{
                    Datas.STRING, Datas.STRING, Datas.STRING, Datas.STRING, Datas.STRING,
                    Datas.STRING, Datas.INT, Datas.TIMESTAMP, Datas.TIMESTAMP}))
                .exec(new Object[]{UUID.randomUUID().toString(), documentId, operation,
                    documentId + ":" + operation + ":" + UUID.randomUUID().toString(),
                    payload, "PENDING", 0, now, now});
    }

    private static Object[] loadDocument(Session session, String id) throws Exception {
        return (Object[]) new PreparedSentence(session
                , "SELECT DOC_TYPE, STATUS, CDC, XML_CONTENT, QR, ERROR, CANCEL_REASON, "
                + "CANCEL_RESPONSE, RESPONSE_PAYLOAD, CANCELED_AT, SENT_AT, NEXT_POLL_AT "
                + "FROM FE_DOCUMENT WHERE ID = ?"
                , new SerializerWriteBasic(new Datas[]{Datas.STRING})
                , new SerializerReadBasic(new Datas[]{
                    Datas.INT, Datas.STRING, Datas.STRING, Datas.STRING, Datas.STRING,
                    Datas.STRING, Datas.STRING, Datas.STRING, Datas.STRING, Datas.TIMESTAMP,
                    Datas.TIMESTAMP, Datas.TIMESTAMP}))
                .find(new Object[]{id});
    }

    private static Object[] loadOutbox(Session session, String documentId) throws Exception {
        return (Object[]) new PreparedSentence(session
                , "SELECT STATUS, ATTEMPTS, PAYLOAD, LAST_ERROR, NEXT_ATTEMPT_AT "
                + "FROM FE_OUTBOX WHERE DOCUMENT_ID = ? ORDER BY CREATED_AT ASC LIMIT 1"
                , new SerializerWriteBasic(new Datas[]{Datas.STRING})
                , new SerializerReadBasic(new Datas[]{
                    Datas.STRING, Datas.INT, Datas.STRING, Datas.STRING, Datas.TIMESTAMP}))
                .find(new Object[]{documentId});
    }

    private static Object[] loadOutboxOrNull(Session session, String documentId) throws Exception {
        return (Object[]) new PreparedSentence(session
                , "SELECT STATUS, ATTEMPTS, PAYLOAD, LAST_ERROR, NEXT_ATTEMPT_AT "
                + "FROM FE_OUTBOX WHERE DOCUMENT_ID = ? ORDER BY CREATED_AT ASC LIMIT 1"
                , new SerializerWriteBasic(new Datas[]{Datas.STRING})
                , new SerializerReadBasic(new Datas[]{
                    Datas.STRING, Datas.INT, Datas.STRING, Datas.STRING, Datas.TIMESTAMP}))
                .find(new Object[]{documentId});
    }

    private static String findDocumentId(Session session, int docType) throws Exception {
        Object[] row = (Object[]) new PreparedSentence(session
                , "SELECT ID FROM FE_DOCUMENT WHERE DOC_TYPE = ?"
                , new SerializerWriteBasic(new Datas[]{Datas.INT})
                , new SerializerReadBasic(new Datas[]{Datas.STRING}))
                .find(new Object[]{docType});
        return row == null ? null : (String) row[0];
    }

    private static Session newSession() throws Exception {
        Class.forName("org.sqlite.JDBC");
        Session session = new Session("jdbc:sqlite::memory:", "", "");
        BatchSentenceResource batch = new BatchSentenceResource(session,
                "/com/openbravo/pos/scripts/SQLite-create.sql");
        batch.putParameter("APP_ID", "vendese");
        batch.putParameter("APP_NAME", "vendese");
        batch.putParameter("APP_VERSION", "3.94.0");
        java.util.List errors = batch.list();
        assertTrue("Errores al crear esquema SQLite: " + errors, errors.isEmpty());
        return session;
    }

    static final class RecordedRequest {
        final String method;
        final String path;
        final String query;
        final String authorization;
        final String body;

        RecordedRequest(String method, String path, String query, String authorization, String body) {
            this.method = method;
            this.path = path;
            this.query = query;
            this.authorization = authorization;
            this.body = body;
        }
    }

    static final class StubServer implements AutoCloseable {
        private final HttpServer server;
        private final int responseStatus;
        private final String responseBody;
        final List<RecordedRequest> requests = Collections.synchronizedList(new ArrayList<RecordedRequest>());

        StubServer(int status, String body) throws IOException {
            this.responseStatus = status;
            this.responseBody = body;
            server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
            server.createContext("/", exchange -> {
                String method = exchange.getRequestMethod();
                String path = exchange.getRequestURI().getPath();
                String query = exchange.getRequestURI().getQuery();
                String authorization = exchange.getRequestHeaders().getFirst("Authorization");
                String requestBody = readAll(exchange.getRequestBody());
                requests.add(new RecordedRequest(method, path, query, authorization, requestBody));
                byte[] bytes = responseBody.getBytes(StandardCharsets.UTF_8);
                exchange.getResponseHeaders().add("Content-Type", "application/json");
                exchange.sendResponseHeaders(responseStatus, bytes.length);
                OutputStream out = exchange.getResponseBody();
                out.write(bytes);
                out.close();
            });
            server.start();
        }

        String baseUrl() {
            return "http://127.0.0.1:" + server.getAddress().getPort();
        }

        private static String readAll(InputStream in) throws IOException {
            ByteArrayOutputStream buffer = new ByteArrayOutputStream();
            byte[] chunk = new byte[1024];
            int read;
            while ((read = in.read(chunk)) >= 0) {
                buffer.write(chunk, 0, read);
            }
            return new String(buffer.toByteArray(), StandardCharsets.UTF_8);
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
