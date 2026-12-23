//    vendese - Touch Friendly Point Of Sale
//
//    This file is part of vendese (GPLv3). See LICENSE.md.
//
//    Numerador local de documentos electronicos FacturaSend (SIFEN).
//    Asigna numeros de secuencia por (tenant, establecimiento, punto, tipo
//    de documento) usando bloqueo optimista para soportar multi-terminal.
package com.openbravo.pos.fiscal.facturasend;

import com.openbravo.basic.BasicException;
import com.openbravo.data.loader.PreparedSentence;
import com.openbravo.data.loader.SerializerReadBasic;
import com.openbravo.data.loader.SerializerWriteBasic;
import com.openbravo.data.loader.Session;
import com.openbravo.data.loader.StaticSentence;
import com.openbravo.data.loader.Vectorer;
import java.util.Date;
import java.util.List;
import java.util.UUID;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Servicio de numeracion de documentos electronicos FacturaSend.
 * Asigna NEXT_NUMBER de forma atomica mediante UPDATE condicional con
 * reintentos ante colisiones de multi-terminal.
 */
public final class FiscalNumberingService {

    private static final Logger logger = Logger.getLogger("com.openbravo.pos.fiscal.facturasend.FiscalNumberingService");

    private final Session session;
    private final String tenantId;
    private final int establishment;
    private final String point;

    public FiscalNumberingService(Session session, String tenantId, int establishment, String point) {
        this.session = session;
        this.tenantId = tenantId;
        this.establishment = establishment;
        this.point = point;
    }

    /**
     * Asigna el siguiente numero para el tipo de documento dado, dentro de
     * la misma transacción de la sesion. Crea la fila de numerador si no
     * existe.
     *
     * @param docType tipo de documento SIFEN (1 factura, 5 NC, 6 ND, 7 remision)
     * @return numero asignado (a partir de 1)
     * @throws BasicException si falla el acceso a BD
     */
    public int nextNumber(int docType) throws BasicException {
        String serie = null;
        int maxAttempts = 10;
        for (int attempt = 0; attempt < maxAttempts; attempt++) {
            try {
                // Leer fila actual
                Object[] row = (Object[]) new StaticSentence(session
                        , "SELECT NEXT_NUMBER FROM FE_NUMBERING WHERE TENANT_ID = ? AND ESTABLECIMIENTO = ? AND PUNTO = ? AND DOC_TYPE = ?"
                        , new SerializerWriteBasic(new com.openbravo.data.loader.Datas[]{
                            com.openbravo.data.loader.Datas.STRING,
                            com.openbravo.data.loader.Datas.INT,
                            com.openbravo.data.loader.Datas.STRING,
                            com.openbravo.data.loader.Datas.INT})
                        , new SerializerReadBasic(new com.openbravo.data.loader.Datas[]{com.openbravo.data.loader.Datas.INT}))
                        .find(new Object[]{tenantId, establishment, point, docType});

                int nextNumber;
                if (row == null) {
                    // Crear fila inicial
                    nextNumber = 1;
                    new PreparedSentence(session
                            , "INSERT INTO FE_NUMBERING (TENANT_ID, ESTABLECIMIENTO, PUNTO, DOC_TYPE, SERIE, NEXT_NUMBER, UPDATED_AT) VALUES (?, ?, ?, ?, ?, ?, ?)"
                            , new SerializerWriteBasic(new com.openbravo.data.loader.Datas[]{
                                com.openbravo.data.loader.Datas.STRING,
                                com.openbravo.data.loader.Datas.INT,
                                com.openbravo.data.loader.Datas.STRING,
                                com.openbravo.data.loader.Datas.INT,
                                com.openbravo.data.loader.Datas.STRING,
                                com.openbravo.data.loader.Datas.INT,
                                com.openbravo.data.loader.Datas.TIMESTAMP}))
                            .exec(new Object[]{tenantId, establishment, point, docType, serie, nextNumber, new Date()});
                } else {
                    nextNumber = ((Number) row[0]).intValue();
                }

                // Intentar actualizar de forma condicional (bloqueo optimista)
                int updated = new PreparedSentence(session
                        , "UPDATE FE_NUMBERING SET NEXT_NUMBER = ?, UPDATED_AT = ? WHERE TENANT_ID = ? AND ESTABLECIMIENTO = ? AND PUNTO = ? AND DOC_TYPE = ? AND NEXT_NUMBER = ?"
                        , new SerializerWriteBasic(new com.openbravo.data.loader.Datas[]{
                            com.openbravo.data.loader.Datas.INT,
                            com.openbravo.data.loader.Datas.TIMESTAMP,
                            com.openbravo.data.loader.Datas.STRING,
                            com.openbravo.data.loader.Datas.INT,
                            com.openbravo.data.loader.Datas.STRING,
                            com.openbravo.data.loader.Datas.INT,
                            com.openbravo.data.loader.Datas.INT}))
                        .exec(new Object[]{nextNumber + 1, new Date(), tenantId, establishment, point, docType, nextNumber});

                if (updated > 0) {
                    return nextNumber;
                }
                // Colision: otro terminal tomo el numero, reintentar
                logger.fine("Colision de numeracion, reintento " + (attempt + 1));
            } catch (BasicException e) {
                logger.log(Level.WARNING, "Error asignando numero FE", e);
                throw e;
            }
        }
        throw new BasicException("No se pudo asignar numero FE tras " + maxAttempts + " intentos");
    }
}
