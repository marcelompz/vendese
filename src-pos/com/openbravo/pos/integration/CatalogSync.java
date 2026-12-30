//    vendese - Touch Friendly Point Of Sale
//
//    This file is part of vendese (GPLv3). See LICENSE.md.
package com.openbravo.pos.integration;

import com.openbravo.basic.BasicException;
import com.openbravo.data.loader.Datas;
import com.openbravo.data.loader.PreparedSentence;
import com.openbravo.data.loader.SerializerReadBasic;
import com.openbravo.data.loader.SerializerWriteBasic;
import com.openbravo.data.loader.Session;
import com.openbravo.data.loader.StaticSentence;
import com.openbravo.pos.forms.AppProperties;
import com.openbravo.pos.forms.AppViewConnection;
import java.io.IOException;
import java.sql.Timestamp;
import java.util.List;
import java.util.UUID;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Sincronización incremental de catálogo desde OmniFlow (Fase 3).
 * Obtiene {@code GET /catalog/changes?since=<último_sync>} y aplica las
 * modificaciones a las tablas locales CATEGORIES, PRODUCTS y TAXES usando
 * EXTERNAL_ENTITY_MAP para mapear IDs externos a IDs locales sin duplicados.
 * Nunca bloquea la venta: cualquier falla se registra y el ciclo se
 * reprograma para el siguiente intento.
 */
public final class CatalogSync {

    public static final class SyncResult {
        public final int count;
        public final String nextCursor;
        public final boolean hasMore;
        public SyncResult(int count, String nextCursor, boolean hasMore) {
            this.count = count;
            this.nextCursor = nextCursor;
            this.hasMore = hasMore;
        }
    }

    private static final Logger logger = Logger.getLogger("com.openbravo.pos.integration.CatalogSync");

    private CatalogSync() {
    }

    /**
     * Ejecuta un ciclo de sincronización de catálogo.
     * @param session sesión de BD ya abierta.
     * @param since timestamp ISO del último sync exitoso (puede ser null para
     *              sincronización completa inicial).
     * @return número de ítems sincronizados, o -1 si hubo error de red.
     * @throws BasicException si hay error de base de datos.
     */
    public static SyncResult sync(Session session, String since) throws BasicException {
        IntegrationConfig config = IntegrationConfig.current();
        if (config == null || !config.isEnabled()) {
            return new SyncResult(0, since, false);
        }

        String url = config.catalogChangesUrl(since);
        VendeseHttpClient.Response response;
        try {
            response = VendeseHttpClient.getCatalogChanges(config, url);
        } catch (IOException e) {
            logger.log(Level.WARNING, "Error de red obteniendo cambios de catálogo desde {0}: {1}",
                    new Object[]{url, e.getMessage()});
            return new SyncResult(-1, since, false);
        }

        if (response.status >= 400) {
            logger.log(Level.WARNING, "OmniFlow rechazó cambios de catálogo (HTTP {0}): {1}",
                    new Object[]{response.status, response.body});
            return new SyncResult(-1, since, false);
        }

        List<CatalogItem> items = CatalogParser.parseCatalogChanges(response.body);
        if (items.isEmpty()) {
            return new SyncResult(0, CatalogParser.extractNextCursor(response.body), CatalogParser.extractHasMore(response.body));
        }

        try {
            session.begin();
        } catch (java.sql.SQLException e) {
            throw new BasicException(e);
        }
        int synced = 0;
        for (CatalogItem item : items) {
            try {
                applyItem(session, item);
                synced++;
            } catch (BasicException e) {
                logger.log(Level.WARNING, "No se pudo sincronizar ítem {0} ({1}): {2}",
                        new Object[]{item.externalId, item.entityType, e.getMessage()});
            }
        }
        try {
            session.commit();
        } catch (java.sql.SQLException e) {
            throw new BasicException(e);
        }
        String nextCursor = CatalogParser.extractNextCursor(response.body);
        boolean hasMore = CatalogParser.extractHasMore(response.body);
        if (nextCursor == null) {
            String serverTime = CatalogParser.extractServerTime(response.body);
            if (serverTime != null) {
                nextCursor = serverTime;
            } else {
                nextCursor = since;
            }
        }
        return new SyncResult(synced, nextCursor, hasMore);
    }

