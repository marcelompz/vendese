//    vendese - Touch Friendly Point Of Sale
//
//    This file is part of vendese (GPLv3). See LICENSE.md.
//
//    Escritor transaccional del outbox fiscal FacturaSend. Encola
//    documentos electronicos dentro de la misma transaccion que el ticket,
//    sin bloquear la venta y sin propagar excepciones al flujo de cobro.
package com.openbravo.pos.fiscal.facturasend;

import com.openbravo.basic.BasicException;
import com.openbravo.data.loader.DataParams;
import com.openbravo.data.loader.PreparedSentence;
import com.openbravo.data.loader.SerializerWriteBasic;
import com.openbravo.data.loader.Session;
import com.openbravo.data.loader.StaticSentence;
import com.openbravo.pos.ticket.TicketInfo;
import java.util.Date;
import java.util.UUID;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Escribe documentos fiscales FacturaSend en el outbox transaccional.
 * Se ejecuta dentro de {@link com.openbravo.pos.forms.datalogic.DataLogicTicketStore#saveTicket}
 * para crear {@code FE_DOCUMENT} y {@code FE_OUTBOX(EMIT)} en la misma
 * transaccion que el ticket. Nunca propaga excepciones a la venta.
 */
public final class FiscalOutboxWriter {

    private static final Logger logger = Logger.getLogger("com.openbravo.pos.fiscal.facturasend.FiscalOutboxWriter");

    private FiscalOutboxWriter() {
    }

    /**
     * Encola una factura electronica para un ticket guardado, dentro de la
     * misma sesion/transaccion.
     *
     * @param session sesion de BD activa (misma transaccion del ticket)
     * @param ticket  informacion del ticket de venta
     */
    public static void enqueueInvoice(Session session, TicketInfo ticket) {
        try {
            // FacturaSend deshabilitado: no-op total
            FacturaSendConfig config = FacturaSendConfig.current();
            if (config == null || !config.isEnabled()) {
                return;
            }

            // Fase 1: solo facturas normales
            if (ticket.getTicketType() != TicketInfo.RECEIPT_NORMAL) {
                return;
            }

            // Construir payload y validar
            FiscalNumberingService numbering = new FiscalNumberingService(session, config.getTenantId(),
                    config.getEstablishment(), config.getPoint());
            int docNumber = numbering.nextNumber(SifenConstants.DOC_TYPE_FACTURA);
            String payload = FacturaSendMapper.mapTicketToDe(ticket, docNumber,
                    config.getEstablishment(), config.getPoint(), config.getSeries(), config);

            FiscalPayloadValidator.ValidationResult validation = FiscalPayloadValidator.validate(ticket, config);
            if (!validation.valid) {
                // Documento en ERROR sin outbox (validacion local fallida)
                insertDocumentError(session, ticket, docNumber, payload, String.join("; ", validation.errors));
                return;
            }

            // Insertar FE_DOCUMENT + FE_OUTBOX(EMIT) en la misma transaccion
            String documentId = UUID.randomUUID().toString();
            Date now = new Date();
            String idempotencyKey = documentId + ":EMIT";

            new PreparedSentence(session
                    , "INSERT INTO FE_DOCUMENT (ID, TENANT_ID, ENVIRONMENT, DRAFT, TICKET_ID, TICKET_TYPE, "
                    + "DOC_TYPE, ESTABLECIMIENTO, PUNTO, SERIE, DOC_NUMBER, NUMBER_TEXT, CDC, STATUS, SIFEN_ESTADO, "
                    + "TOTAL, CURRENCY, CUSTOMER_ID, CUSTOMER_RUC, CUSTOMER_NAME, REQUEST_PAYLOAD, RESPONSE_PAYLOAD, "
                    + "ERROR, CREATED_AT, UPDATED_AT) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)"
                    , new SerializerWriteBasic(new com.openbravo.data.loader.Datas[]{
                        com.openbravo.data.loader.Datas.STRING, com.openbravo.data.loader.Datas.STRING,
                        com.openbravo.data.loader.Datas.STRING, com.openbravo.data.loader.Datas.INT,
                        com.openbravo.data.loader.Datas.STRING, com.openbravo.data.loader.Datas.INT,
                        com.openbravo.data.loader.Datas.INT, com.openbravo.data.loader.Datas.INT,
                        com.openbravo.data.loader.Datas.STRING, com.openbravo.data.loader.Datas.STRING,
                        com.openbravo.data.loader.Datas.INT, com.openbravo.data.loader.Datas.STRING,
                        com.openbravo.data.loader.Datas.STRING, com.openbravo.data.loader.Datas.STRING,
                        com.openbravo.data.loader.Datas.STRING, com.openbravo.data.loader.Datas.DOUBLE,
                        com.openbravo.data.loader.Datas.STRING, com.openbravo.data.loader.Datas.STRING,
                        com.openbravo.data.loader.Datas.STRING, com.openbravo.data.loader.Datas.STRING,
                        com.openbravo.data.loader.Datas.STRING, com.openbravo.data.loader.Datas.STRING,
                        com.openbravo.data.loader.Datas.STRING, com.openbravo.data.loader.Datas.TIMESTAMP,
                        com.openbravo.data.loader.Datas.TIMESTAMP}))
                    .exec(new Object[]{
                        documentId, config.getTenantId(), config.getEnvironment(),
                        config.isDraftMode() ? 1 : 0, ticket.getId(), ticket.getTicketType(),
                        SifenConstants.DOC_TYPE_FACTURA, config.getEstablishment(), config.getPoint(),
                        config.getSeries(), docNumber, null, null, "PENDING", null,
                        ticket.getTotal(), "PYG", ticket.getCustomerId(), ticket.getCustomer() != null ? ticket.getCustomer().getTaxid() : null,
                        ticket.getCustomer() != null ? ticket.getCustomer().getName() : null, payload, null,
                        null, now, now});

            new PreparedSentence(session
                    , "INSERT INTO FE_OUTBOX (ID, DOCUMENT_ID, OPERATION, IDEMPOTENCY_KEY, PAYLOAD, STATUS, "
                    + "ATTEMPTS, LAST_ERROR, NEXT_ATTEMPT_AT, LOCKED_BY, LOCKED_UNTIL, CREATED_AT, UPDATED_AT) "
                    + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)"
                    , new SerializerWriteBasic(new com.openbravo.data.loader.Datas[]{
                        com.openbravo.data.loader.Datas.STRING, com.openbravo.data.loader.Datas.STRING,
                        com.openbravo.data.loader.Datas.STRING, com.openbravo.data.loader.Datas.STRING,
                        com.openbravo.data.loader.Datas.STRING, com.openbravo.data.loader.Datas.STRING,
                        com.openbravo.data.loader.Datas.INT, com.openbravo.data.loader.Datas.STRING,
                        com.openbravo.data.loader.Datas.TIMESTAMP, com.openbravo.data.loader.Datas.STRING,
                        com.openbravo.data.loader.Datas.TIMESTAMP, com.openbravo.data.loader.Datas.TIMESTAMP,
                        com.openbravo.data.loader.Datas.TIMESTAMP}))
                    .exec(new Object[]{
                        UUID.randomUUID().toString(), documentId, "EMIT", idempotencyKey, payload,
                        "PENDING", 0, null, null, null, null, now, now});

        } catch (Exception e) {
            // Nunca propagar al flujo de venta: cualquier error del esquema fiscal
            // (tabla inexistente, BD sin migrar, etc.) se loguea y se ignora
            logger.log(Level.SEVERE, "Error encolando documento fiscal FacturaSend (venta continua sin FE)", e);
        }
    }

    private static void insertDocumentError(Session session, TicketInfo ticket, int docNumber,
            String payload, String errorMessage) throws BasicException {
        try {
            String documentId = UUID.randomUUID().toString();
            Date now = new Date();
            FacturaSendConfig config = FacturaSendConfig.current();

            new PreparedSentence(session
                    , "INSERT INTO FE_DOCUMENT (ID, TENANT_ID, ENVIRONMENT, DRAFT, TICKET_ID, TICKET_TYPE, "
                    + "DOC_TYPE, ESTABLECIMIENTO, PUNTO, SERIE, DOC_NUMBER, NUMBER_TEXT, CDC, STATUS, SIFEN_ESTADO, "
                    + "TOTAL, CURRENCY, CUSTOMER_ID, CUSTOMER_RUC, CUSTOMER_NAME, REQUEST_PAYLOAD, RESPONSE_PAYLOAD, "
                    + "ERROR, CREATED_AT, UPDATED_AT) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)"
                    , new SerializerWriteBasic(new com.openbravo.data.loader.Datas[]{
                        com.openbravo.data.loader.Datas.STRING, com.openbravo.data.loader.Datas.STRING,
                        com.openbravo.data.loader.Datas.STRING, com.openbravo.data.loader.Datas.INT,
                        com.openbravo.data.loader.Datas.STRING, com.openbravo.data.loader.Datas.INT,
                        com.openbravo.data.loader.Datas.INT, com.openbravo.data.loader.Datas.INT,
                        com.openbravo.data.loader.Datas.STRING, com.openbravo.data.loader.Datas.STRING,
                        com.openbravo.data.loader.Datas.INT, com.openbravo.data.loader.Datas.STRING,
                        com.openbravo.data.loader.Datas.STRING, com.openbravo.data.loader.Datas.STRING,
                        com.openbravo.data.loader.Datas.STRING, com.openbravo.data.loader.Datas.DOUBLE,
                        com.openbravo.data.loader.Datas.STRING, com.openbravo.data.loader.Datas.STRING,
                        com.openbravo.data.loader.Datas.STRING, com.openbravo.data.loader.Datas.STRING,
                        com.openbravo.data.loader.Datas.STRING, com.openbravo.data.loader.Datas.STRING,
                        com.openbravo.data.loader.Datas.STRING, com.openbravo.data.loader.Datas.TIMESTAMP,
                        com.openbravo.data.loader.Datas.TIMESTAMP}))
                    .exec(new Object[]{
                        documentId, config != null ? config.getTenantId() : null,
                        config != null ? config.getEnvironment() : "test",
                        config != null && config.isDraftMode() ? 1 : 0,
                        ticket.getId(), ticket.getTicketType(),
                        SifenConstants.DOC_TYPE_FACTURA,
                        config != null ? config.getEstablishment() : 1,
                        config != null ? config.getPoint() : "001",
                        config != null ? config.getSeries() : null,
                        docNumber, null, null, "ERROR", null,
                        ticket.getTotal(), "PYG", ticket.getCustomerId(),
                        ticket.getCustomer() != null ? ticket.getCustomer().getTaxid() : null,
                        ticket.getCustomer() != null ? ticket.getCustomer().getName() : null,
                        payload, null, errorMessage, now, now});
        } catch (Exception e) {
            logger.log(Level.SEVERE, "Error guardando documento fiscal en ERROR", e);
        }
    }

    /**
     * Encola la cancelacion de un documento fiscal ya emitido.
     *
     * @param session sesion de BD activa
     * @param documentId ID del FE_DOCUMENT a cancelar
     * @param cdc CDC del documento original
     * @param reason motivo de cancelacion
     */
    public static void enqueueCancel(Session session, String documentId, String cdc, String reason) {
        try {
            FacturaSendConfig config = FacturaSendConfig.current();
            if (config == null || !config.isEnabled()) {
                return;
            }

            String cancelReason = reason != null ? reason : "Cancelacion solicitada";
            String payload = "{\"evento\":\"cancelacion\",\"cdc\":"
                    + FiscalJson.escape(cdc != null ? cdc : "")
                    + ",\"motivo\":" + FiscalJson.escape(cancelReason) + "}";

            Date now = new Date();
            String idempotencyKey = documentId + ":CANCEL";

            new PreparedSentence(session
                    , "INSERT INTO FE_OUTBOX (ID, DOCUMENT_ID, OPERATION, IDEMPOTENCY_KEY, PAYLOAD, STATUS, "
                    + "ATTEMPTS, LAST_ERROR, NEXT_ATTEMPT_AT, LOCKED_BY, LOCKED_UNTIL, CREATED_AT, UPDATED_AT) "
                    + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)"
                    , new SerializerWriteBasic(new com.openbravo.data.loader.Datas[]{
                        com.openbravo.data.loader.Datas.STRING, com.openbravo.data.loader.Datas.STRING,
                        com.openbravo.data.loader.Datas.STRING, com.openbravo.data.loader.Datas.STRING,
                        com.openbravo.data.loader.Datas.STRING, com.openbravo.data.loader.Datas.STRING,
                        com.openbravo.data.loader.Datas.INT, com.openbravo.data.loader.Datas.STRING,
                        com.openbravo.data.loader.Datas.TIMESTAMP, com.openbravo.data.loader.Datas.STRING,
                        com.openbravo.data.loader.Datas.TIMESTAMP, com.openbravo.data.loader.Datas.TIMESTAMP,
                        com.openbravo.data.loader.Datas.TIMESTAMP}))
                    .exec(new Object[]{
                        UUID.randomUUID().toString(), documentId, "CANCEL", idempotencyKey, payload,
                        "PENDING", 0, null, null, null, null, now, now});

            new PreparedSentence(session
                    , "UPDATE FE_DOCUMENT SET CANCEL_REASON = ?, UPDATED_AT = ? WHERE ID = ?"
                    , new SerializerWriteBasic(new com.openbravo.data.loader.Datas[]{
                        com.openbravo.data.loader.Datas.STRING,
                        com.openbravo.data.loader.Datas.TIMESTAMP,
                        com.openbravo.data.loader.Datas.STRING}))
                    .exec(new Object[]{cancelReason, now, documentId});

        } catch (Exception e) {
            logger.log(Level.SEVERE, "Error encolando cancelacion fiscal (venta continua sin FE)", e);
        }
    }

    /**
     * Encola una nota de credito para un ticket de devolucion.
     *
     * @param session sesion de BD activa (misma transaccion del ticket)
     * @param ticket informacion del ticket (devolucion)
     * @param cdcReferencia CDC de la factura original
     * @param numeroReferencia numero de la factura original
     * @param fechaReferencia fecha de emision de la factura original
     */
    public static void enqueueCreditNote(Session session, TicketInfo ticket,
            String cdcReferencia, String numeroReferencia, String fechaReferencia) {
        try {
            FacturaSendConfig config = FacturaSendConfig.current();
            if (config == null || !config.isEnabled()) {
                return;
            }

            if (ticket.getTicketType() != TicketInfo.RECEIPT_NORMAL) {
                return;
            }

            FiscalNumberingService numbering = new FiscalNumberingService(session, config.getTenantId(),
                    config.getEstablishment(), config.getPoint());
            int docNumber = numbering.nextNumber(SifenConstants.DOC_TYPE_NOTA_CREDITO);
            String payload = FacturaSendMapper.mapTicketToNotaCredito(ticket, docNumber,
                    config.getEstablishment(), config.getPoint(), config.getSeries(), config,
                    cdcReferencia, numeroReferencia, fechaReferencia);

            FiscalPayloadValidator.ValidationResult validation = FiscalPayloadValidator.validate(ticket, config);
            if (!validation.valid) {
                insertDocumentError(session, ticket, docNumber, payload, String.join("; ", validation.errors));
                return;
            }

            String documentId = UUID.randomUUID().toString();
            Date now = new Date();
            String idempotencyKey = documentId + ":EMIT";

            new PreparedSentence(session
                    , "INSERT INTO FE_DOCUMENT (ID, TENANT_ID, ENVIRONMENT, DRAFT, TICKET_ID, TICKET_TYPE, "
                    + "DOC_TYPE, ESTABLECIMIENTO, PUNTO, SERIE, DOC_NUMBER, NUMBER_TEXT, CDC, STATUS, SIFEN_ESTADO, "
                    + "TOTAL, CURRENCY, CUSTOMER_ID, CUSTOMER_RUC, CUSTOMER_NAME, REQUEST_PAYLOAD, RESPONSE_PAYLOAD, "
                    + "ERROR, CREATED_AT, UPDATED_AT) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)"
                    , new SerializerWriteBasic(new com.openbravo.data.loader.Datas[]{
                        com.openbravo.data.loader.Datas.STRING, com.openbravo.data.loader.Datas.STRING,
                        com.openbravo.data.loader.Datas.STRING, com.openbravo.data.loader.Datas.INT,
                        com.openbravo.data.loader.Datas.STRING, com.openbravo.data.loader.Datas.INT,
                        com.openbravo.data.loader.Datas.INT, com.openbravo.data.loader.Datas.INT,
                        com.openbravo.data.loader.Datas.STRING, com.openbravo.data.loader.Datas.STRING,
                        com.openbravo.data.loader.Datas.INT, com.openbravo.data.loader.Datas.STRING,
                        com.openbravo.data.loader.Datas.STRING, com.openbravo.data.loader.Datas.STRING,
                        com.openbravo.data.loader.Datas.STRING, com.openbravo.data.loader.Datas.DOUBLE,
                        com.openbravo.data.loader.Datas.STRING, com.openbravo.data.loader.Datas.STRING,
                        com.openbravo.data.loader.Datas.STRING, com.openbravo.data.loader.Datas.STRING,
                        com.openbravo.data.loader.Datas.STRING, com.openbravo.data.loader.Datas.STRING,
                        com.openbravo.data.loader.Datas.STRING, com.openbravo.data.loader.Datas.TIMESTAMP,
                        com.openbravo.data.loader.Datas.TIMESTAMP}))
                    .exec(new Object[]{
                        documentId, config.getTenantId(), config.getEnvironment(),
                        config.isDraftMode() ? 1 : 0, ticket.getId(), ticket.getTicketType(),
                        SifenConstants.DOC_TYPE_NOTA_CREDITO, config.getEstablishment(), config.getPoint(),
                        config.getSeries(), docNumber, null, null, "PENDING", null,
                        ticket.getTotal(), "PYG", ticket.getCustomerId(), ticket.getCustomer() != null ? ticket.getCustomer().getTaxid() : null,
                        ticket.getCustomer() != null ? ticket.getCustomer().getName() : null, payload, null,
                        null, now, now});

            new PreparedSentence(session
                    , "INSERT INTO FE_OUTBOX (ID, DOCUMENT_ID, OPERATION, IDEMPOTENCY_KEY, PAYLOAD, STATUS, "
                    + "ATTEMPTS, LAST_ERROR, NEXT_ATTEMPT_AT, LOCKED_BY, LOCKED_UNTIL, CREATED_AT, UPDATED_AT) "
                    + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)"
                    , new SerializerWriteBasic(new com.openbravo.data.loader.Datas[]{
                        com.openbravo.data.loader.Datas.STRING, com.openbravo.data.loader.Datas.STRING,
                        com.openbravo.data.loader.Datas.STRING, com.openbravo.data.loader.Datas.STRING,
                        com.openbravo.data.loader.Datas.STRING, com.openbravo.data.loader.Datas.STRING,
                        com.openbravo.data.loader.Datas.INT, com.openbravo.data.loader.Datas.STRING,
                        com.openbravo.data.loader.Datas.TIMESTAMP, com.openbravo.data.loader.Datas.STRING,
                        com.openbravo.data.loader.Datas.TIMESTAMP, com.openbravo.data.loader.Datas.TIMESTAMP,
                        com.openbravo.data.loader.Datas.TIMESTAMP}))
                    .exec(new Object[]{
                        UUID.randomUUID().toString(), documentId, "EMIT", idempotencyKey, payload,
                        "PENDING", 0, null, null, null, null, now, now});

        } catch (Exception e) {
            logger.log(Level.SEVERE, "Error encolando nota de credito fiscal (venta continua sin FE)", e);
        }
    }
}

