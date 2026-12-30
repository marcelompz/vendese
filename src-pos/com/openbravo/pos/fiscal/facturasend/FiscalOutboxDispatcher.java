//    vendese - Touch Friendly Point Of Sale
//
//    This file is part of vendese (GPLv3). See LICENSE.md.
//
//    Dispatcher del outbox fiscal FacturaSend. Hilo daemon dedicado que
//    reclama trabajos de FE_OUTBOX con lease optimista, envia EMIT/CANCEL
//    por HTTP y sondea estados de documentos ya generados.
package com.openbravo.pos.fiscal.facturasend;

import com.openbravo.basic.BasicException;
import com.openbravo.data.loader.DataParams;
import com.openbravo.data.loader.PreparedSentence;
import com.openbravo.data.loader.SerializerReadBasic;
import com.openbravo.data.loader.SerializerWriteBasic;
import com.openbravo.data.loader.Session;
import com.openbravo.pos.forms.AppProperties;
import com.openbravo.pos.forms.AppViewConnection;
import java.io.IOException;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.sql.Timestamp;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.TimeZone;
import java.util.UUID;
import java.util.logging.Level;
import java.util.logging.Logger;
import java.util.regex.Pattern;

/**
 * Dispatcher del outbox fiscal FacturaSend.
 * Reclama trabajos pendientes con lease optimista, ejecuta EMIT y CANCEL
 * por HTTP contra FacturaSend, y sondea estados de documentos generados.
 * Nunca bloquea la venta ni la UI: corre en su propio hilo con su propia
 * sesion de BD.
 */
public final class FiscalOutboxDispatcher implements Runnable {

    private static final Logger logger = Logger.getLogger("com.openbravo.pos.fiscal.facturasend.FiscalOutboxDispatcher");

    private static final SimpleDateFormat ISO_TS = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
    static {
        ISO_TS.setTimeZone(TimeZone.getTimeZone("America/Asuncion"));
    }

    private static final Pattern SUCCESS_TRUE =
            Pattern.compile("\"success\"\\s*:\\s*true(?:\\s|[,}])");
    private static final Pattern SIFEN_REJECTED =
            Pattern.compile("\"(?:[A-Za-z0-9]+:)?dEstRes\"\\s*:\\s*\"[^\"]*(?:echaz|eject)[^\"]*\"");

    private final Thread thread;
    private volatile boolean running = false;
    private volatile boolean started = false;
    private static AppProperties runtimeProps;

    public FiscalOutboxDispatcher() {
        this.thread = new Thread(this, "vendese-facturasend-outbox");
        this.thread.setDaemon(true);
    }

    /** Inicia el dispatcher si FacturaSend esta habilitado. */
    public synchronized void startIfEnabled(AppProperties props) {
        if (started) {
            return;
        }
        runtimeProps = props;
        FacturaSendConfig config = FacturaSendConfig.current();
        if (config == null || !config.isEnabled()) {
            logger.info("FacturaSend disabled; outbox dispatcher not started");
            return;
        }
        running = true;
        thread.start();
        started = true;
        logger.info("FacturaSend outbox dispatcher started (poll=" + config.getPollSeconds() + "s)");
    }