    private static void applyItem(Session session, CatalogItem item) throws BasicException {
        if (item.isCategory()) {
            applyCategory(session, item);
        } else if (item.isProduct()) {
            applyProduct(session, item);
        } else if (item.isTax()) {
            applyTax(session, item);
        }
    }

    private static void applyCategory(Session session, CatalogItem item) throws BasicException {
        String localId = findLocalId(session, "CATEGORY", item.externalId);
        boolean exists = localId != null;
        String id = exists ? localId : UUID.randomUUID().toString();

        if (exists) {
            new PreparedSentence(session
                    , "UPDATE CATEGORIES SET NAME = ?, CATSHOWNAME = ? WHERE ID = ?"
                    , new SerializerWriteBasic(new Datas[]{
                            Datas.STRING, Datas.INT, Datas.STRING}))
                    .exec(new Object[]{item.name,
                            item.catShowName != null ? item.catShowName : 1, id});
        } else {
            new PreparedSentence(session
                    , "INSERT INTO CATEGORIES (ID, NAME, PARENTID, CATSHOWNAME) VALUES (?, ?, ?, ?)"
                    , new SerializerWriteBasic(new Datas[]{
                            Datas.STRING, Datas.STRING, Datas.STRING, Datas.INT}))
                    .exec(new Object[]{id, item.name,
                            resolveParentCategoryId(session, item.parentId),
                            item.catShowName != null ? item.catShowName : 1});
            insertExternalEntityMap(session, "CATEGORY", item.externalId, id);
        }
    }

    private static void applyProduct(Session session, CatalogItem item) throws BasicException {
        String localId = findLocalId(session, "PRODUCT", item.externalId);
        boolean exists = localId != null;
        String id = exists ? localId : UUID.randomUUID().toString();

        String categoryId = resolveParentCategoryId(session, item.parentId);
        String taxCatId = resolveTaxCategoryId(session, null);

        if (exists) {
            new PreparedSentence(session
                    , "UPDATE PRODUCTS SET NAME = ?, REFERENCE = ?, CODE = ?, CATEGORY = ?, "
                    + "TAXCAT = ?, PRICEBUY = ?, PRICESELL = ? WHERE ID = ?"
                    , new SerializerWriteBasic(new Datas[]{
                            Datas.STRING, Datas.STRING, Datas.STRING, Datas.STRING,
                            Datas.STRING, Datas.DOUBLE, Datas.DOUBLE, Datas.STRING}))
                    .exec(new Object[]{item.name,
                            item.reference != null ? item.reference : item.externalId,
                            item.code != null ? item.code : item.externalId,
                            categoryId, taxCatId,
                            item.priceBuy != null ? item.priceBuy : 0.0,
                            item.priceSell != null ? item.priceSell : 0.0, id});
        } else {
            new PreparedSentence(session
                    , "INSERT INTO PRODUCTS (ID, REFERENCE, CODE, NAME, PRICEBUY, PRICESELL, "
                    + "CATEGORY, TAXCAT, ISSERVICE, ISKITCHEN, ISVPRICE, ISVERPATRIB, "
                    + "TEXTTIP, WARRANTY, STOCKUNITS) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)"
                    , new SerializerWriteBasic(new Datas[]{
                            Datas.STRING, Datas.STRING, Datas.STRING, Datas.STRING,
                            Datas.DOUBLE, Datas.DOUBLE, Datas.STRING, Datas.STRING,
                            Datas.INT, Datas.INT, Datas.INT, Datas.INT,
                            Datas.STRING, Datas.INT, Datas.DOUBLE}))
                    .exec(new Object[]{id,
                            item.reference != null ? item.reference : item.externalId,
                            item.code != null ? item.code : item.externalId,
                            item.name,
                            item.priceBuy != null ? item.priceBuy : 0.0,
                            item.priceSell != null ? item.priceSell : 0.0,
                            categoryId, taxCatId,
                            0, 0, 0, 0,
                            "", 0, 0.0});
            insertExternalEntityMap(session, "PRODUCT", item.externalId, id);
        }
    }