    /** Detiene el dispatcher de forma ordenada. */
    public synchronized void stop() {
        if (!started) {
            return;
        }
        running = false;
        started = false;
        try {
            thread.join(5000);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
        logger.info("FacturaSend outbox dispatcher stopped");
    }

    @Override
    public void run() {
        while (running) {
            try {
                Session session = AppViewConnection.createSession(getRuntimeProps());
                try {
                    pollOnce(session);
                } finally {
                    session.close();
                }
            } catch (Exception e) {
                logger.log(Level.WARNING, "Error in outbox dispatcher cycle", e);
            }
            try {
                Thread.sleep(FacturaSendConfig.current() != null
                        ? FacturaSendConfig.current().getPollSeconds() * 1000L
                        : 30000L);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                running = false;
            }
        }
    }

    void pollOnce(Session session) throws BasicException {
        FacturaSendConfig config = FacturaSendConfig.current();
        if (config == null || !config.isEnabled()) {
            return;
        }

        Date now = new Date();

        // 1. Reclamar trabajos PENDIENTE con NEXT_ATTEMPT_AT <= ahora (o NULL)
        List<Map<String, Object>> due = claimDueJobs(session, now);
        for (Map<String, Object> job : due) {
            processJob(session, job, config, now);
        }

        // 2. Recuperar trabajos PROCESSING con lease vencido
        List<Map<String, Object>> expired = claimExpiredLeases(session, now);
        for (Map<String, Object> job : expired) {
            processExpiredJob(session, job, config, now);
        }

        // 3. Sondear estados de documentos GENERADOS
        pollDocumentStatus(session, config, now);
    }

    private List<Map<String, Object>> claimDueJobs(Session session, Date now) throws BasicException {
        List<Map<String, Object>> result = new ArrayList<>();
        String sql = "SELECT ID, DOCUMENT_ID, OPERATION, PAYLOAD, ATTEMPTS FROM FE_OUTBOX "
                + "WHERE STATUS = 'PENDING' AND (NEXT_ATTEMPT_AT IS NULL OR NEXT_ATTEMPT_AT <= ?) "
                + "ORDER BY CREATED_AT ASC LIMIT 20";
        List<Object[]> rows = new PreparedSentence(session, sql,
                new SerializerWriteBasic(new com.openbravo.data.loader.Datas[]{
                    com.openbravo.data.loader.Datas.TIMESTAMP}),
                new SerializerReadBasic(new com.openbravo.data.loader.Datas[]{
                    com.openbravo.data.loader.Datas.STRING,
                    com.openbravo.data.loader.Datas.STRING,
                    com.openbravo.data.loader.Datas.STRING,
                    com.openbravo.data.loader.Datas.STRING,
                    com.openbravo.data.loader.Datas.INT}))
                .list(new Object[]{new Timestamp(now.getTime())});

        String lockedBy = UUID.randomUUID().toString();
        Date lockedUntil = new Date(now.getTime() + 5 * 60 * 1000); // 5 min lease

        for (Object[] row : rows) {
            String id = (String) row[0];
            String documentId = (String) row[1];
            String operation = (String) row[2];
            String payload = (String) row[3];
            int attempts = ((Number) row[4]).intValue();

            // Reclamar con lease optimista
            int updated = new PreparedSentence(session
                    , "UPDATE FE_OUTBOX SET STATUS = 'PROCESSING', LOCKED_BY = ?, LOCKED_UNTIL = ?, UPDATED_AT = ? "
                    + "WHERE ID = ? AND STATUS = 'PENDING'"
                    , new SerializerWriteBasic(new com.openbravo.data.loader.Datas[]{
                        com.openbravo.data.loader.Datas.STRING,
                        com.openbravo.data.loader.Datas.TIMESTAMP,
                        com.openbravo.data.loader.Datas.TIMESTAMP,
                        com.openbravo.data.loader.Datas.STRING}))
                    .exec(new Object[]{lockedBy, lockedUntil, new Timestamp(now.getTime()), id});

            if (updated > 0) {
                Map<String, Object> job = new HashMap<>();
                job.put("id", id);
                job.put("documentId", documentId);
                job.put("operation", operation);
                job.put("payload", payload);
                job.put("attempts", attempts);
                result.add(job);
            }
        }
        return result;
    }

    private List<Map<String, Object>> claimExpiredLeases(Session session, Date now) throws BasicException {
        List<Map<String, Object>> result = new ArrayList<>();
        String sql = "SELECT ID, DOCUMENT_ID, OPERATION, PAYLOAD, ATTEMPTS FROM FE_OUTBOX "
                + "WHERE STATUS = 'PROCESSING' AND LOCKED_UNTIL <= ? ORDER BY CREATED_AT ASC LIMIT 20";
        List<Object[]> rows = new PreparedSentence(session, sql,
                new SerializerWriteBasic(new com.openbravo.data.loader.Datas[]{
                    com.openbravo.data.loader.Datas.TIMESTAMP}),
                new SerializerReadBasic(new com.openbravo.data.loader.Datas[]{
                    com.openbravo.data.loader.Datas.STRING,
                    com.openbravo.data.loader.Datas.STRING,
                    com.openbravo.data.loader.Datas.STRING,
                    com.openbravo.data.loader.Datas.STRING,
                    com.openbravo.data.loader.Datas.INT}))
                .list(new Object[]{new Timestamp(now.getTime())});

        for (Object[] row : rows) {
            String id = (String) row[0];
            String documentId = (String) row[1];
            String operation = (String) row[2];
            String payload = (String) row[3];
            int attempts = ((Number) row[4]).intValue();

            // Para EMIT con posible envio ambiguo, pasar a REVIEW (no reenviar ciego)
            if ("EMIT".equals(operation)) {
                markDocumentReview(session, documentId);
                markOutboxFailed(session, id, "Lease vencido; posible envio ambiguo. Revisar manualmente.", attempts, now);
            } else {
                // CANCEL: seguro devolver a PENDIENTE
                new PreparedSentence(session
                        , "UPDATE FE_OUTBOX SET STATUS = 'PENDING', LOCKED_BY = NULL, LOCKED_UNTIL = NULL, UPDATED_AT = ? WHERE ID = ?"
                        , new SerializerWriteBasic(new com.openbravo.data.loader.Datas[]{
                            com.openbravo.data.loader.Datas.TIMESTAMP,
                            com.openbravo.data.loader.Datas.STRING}))
                        .exec(new Object[]{new Timestamp(now.getTime()), id});
                Map<String, Object> job = new HashMap<>();
                job.put("id", id);
                job.put("documentId", documentId);
                job.put("operation", operation);
                job.put("payload", payload);
                job.put("attempts", attempts);
                result.add(job);
            }
        }
        return result;
    }

    private void processJob(Session session, Map<String, Object> job, FacturaSendConfig config, Date now)
            throws BasicException {
        String id = (String) job.get("id");
        String documentId = (String) job.get("documentId");
        String operation = (String) job.get("operation");
        String payload = (String) job.get("payload");
        int attempts = (int) job.get("attempts");
        int maxAttempts = config.getMaxAttempts();

        try {
            if ("EMIT".equals(operation)) {
                processEmit(session, documentId, payload, config, now);
                markOutboxSent(session, id, now);
            } else if ("CANCEL".equals(operation)) {
                processCancel(session, documentId, payload, config, now);
                markOutboxSent(session, id, now);
            }
        } catch (TransientException e) {
            // Reintento con backoff
            int newAttempts = attempts + 1;
            if (newAttempts >= maxAttempts) {
                markOutboxDead(session, id, e.getMessage(), newAttempts, now);
                markDocumentError(session, documentId, "DEAD tras " + maxAttempts + " intentos: " + e.getMessage(), now);
            } else {
                Date nextAttempt = backoff(newAttempts, config.getPollSeconds());
                new PreparedSentence(session
                        , "UPDATE FE_OUTBOX SET STATUS = 'PENDING', NEXT_ATTEMPT_AT = ?, ATTEMPTS = ?, LAST_ERROR = ?, "
                        + "LOCKED_BY = NULL, LOCKED_UNTIL = NULL, UPDATED_AT = ? WHERE ID = ?"
                        , new SerializerWriteBasic(new com.openbravo.data.loader.Datas[]{
                            com.openbravo.data.loader.Datas.TIMESTAMP,
                            com.openbravo.data.loader.Datas.INT,
                            com.openbravo.data.loader.Datas.STRING,
                            com.openbravo.data.loader.Datas.TIMESTAMP,
                            com.openbravo.data.loader.Datas.STRING}))
                        .exec(new Object[]{new Timestamp(nextAttempt.getTime()), newAttempts,
                            e.getMessage(), new Timestamp(now.getTime()), id});
            }
        } catch (PermanentException e) {
            markOutboxFailed(session, id, e.getMessage(), attempts, now);
            markDocumentError(session, documentId, e.getMessage(), now);
        }
    }

    private void processExpiredJob(Session session, Map<String, Object> job, FacturaSendConfig config, Date now)
            throws BasicException {
        // Ya manejado en claimExpiredLeases (EMIT -> REVIEW, CANCEL -> PENDIENTE)
    }

    private void processEmit(Session session, String documentId, String payload,
            FacturaSendConfig config, Date now) throws BasicException {
        // Leer estado actual del documento
        Object[] doc = (Object[]) new PreparedSentence(session
                , "SELECT STATUS, CDC FROM FE_DOCUMENT WHERE ID = ?"
                , new SerializerWriteBasic(new com.openbravo.data.loader.Datas[]{
                    com.openbravo.data.loader.Datas.STRING}),
                new SerializerReadBasic(new com.openbravo.data.loader.Datas[]{
                    com.openbravo.data.loader.Datas.STRING,
                    com.openbravo.data.loader.Datas.STRING}))
                .find(new Object[]{documentId});

        if (doc == null) {
            return; // documento borrado
        }
        String currentStatus = (String) doc[0];
        String cdc = (String) doc[1];

        // Si ya tiene CDC y esta aprobado, no reenviar
        if (cdc != null && ("APPROVED".equals(currentStatus) || "REJECTED".equals(currentStatus)
                || "CANCELLED".equals(currentStatus))) {
            return;
        }

        // Enviar a FacturaSend
        FacturaSendClient.Response resp;
        try {
            resp = FacturaSendClient.emit(config, payload);
        } catch (IOException e) {
            throw new TransientException("Error de red emitiendo documento: " + e.getMessage());
        }

        if (resp.status >= 200 && resp.status < 300 && isSuccessResponse(resp.body)) {
            // Exito: extraer CDC si viene
            String cdcResp = extractCdc(resp.body);
            String xmlResp = extractXml(resp.body);
            String qrResp = extractQr(resp.body);
            String estadoResp = extractEstado(resp.body);

            String newStatus = "GENERATED";
            if ("APPROVED".equalsIgnoreCase(estadoResp) || "APROBADO".equalsIgnoreCase(estadoResp)) {
                newStatus = "APPROVED";
            } else if ("REJECTED".equalsIgnoreCase(estadoResp) || "RECHAZADO".equalsIgnoreCase(estadoResp)) {
                newStatus = "REJECTED";
            }

            new PreparedSentence(session
                    , "UPDATE FE_DOCUMENT SET CDC = ?, XML_CONTENT = ?, QR = ?, STATUS = ?, SIFEN_ESTADO = ?, "
                    + "RESPONSE_PAYLOAD = ?, SENT_AT = ?, UPDATED_AT = ? WHERE ID = ?"
                    , new SerializerWriteBasic(new com.openbravo.data.loader.Datas[]{
                        com.openbravo.data.loader.Datas.STRING,
                        com.openbravo.data.loader.Datas.STRING,
                        com.openbravo.data.loader.Datas.STRING,
                        com.openbravo.data.loader.Datas.STRING,
                        com.openbravo.data.loader.Datas.STRING,
                        com.openbravo.data.loader.Datas.STRING,
                        com.openbravo.data.loader.Datas.TIMESTAMP,
                        com.openbravo.data.loader.Datas.TIMESTAMP,
                        com.openbravo.data.loader.Datas.STRING}))
                    .exec(new Object[]{
                        cdcResp != null ? cdcResp : cdc,
                        xmlResp, qrResp, newStatus, estadoResp, resp.body,
                        new Timestamp(now.getTime()), new Timestamp(now.getTime()), documentId});

            if (!config.isDraftMode() && cdcResp != null) {
                // Agendar sondeo de estado
                Date nextPoll = new Date(now.getTime() + config.getPollSeconds() * 1000L);
                new PreparedSentence(session
                        , "UPDATE FE_DOCUMENT SET NEXT_POLL_AT = ?, UPDATED_AT = ? WHERE ID = ?"
                        , new SerializerWriteBasic(new com.openbravo.data.loader.Datas[]{
                            com.openbravo.data.loader.Datas.TIMESTAMP,
                            com.openbravo.data.loader.Datas.TIMESTAMP,
                            com.openbravo.data.loader.Datas.STRING}))
                        .exec(new Object[]{new Timestamp(nextPoll.getTime()), new Timestamp(now.getTime()), documentId});
            }
        } else if (resp.status == 401 || resp.status == 403) {
            throw new PermanentException("Credenciales FacturaSend invalidas (HTTP " + resp.status + ")");
        } else if (resp.status >= 400 && resp.status < 500) {
            throw new PermanentException("FacturaSend rechazo el documento (HTTP " + resp.status + "): " + resp.body);
        } else if (resp.status >= 200 && resp.status < 300) {
            throw new PermanentException("FacturaSend respondio sin exito: " + resp.body);
        } else {
            throw new TransientException("Error transitorio FacturaSend (HTTP " + resp.status + ")");
        }
    }

    private void processCancel(Session session, String documentId, String payload,
            FacturaSendConfig config, Date now) throws BasicException {
        FacturaSendClient.Response resp;
        try {
            resp = FacturaSendClient.cancel(config, payload);
        } catch (IOException e) {
            throw new TransientException("Error de red cancelando documento: " + e.getMessage());
        }
        boolean success = resp.status >= 200 && resp.status < 300 && isSuccessResponse(resp.body);
        if (success && !isSifenRejected(resp.body)) {
            new PreparedSentence(session
                    , "UPDATE FE_DOCUMENT SET STATUS = 'CANCELLED', CANCEL_RESPONSE = ?, CANCELED_AT = ?, UPDATED_AT = ? WHERE ID = ?"
                    , new SerializerWriteBasic(new com.openbravo.data.loader.Datas[]{
                        com.openbravo.data.loader.Datas.STRING,
                        com.openbravo.data.loader.Datas.TIMESTAMP,
                        com.openbravo.data.loader.Datas.TIMESTAMP,
                        com.openbravo.data.loader.Datas.STRING}))
                    .exec(new Object[]{resp.body, new Timestamp(now.getTime()),
                        new Timestamp(now.getTime()), documentId});
            return;
        }
        recordCancelResponse(session, documentId, resp.body, now);
        if (resp.status >= 200 && resp.status < 300 && !isSuccessResponse(resp.body)) {
            throw new PermanentException("FacturaSend rechazo la cancelacion: " + resp.body);
        } else if (resp.status >= 200 && resp.status < 300 && isSifenRejected(resp.body)) {
            throw new TransientException("SIFEN no acepto la cancelacion: " + resp.body);
        } else if (resp.status >= 400 && resp.status < 500) {
            throw new PermanentException("Cancelacion rechazada (HTTP " + resp.status + "): " + resp.body);
        } else {
            throw new TransientException("Error transitorio en cancelacion (HTTP " + resp.status + ")");
        }
    }

    private void recordCancelResponse(Session session, String documentId, String response, Date now)
            throws BasicException {
        new PreparedSentence(session
                , "UPDATE FE_DOCUMENT SET CANCEL_RESPONSE = ?, UPDATED_AT = ? WHERE ID = ?"
                , new SerializerWriteBasic(new com.openbravo.data.loader.Datas[]{
                    com.openbravo.data.loader.Datas.STRING,
                    com.openbravo.data.loader.Datas.TIMESTAMP,
                    com.openbravo.data.loader.Datas.STRING}))
                .exec(new Object[]{response, new Timestamp(now.getTime()), documentId});
    }

    static boolean isSuccessResponse(String body) {
        return body != null && SUCCESS_TRUE.matcher(body).find();
    }

    static boolean isSifenRejected(String body) {
        return body != null && SIFEN_REJECTED.matcher(body).find();
    }

    void pollDocumentStatus(Session session, FacturaSendConfig config, Date now) throws BasicException {
        // Sondear documentos GENERADO con CDC y NEXT_POLL_AT <= ahora
        String sql = "SELECT ID, CDC, KUDE FROM FE_DOCUMENT WHERE STATUS = 'GENERATED' AND CDC IS NOT NULL "
                + "AND NEXT_POLL_AT IS NOT NULL AND NEXT_POLL_AT <= ? ORDER BY CREATED_AT ASC LIMIT 20";
        List<Object[]> rows = new PreparedSentence(session, sql,
                new SerializerWriteBasic(new com.openbravo.data.loader.Datas[]{
                    com.openbravo.data.loader.Datas.TIMESTAMP}),
                new SerializerReadBasic(new com.openbravo.data.loader.Datas[]{
                    com.openbravo.data.loader.Datas.STRING,
                    com.openbravo.data.loader.Datas.STRING,
                    com.openbravo.data.loader.Datas.STRING}))
                .list(new Object[]{new Timestamp(now.getTime())});

        for (Object[] row : rows) {
            String id = (String) row[0];
            String cdc = (String) row[1];
            String kude = (String) row[2];
            try {
                FacturaSendClient.Response estadoResp;
                try {
                    estadoResp = FacturaSendClient.pollStatus(config, cdc);
                } catch (IOException e) {
                    throw new TransientException("Error de red sondeando estado: " + e.getMessage());
                }
                String estado = estadoResp.body;
                String newStatus = normalizeEstado(estado);
                boolean terminal = "APPROVED".equals(newStatus) || "REJECTED".equals(newStatus)
                        || "CANCELLED".equals(newStatus);

                // Descargar KuDE cuando el documento queda aprobado y no se ha almacenado
                if ("APPROVED".equals(newStatus) && (kude == null || kude.isEmpty())) {
                    downloadAndStoreKude(session, config, cdc, id, now);
                }

                new PreparedSentence(session
                        , "UPDATE FE_DOCUMENT SET SIFEN_ESTADO = ?, STATUS = ?, UPDATED_AT = ?, "
                        + "APPROVED_AT = ?, NEXT_POLL_AT = ? WHERE ID = ?"
                        , new SerializerWriteBasic(new com.openbravo.data.loader.Datas[]{
                            com.openbravo.data.loader.Datas.STRING,
                            com.openbravo.data.loader.Datas.STRING,
                            com.openbravo.data.loader.Datas.TIMESTAMP,
                            com.openbravo.data.loader.Datas.TIMESTAMP,
                            com.openbravo.data.loader.Datas.TIMESTAMP,
                            com.openbravo.data.loader.Datas.STRING}))
                        .exec(buildStatusParams(config, newStatus, estado, now, terminal, id));
            } catch (TransientException e) {
                // Reprogramar sondeo
                Date nextPoll = new Date(now.getTime() + config.getPollSeconds() * 2 * 1000L);
                new PreparedSentence(session
                        , "UPDATE FE_DOCUMENT SET NEXT_POLL_AT = ?, UPDATED_AT = ? WHERE ID = ?"
                        , new SerializerWriteBasic(new com.openbravo.data.loader.Datas[]{
                            com.openbravo.data.loader.Datas.TIMESTAMP,
                            com.openbravo.data.loader.Datas.TIMESTAMP,
                            com.openbravo.data.loader.Datas.STRING}))
                        .exec(new Object[]{new Timestamp(nextPoll.getTime()), new Timestamp(now.getTime()), id});
            } catch (PermanentException e) {
                logger.log(Level.WARNING, "Error permanente sondeando documento " + id, e);
            }
        }
    }

    /** Descarga el KuDE de FacturaSend y lo almacena en FE_DOCUMENT.KUDE.
     *  Si el endpoint no esta disponible (p. ej. entorno de prueba), solo lo loguea
     *  y no falla el ciclo de sondeo. */
    void downloadAndStoreKude(Session session, FacturaSendConfig config, String cdc,
            String documentId, Date now) throws BasicException {
        try {
            FacturaSendClient.Response kudeResp;
            try {
                kudeResp = FacturaSendClient.getDeKude(config, cdc);
            } catch (IOException e) {
                logger.log(Level.WARNING, "No se pudo descargar KuDE para documento {0}: {1}",
                        new Object[]{documentId, e.getMessage()});
                return;
            }
            if (kudeResp.status >= 200 && kudeResp.status < 300 && kudeResp.body != null
                    && !kudeResp.body.isEmpty()) {
                new PreparedSentence(session
                        , "UPDATE FE_DOCUMENT SET KUDE = ?, UPDATED_AT = ? WHERE ID = ?"
                        , new SerializerWriteBasic(new com.openbravo.data.loader.Datas[]{
                            com.openbravo.data.loader.Datas.STRING,
                            com.openbravo.data.loader.Datas.TIMESTAMP,
                            com.openbravo.data.loader.Datas.STRING}))
                        .exec(new Object[]{kudeResp.body, new Timestamp(now.getTime()), documentId});
                logger.info("KuDE almacenado para documento " + documentId + " (CDC " + cdc + ")");
            }
        } catch (Exception e) {
            logger.log(Level.WARNING, "Error descargando KuDE para documento " + documentId, e);
        }
    }

    private Object[] buildStatusParams(FacturaSendConfig config, String newStatus, String rawEstado,
            Date now, boolean terminal, String id) {
        List<Object> params = new ArrayList<>();
        params.add(rawEstado);
        params.add(newStatus);
        params.add(new Timestamp(now.getTime()));
        if (terminal) {
            params.add(new Timestamp(now.getTime()));
        } else {
            params.add(null);
        }
        Date nextPoll = new Date(now.getTime() + config.getPollSeconds() * 1000L);
        params.add(new Timestamp(nextPoll.getTime()));
        params.add(id);
        return params.toArray();
    }

    private String normalizeEstado(String estado) {
        if (estado == null) {
            return "GENERATED";
        }
        String e = estado.toUpperCase().trim();
        if (e.contains("APROBAD") || e.contains("APPROV")) {
            return "APPROVED";
        }
        if (e.contains("RECHAZ") || e.contains("REJECT")) {
            return "REJECTED";
        }
        if (e.contains("CANCEL")) {
            return "CANCELLED";
        }
        return "GENERATED";
    }

    private void markOutboxSent(Session session, String id, Date now) throws BasicException {
        new PreparedSentence(session
                , "UPDATE FE_OUTBOX SET STATUS = 'SENT', UPDATED_AT = ?, LOCKED_BY = NULL, LOCKED_UNTIL = NULL WHERE ID = ?"
                , new SerializerWriteBasic(new com.openbravo.data.loader.Datas[]{
                    com.openbravo.data.loader.Datas.TIMESTAMP,
                    com.openbravo.data.loader.Datas.STRING}))
                .exec(new Object[]{new Timestamp(now.getTime()), id});
    }

    private void markOutboxFailed(Session session, String id, String error, int attempts, Date now) throws BasicException {
        new PreparedSentence(session
                , "UPDATE FE_OUTBOX SET STATUS = 'FAILED', LAST_ERROR = ?, ATTEMPTS = ?, UPDATED_AT = ?, "
                + "LOCKED_BY = NULL, LOCKED_UNTIL = NULL WHERE ID = ?"
                , new SerializerWriteBasic(new com.openbravo.data.loader.Datas[]{
                    com.openbravo.data.loader.Datas.STRING,
                    com.openbravo.data.loader.Datas.INT,
                    com.openbravo.data.loader.Datas.TIMESTAMP,
                    com.openbravo.data.loader.Datas.STRING}))
                .exec(new Object[]{error, attempts, new Timestamp(now.getTime()), id});
    }

    private void markOutboxDead(Session session, String id, String error, int attempts, Date now) throws BasicException {
        new PreparedSentence(session
                , "UPDATE FE_OUTBOX SET STATUS = 'DEAD', LAST_ERROR = ?, ATTEMPTS = ?, UPDATED_AT = ?, "
                + "LOCKED_BY = NULL, LOCKED_UNTIL = NULL WHERE ID = ?"
                , new SerializerWriteBasic(new com.openbravo.data.loader.Datas[]{
                    com.openbravo.data.loader.Datas.STRING,
                    com.openbravo.data.loader.Datas.INT,
                    com.openbravo.data.loader.Datas.TIMESTAMP,
                    com.openbravo.data.loader.Datas.STRING}))
                .exec(new Object[]{error, attempts, new Timestamp(now.getTime()), id});
    }

    private void markDocumentReview(Session session, String documentId) throws BasicException {
        new PreparedSentence(session
                , "UPDATE FE_DOCUMENT SET STATUS = 'REVIEW', UPDATED_AT = ? WHERE ID = ?"
                , new SerializerWriteBasic(new com.openbravo.data.loader.Datas[]{
                    com.openbravo.data.loader.Datas.TIMESTAMP,
                    com.openbravo.data.loader.Datas.STRING}))
                .exec(new Object[]{new Timestamp(System.currentTimeMillis()), documentId});
    }

    private void markDocumentError(Session session, String documentId, String error, Date now) throws BasicException {
        new PreparedSentence(session
                , "UPDATE FE_DOCUMENT SET STATUS = 'ERROR', ERROR = ?, UPDATED_AT = ? WHERE ID = ?"
                , new SerializerWriteBasic(new com.openbravo.data.loader.Datas[]{
                    com.openbravo.data.loader.Datas.STRING,
                    com.openbravo.data.loader.Datas.TIMESTAMP,
                    com.openbravo.data.loader.Datas.STRING}))
                .exec(new Object[]{error, new Timestamp(now.getTime()), documentId});
    }

    private Date backoff(int attempt, int pollSeconds) {
        long base = pollSeconds * 1000L;
        long delay = Math.min(base * (1L << Math.min(attempt - 1, 6)), 3600000L); // tope 1 hora
        return new Date(System.currentTimeMillis() + delay);
    }

    private String extractCdc(String body) {
        int idx = body.indexOf("\"cdc\"");
        if (idx < 0) return null;
        int start = body.indexOf(':', idx) + 1;
        int end = body.indexOf('"', start + 1);
        if (end < 0) return null;
        return body.substring(start + 1, end).trim();
    }

    private String extractXml(String body) {
        int idx = body.indexOf("\"xml\"");
        if (idx < 0) return null;
        int start = body.indexOf(':', idx) + 1;
        int end = body.indexOf('"', start + 1);
        if (end < 0) return null;
        return body.substring(start + 1, end).trim();
    }

    private String extractQr(String body) {
        int idx = body.indexOf("\"qr\"");
        if (idx < 0) return null;
        int start = body.indexOf(':', idx) + 1;
        int end = body.indexOf('"', start + 1);
        if (end < 0) return null;
        return body.substring(start + 1, end).trim();
    }

    private String extractEstado(String body) {
        int idx = body.indexOf("\"estado\"");
        if (idx < 0) {
            idx = body.indexOf("\"status\"");
        }
        if (idx < 0) return null;
        int start = body.indexOf(':', idx) + 1;
        int end = body.indexOf('"', start + 1);
        if (end < 0) return null;
        return body.substring(start + 1, end).trim();
    }

    /** Carga propiedades de runtime para crear sesion de BD. */
    private AppProperties getRuntimeProps() {
        return runtimeProps;
    }

    /** Excepcion transitoria: reintentar con backoff. */
    private static final class TransientException extends RuntimeException {
        TransientException(String msg) {
            super(msg);
        }
    }

    /** Excepcion permanente: no reintentar. */
    private static final class PermanentException extends RuntimeException {
        PermanentException(String msg) {
            super(msg);
        }
    }
}