    private static void applyTax(Session session, CatalogItem item) throws BasicException {
        String localId = findLocalId(session, "TAX", item.externalId);
        boolean exists = localId != null;
        String id = exists ? localId : UUID.randomUUID().toString();

        String taxCategoryId = resolveTaxCategoryId(session, item.parentId);

        if (exists) {
            new PreparedSentence(session
                    , "UPDATE TAXES SET NAME = ?, CATEGORY = ?, RATE = ? WHERE ID = ?"
                    , new SerializerWriteBasic(new Datas[]{
                            Datas.STRING, Datas.STRING, Datas.DOUBLE, Datas.STRING}))
                    .exec(new Object[]{item.name,
                            taxCategoryId,
                            item.rate != null ? item.rate : 0.0, id});
        } else {
            new PreparedSentence(session
                    , "INSERT INTO TAXES (ID, NAME, CATEGORY, CUSTCATEGORY, PARENTID, RATE, "
                    + "RATECASCADE, RATEORDER) VALUES (?, ?, ?, NULL, NULL, ?, 0, NULL)"
                    , new SerializerWriteBasic(new Datas[]{
                            Datas.STRING, Datas.STRING, Datas.STRING, Datas.DOUBLE}))
                    .exec(new Object[]{id, item.name, taxCategoryId,
                            item.rate != null ? item.rate : 0.0});
            insertExternalEntityMap(session, "TAX", item.externalId, id);
        }
    }

    private static String findLocalId(Session session, String entityType, String externalId)
            throws BasicException {
        Object[] row = (Object[]) new StaticSentence(session
                , "SELECT LOCAL_ID FROM EXTERNAL_ENTITY_MAP WHERE ENTITY_TYPE = ? AND EXTERNAL_ID = ?"
                , new SerializerWriteBasic(new Datas[]{Datas.STRING, Datas.STRING})
                , new SerializerReadBasic(new Datas[]{Datas.STRING}))
                .find(new Object[]{entityType, externalId});
        return row == null ? null : (String) row[0];
    }

    private static void insertExternalEntityMap(Session session, String entityType,
            String externalId, String localId) throws BasicException {
        String id = UUID.randomUUID().toString();
        new PreparedSentence(session
                , "INSERT INTO EXTERNAL_ENTITY_MAP (ID, ENTITY_TYPE, EXTERNAL_ID, LOCAL_ID, "
                + "SYNC_STATUS, UPDATED_AT) VALUES (?, ?, ?, ?, ?, ?)"
                , new SerializerWriteBasic(new Datas[]{
                        Datas.STRING, Datas.STRING, Datas.STRING, Datas.STRING,
                        Datas.STRING, Datas.STRING}))
                .exec(new Object[]{id, entityType, externalId, localId,
                        "SYNCED", new Timestamp(System.currentTimeMillis()).toString()});
    }

    private static String resolveParentCategoryId(Session session, String parentExternalId)
            throws BasicException {
        if (parentExternalId == null) {
            return "000"; // Category Standard por defecto
        }
        String localId = findLocalId(session, "CATEGORY", parentExternalId);
        return localId != null ? localId : "000";
    }

    private static String resolveTaxCategoryId(Session session, String taxCategoryExternalId)
            throws BasicException {
        if (taxCategoryExternalId == null) {
            return "000"; // Tax Exempt por defecto
        }
        String localId = findLocalId(session, "CATEGORY", taxCategoryExternalId);
        return localId != null ? localId : "000";
    }
}
