//    uniCenta oPOS  - Touch Friendly Point Of Sale
//    Copyright (c) 2009-2027 @vendese
//    http://
//
//    This file is part of uniCenta oPOS.
//
//    uniCenta oPOS is free software: you can redistribute it and/or modify
//    it under the terms of the GNU General Public License as published by
//    the Free Software Foundation, either version 3 of the License, or
//    (at your option) any later version.
//
//    uniCenta oPOS is distributed in the hope that it will be useful,
//    but WITHOUT ANY WARRANTY; without even the implied warranty of
//    MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
//    GNU General Public License for more details.
//
//    You should have received a copy of the GNU General Public License
//    along with uniCenta oPOS.  If not, see <http://www.gnu.org/licenses/>.
package com.openbravo.data.loader;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
/**
 * Migrador idempotente de esquemas SQLite legacy (hasta 3.86.4) hacia la
 * paridad completa con SQLite. Se apoya en PRAGMA table_info/sqlite_master y
 * reconstruye solo las tablas divergentes, preservando los datos.
 * Las tablas se reconstruyen dentro de una transaccion con las FK desactivadas
 * y se valida la integridad con PRAGMA foreign_key_check antes de terminar.
 */
public final class SQLiteSchemaMigrator {
    private static final Map<String, String[]> EXPECTED = new LinkedHashMap<String, String[]>();
    private static final Map<String, String> EXPECTED_INDEXES = new LinkedHashMap<String, String>();
    private static final Set<String> LEGACY_INDEXES = new HashSet<String>();
    static {
        put(EXPECTED, "CUSTOMERS", new String[] {
            "ID|TEXT|1||1",
            "SEARCHKEY|TEXT|1||0",
            "TAXID|TEXT|0||0",
            "NAME|TEXT|1||0",
            "TAXCATEGORY|TEXT|0||0",
            "CARD|TEXT|0||0",
            "MAXDEBT|REAL|1|0|0",
            "ADDRESS|TEXT|0||0",
            "ADDRESS2|TEXT|0||0",
            "POSTAL|TEXT|0||0",
            "CITY|TEXT|0||0",
            "REGION|TEXT|0||0",
            "COUNTRY|TEXT|0||0",
            "FIRSTNAME|TEXT|0||0",
            "LASTNAME|TEXT|0||0",
            "EMAIL|TEXT|0||0",
            "PHONE|TEXT|0||0",
            "PHONE2|TEXT|0||0",
            "FAX|TEXT|0||0",
            "NOTES|TEXT|0||0",
            "SIFEN_DEPT_CODE|INTEGER|0||0",
            "SIFEN_DIST_CODE|INTEGER|0||0",
            "SIFEN_CITY_CODE|INTEGER|0||0",
            "SIFEN_COUNTRY_CODE|TEXT|0||0",
            "SIFEN_FANTASY_NAME|TEXT|0||0",
            "SIFEN_TAXPAYER_TYPE|INTEGER|0||0",
            "SIFEN_DOC_TYPE|INTEGER|0||0",
            "SIFEN_DOC_NUMBER|TEXT|0||0",
            "SIFEN_ADDRESS_NUMBER|TEXT|0||0",
            "VISIBLE|INTEGER|1|1|0",
            "CURDATE|TEXT|0||0",
            "CURDEBT|REAL|0|0|0",
            "IMAGE|BLOB|0||0"
        });
        put(EXPECTED, "CLOSEDCASH", new String[] {
            "MONEY|TEXT|1||1",
            "HOST|TEXT|1||0",
            "HOSTSEQUENCE|INTEGER|1||0",
            "DATESTART|TEXT|1||0",
            "DATEEND|TEXT|0||0",
            "NOSALES|INTEGER|1|0|0",
            "OPENINGBALANCE|REAL|1|0|0",
            "OPENINGDATE|TEXT|0||0",
            "OPENINGUSER|TEXT|0||0",
            "OPENINGNOTES|TEXT|0||0",
            "COUNTEDBALANCE|REAL|0||0",
            "DIFFERENCE|REAL|0||0",
            "CLOSINGUSER|TEXT|0||0",
            "CLOSINGNOTES|TEXT|0||0",
            "APPROVEDBY|TEXT|0||0",
            "APPROVALDATE|TEXT|0||0"
        });
        put(EXPECTED, "STOCKCURRENT", new String[] {
            "LOCATION|TEXT|1||0",
            "PRODUCT|TEXT|1||0",
            "ATTRIBUTESETINSTANCE_ID|TEXT|0||0",
            "UNITS|REAL|1||0"
        });
        put(EXPECTED, "STOCKLEVEL", new String[] {
            "ID|TEXT|1||1",
            "LOCATION|TEXT|1||0",
            "PRODUCT|TEXT|1||0",
            "STOCKSECURITY|REAL|0||0",
            "STOCKMAXIMUM|REAL|0||0"
        });
        put(EXPECTED, "STOCKDIARY", new String[] {
            "ID|TEXT|1||1",
            "DATENEW|TEXT|1||0",
            "REASON|INTEGER|1||0",
            "LOCATION|TEXT|1||0",
            "PRODUCT|TEXT|1||0",
            "ATTRIBUTESETINSTANCE_ID|TEXT|0||0",
            "UNITS|REAL|1||0",
            "PRICE|REAL|1||0",
            "APPUSER|TEXT|0||0"
        });
        put(EXPECTED, "ATTRIBUTEUSE", new String[] {
            "ID|TEXT|1||1",
            "ATTRIBUTESET_ID|TEXT|1||0",
            "ATTRIBUTE_ID|TEXT|1||0",
            "LINENO|INTEGER|0||0"
        });
        put(EXPECTED, "ATTRIBUTEVALUE", new String[] {
            "ID|TEXT|1||1",
            "ATTRIBUTE_ID|TEXT|1||0",
            "VALUE|TEXT|0||0"
        });
        put(EXPECTED, "PRODUCTS", new String[] {
            "ID|TEXT|1||1",
            "REFERENCE|TEXT|1||0",
            "CODE|TEXT|1||0",
            "CODETYPE|TEXT|0||0",
            "NAME|TEXT|1||0",
            "PRICEBUY|REAL|1|0|0",
            "PRICESELL|REAL|1|0|0",
            "CATEGORY|TEXT|1||0",
            "TAXCAT|TEXT|1||0",
            "ATTRIBUTESET_ID|TEXT|0||0",
            "STOCKCOST|REAL|0||0",
            "STOCKVOLUME|REAL|0||0",
            "IMAGE|BLOB|0||0",
            "ISCOM|INTEGER|1|0|0",
            "ISSCALE|INTEGER|1|0|0",
            "ISKITCHEN|INTEGER|1|0|0",
            "PRINTKB|INTEGER|1|0|0",
            "SENDSTATUS|INTEGER|1|0|0",
            "ISSERVICE|INTEGER|1|0|0",
            "ATTRIBUTES|BLOB|0||0",
            "DISPLAY|TEXT|0||0",
            "ISVPRICE|INTEGER|1|0|0",
            "ISVERPATRIB|INTEGER|1|0|0",
            "TEXTTIP|TEXT|0|''|0",
            "SIFEN_NCM|TEXT|0||0",
            "SIFEN_UNIT_CODE|INTEGER|0||0",
            "SIFEN_IVA_TIPO|INTEGER|0||0",
            "SIFEN_IVA_PROPORTION|REAL|0||0",
            "WARRANTY|INTEGER|1|0|0",
            "STOCKUNITS|REAL|1|0|0"
        });
        put(EXPECTED, "PRODUCTS_CAT", new String[] {
            "PRODUCT|TEXT|1||1",
            "CATORDER|INTEGER|0||0"
        });
        put(EXPECTED, "CATEGORIES", new String[] {
            "ID|TEXT|1||1",
            "NAME|TEXT|1||0",
            "PARENTID|TEXT|0||0",
            "IMAGE|BLOB|0||0",
            "TEXTTIP|TEXT|0|NULL|0",
            "CATSHOWNAME|INTEGER|1|1|0"
        });
        put(EXPECTED, "TAXES", new String[] {
            "ID|TEXT|1||1",
            "NAME|TEXT|1||0",
            "CATEGORY|TEXT|1||0",
            "CUSTCATEGORY|TEXT|0||0",
            "PARENTID|TEXT|0||0",
            "RATE|REAL|1||0",
            "RATECASCADE|INTEGER|1|0|0",
            "RATEORDER|INTEGER|0||0"
        });
        String[] sequence = new String[] { "ID|INTEGER|1||1" };
        put(EXPECTED, "TICKETSNUM", sequence);
        put(EXPECTED, "TICKETSNUM_REFUND", sequence);
        put(EXPECTED, "TICKETSNUM_PAYMENT", sequence);
        put(EXPECTED, "PICKUP_NUMBER", sequence);
        // FE_* (FacturaSend / Fase 3): fiscal outbox, numbering and documents.
        put(EXPECTED, "FE_NUMBERING", new String[] {
            "TENANT_ID|TEXT|1||1",
            "ESTABLECIMIENTO|INTEGER|1||2",
            "PUNTO|TEXT|1||3",
            "DOC_TYPE|INTEGER|1||4",
            "SERIE|TEXT|0||0",
            "NEXT_NUMBER|INTEGER|1||0",
            "UPDATED_AT|TEXT|1||0"
        });
        put(EXPECTED, "FE_DOCUMENT", new String[] {
            "ID|TEXT|1||1",
            "TENANT_ID|TEXT|1||0",
            "ENVIRONMENT|TEXT|1||0",
            "DRAFT|INTEGER|1|1|0",
            "TICKET_ID|TEXT|0||0",
            "TICKET_TYPE|INTEGER|0||0",
            "DOC_TYPE|INTEGER|1||0",
            "ESTABLECIMIENTO|INTEGER|1||0",
            "PUNTO|TEXT|1||0",
            "SERIE|TEXT|0||0",
            "DOC_NUMBER|INTEGER|1||0",
            "NUMBER_TEXT|TEXT|0||0",
            "CDC|TEXT|0||0",
            "STATUS|TEXT|1||0",
            "SIFEN_ESTADO|TEXT|0||0",
            "RELATED_DOCUMENT_ID|TEXT|0||0",
            "RELATED_CDC|TEXT|0||0",
            "TOTAL|REAL|0||0",
            "CURRENCY|TEXT|1|'PYG'|0",
            "CUSTOMER_ID|TEXT|0||0",
            "CUSTOMER_RUC|TEXT|0||0",
            "CUSTOMER_NAME|TEXT|0||0",
            "REQUEST_PAYLOAD|TEXT|0||0",
            "RESPONSE_PAYLOAD|TEXT|0||0",
            "XML_CONTENT|TEXT|0||0",
            "QR|TEXT|0||0",
            "KUDE|TEXT|0||0",
            "ERROR|TEXT|0||0",
            "CANCEL_REASON|TEXT|0||0",
            "CANCEL_RESPONSE|TEXT|0||0",
            "POLL_ATTEMPTS|INTEGER|1|0|0",
            "CREATED_AT|TEXT|1||0",
            "UPDATED_AT|TEXT|1||0",
            "SENT_AT|TEXT|0||0",
            "APPROVED_AT|TEXT|0||0",
            "CANCELED_AT|TEXT|0||0",
            "NEXT_POLL_AT|TEXT|0||0"
        });
        put(EXPECTED, "FE_OUTBOX", new String[] {
            "ID|TEXT|1||1",
            "DOCUMENT_ID|TEXT|1||0",
            "OPERATION|TEXT|1||0",
            "IDEMPOTENCY_KEY|TEXT|1||0",
            "PAYLOAD|TEXT|0||0",
            "STATUS|TEXT|1||0",
            "ATTEMPTS|INTEGER|1|0|0",
            "LAST_ERROR|TEXT|0||0",
            "NEXT_ATTEMPT_AT|TEXT|0||0",
            "LOCKED_BY|TEXT|0||0",
            "LOCKED_UNTIL|TEXT|0||0",
            "CREATED_AT|TEXT|1||0",
            "UPDATED_AT|TEXT|1||0"
        });
        addIndex("CREATE UNIQUE INDEX ROLES_NAME_INX ON ROLES(NAME);");
        addIndex("CREATE UNIQUE INDEX PEOPLE_NAME_INX ON PEOPLE(NAME);");
        addIndex("CREATE INDEX PEOPLE_CARD_INX ON PEOPLE(CARD);");
        addIndex("CREATE UNIQUE INDEX RESOURCES_NAME_INX ON RESOURCES(NAME);");
        addIndex("CREATE UNIQUE INDEX TAXCUSTCAT_NAME_INX ON TAXCUSTCATEGORIES(NAME);");
        addIndex("CREATE UNIQUE INDEX CUSTOMERS_SKEY_INX ON CUSTOMERS(SEARCHKEY);");
        addIndex("CREATE INDEX CUSTOMERS_TAXID_INX ON CUSTOMERS(TAXID);");
        addIndex("CREATE INDEX CUSTOMERS_NAME_INX ON CUSTOMERS(NAME);");
        addIndex("CREATE INDEX CUSTOMERS_CARD_INX ON CUSTOMERS(CARD);");
        addIndex("CREATE UNIQUE INDEX CATEGORIES_NAME_INX ON CATEGORIES(NAME);");
        addIndex("CREATE UNIQUE INDEX TAXCAT_NAME_INX ON TAXCATEGORIES(NAME);");
        addIndex("CREATE UNIQUE INDEX TAXES_NAME_INX ON TAXES(NAME);");
        addIndex("CREATE UNIQUE INDEX ATTUSE_LINE ON ATTRIBUTEUSE(ATTRIBUTESET_ID, LINENO);");
        addIndex("CREATE UNIQUE INDEX PRODUCTS_INX_0 ON PRODUCTS(REFERENCE);");
        addIndex("CREATE UNIQUE INDEX PRODUCTS_INX_1 ON PRODUCTS(CODE);");
        addIndex("CREATE UNIQUE INDEX PRODUCTS_NAME_INX ON PRODUCTS(NAME);");
        addIndex("CREATE INDEX PRODUCTS_CAT_INX_1 ON PRODUCTS_CAT(CATORDER);");
        addIndex("CREATE UNIQUE INDEX PCOM_INX_PROD ON PRODUCTS_COM(PRODUCT, PRODUCT2);");
        addIndex("CREATE UNIQUE INDEX LOCATIONS_NAME_INX ON LOCATIONS(NAME);");
        addIndex("CREATE INDEX STOCKDIARY_INX_1 ON STOCKDIARY(DATENEW);");
        addIndex("CREATE UNIQUE INDEX STOCKCURRENT_INX ON STOCKCURRENT(LOCATION, PRODUCT, ATTRIBUTESETINSTANCE_ID);");
        addIndex("CREATE INDEX CLOSEDCASH_INX_1 ON CLOSEDCASH(DATESTART);");
        addIndex("CREATE UNIQUE INDEX CLOSEDCASH_INX_SEQ ON CLOSEDCASH(HOST, HOSTSEQUENCE);");
        addIndex("CREATE INDEX RECEIPTS_INX_1 ON RECEIPTS(DATENEW);");
        addIndex("CREATE INDEX TICKETS_TICKETID ON TICKETS(TICKETTYPE, TICKETID);");
        addIndex("CREATE INDEX PAYMENTS_INX_1 ON PAYMENTS(PAYMENT);");
        addIndex("CREATE UNIQUE INDEX FLOORS_NAME_INX ON FLOORS(NAME);");
        addIndex("CREATE UNIQUE INDEX PLACES_NAME_INX ON PLACES(NAME);");
        addIndex("CREATE INDEX RESERVATIONS_INX_1 ON RESERVATIONS(DATENEW);");
        addIndex("CREATE UNIQUE INDEX THIRDPARTIES_CIF_INX ON THIRDPARTIES(CIF);");
        addIndex("CREATE UNIQUE INDEX THIRDPARTIES_NAME_INX ON THIRDPARTIES(NAME);");
        addIndex("CREATE INDEX PRODPB_PRODUCT_INX ON PRODUCTS_PRICEBREAKS(PRODUCT);");
        addIndex("CREATE INDEX INTEGRATION_OUTBOX_STATUS_IDX ON INTEGRATION_OUTBOX (STATUS, NEXT_ATTEMPT_AT);");
        addIndex("CREATE INDEX FE_DOC_CDC_IDX ON FE_DOCUMENT(CDC);");
        addIndex("CREATE INDEX FE_DOC_STATUS_IDX ON FE_DOCUMENT(STATUS, NEXT_POLL_AT);");
        addIndex("CREATE INDEX FE_DOC_TICKET_IDX ON FE_DOCUMENT(TICKET_ID);");
        addIndex("CREATE INDEX FE_OUTBOX_DUE_IDX ON FE_OUTBOX (STATUS, NEXT_ATTEMPT_AT);");
        addIndex("CREATE INDEX FE_OUTBOX_DOC_IDX ON FE_OUTBOX (DOCUMENT_ID);");


        addIndex("CREATE INDEX SUPPLIERS_TAXID_IDX ON SUPPLIERS(TAXID);");
        addIndex("CREATE INDEX SUPPLIERS_NAME_IDX ON SUPPLIERS(NAME);");
        addIndex("CREATE INDEX PURCHASE_ORDERS_STATUS_IDX ON PURCHASE_ORDERS(STATUS);");
        addIndex("CREATE INDEX PURCHASE_ORDERS_DATE_IDX ON PURCHASE_ORDERS(DATE);");
        addIndex("CREATE INDEX PRODUCT_SUPPLIER_PRODUCT_IDX ON PRODUCT_SUPPLIER(PRODUCT);");
        addIndex("CREATE INDEX PRODUCT_SUPPLIER_SUPPLIER_IDX ON PRODUCT_SUPPLIER(SUPPLIER);");
        addIndex("CREATE INDEX PURCHASE_ORDERS_SUPPLIER_IDX ON PURCHASE_ORDERS(SUPPLIER);");
        addIndex("CREATE INDEX PURCHASE_ORDERLINES_ORDER_IDX ON PURCHASE_ORDERLINES(ORDER_ID);");
        addIndex("CREATE INDEX PURCHASE_ORDERLINES_PRODUCT_IDX ON PURCHASE_ORDERLINES(PRODUCT);");

        addLegacyIndex("ATTRIBUTESET_NAME_INX");
        addLegacyIndex("ATTRIBUTE_NAME_INX");
        addLegacyIndex("ATTUSE_NAME_INX");
        addLegacyIndex("ATTVAL_NAME_INX");
        addLegacyIndex("CUSTOMERS_TAXCAT_INX");
        addLegacyIndex("PRODUCTS_CAT_NAME_INX");
        addLegacyIndex("PRODUCTS_INX");
        addLegacyIndex("STOCKLEVEL_INX");
        addLegacyIndex("TAXCATEGORIES_NAME_INX");
        addLegacyIndex("TAXCUSTCATEGORIES_NAME_INX");
    }
    private SQLiteSchemaMigrator() {
    }
    /**
     * Migra el esquema SQLite si difiere del esquema objetivo.
     *
     * @param connection conexion SQLite (normalmente en autocommit)
     * @return true si se aplico algun cambio de esquema/datos
     * @throws SQLException si falla la migracion o la comprobacion de FK
     */
    public static boolean migrate(Connection connection) throws SQLException {
        if (isCurrent(connection)) {
            // Garantizar columnas SIFEN y tablas FE incluso si la versi\u00f3n ya coincide
            // (migraciones previas pudieron haber omitido algunas columnas)
            ensureSifenColumns(connection);
            if (tableExists(connection, "CUSTOMERS")) {
                ensureFeTables(connection);
                ensurePurchaseTables(connection);
                ensureExternalEntityMapTable(connection);
            }
            return false;
        }
        boolean autoCommit = connection.getAutoCommit();
        if (!autoCommit) {
            connection.setAutoCommit(true);
        }
        try (Statement pragma = connection.createStatement()) {
            pragma.execute("PRAGMA foreign_keys=OFF");
        }
        connection.setAutoCommit(false);
        try {
            rebuildTables(connection);
            syncIndexes(connection);
            connection.commit();
            ensureSifenColumns(connection);
        } catch (SQLException e) {
            try {
                connection.rollback();
            } catch (SQLException ignore) {
                // se conserva el error original
            }
            throw e;
        } finally {
            connection.setAutoCommit(true);
            try (Statement pragma = connection.createStatement()) {
                pragma.execute("PRAGMA foreign_keys=ON");
            }
        }
        checkForeignKeys(connection);
        return true;
    }
    private static void rebuildTables(Connection c) throws SQLException {
        if (!columnsMatch(c, "CUSTOMERS")) {
            rebuildCustomers(c);
        }
        if (!columnsMatch(c, "STOCKCURRENT")) {
            rebuildStockCurrent(c);
        }
        if (!columnsMatch(c, "STOCKLEVEL")) {
            rebuildStockLevel(c);
        }
        if (!columnsMatch(c, "STOCKDIARY")) {
            rebuildStockDiary(c);
        }
        if (!columnsMatch(c, "ATTRIBUTEUSE")) {
            rebuildAttributeUse(c);
        }
        if (!columnsMatch(c, "ATTRIBUTEVALUE")) {
            rebuildAttributeValue(c);
        }
        if (!columnsMatch(c, "PRODUCTS")) {
            rebuildProducts(c);
        }
        if (!columnsMatch(c, "PRODUCTS_CAT")) {
            rebuildProductsCat(c);
        }
        if (!columnsMatch(c, "CATEGORIES")) {
            rebuildCategories(c);
        }
        if (!columnsMatch(c, "CLOSEDCASH")) {
            rebuildClosedCash(c);
        }
        if (!columnsMatch(c, "TAXES")) {
            rebuildTaxes(c);
        }
        for (String sequence : new String[] {
            "TICKETSNUM", "TICKETSNUM_REFUND", "TICKETSNUM_PAYMENT", "PICKUP_NUMBER" }) {
            if (!columnsMatch(c, sequence)) {
                rebuildSequence(c, sequence);
            }
        }
        ensureFeTables(c);
        ensurePurchaseTables(c);
        ensureExternalEntityMapTable(c);
    }
    private static void ensureFeTables(Connection c) throws SQLException {
        createIfMissing(c, "FE_NUMBERING",
                "CREATE TABLE IF NOT EXISTS FE_NUMBERING (TENANT_ID TEXT NOT NULL, ESTABLECIMIENTO INTEGER NOT NULL, "
                        + "PUNTO TEXT NOT NULL, DOC_TYPE INTEGER NOT NULL, SERIE TEXT, "
                        + "NEXT_NUMBER INTEGER NOT NULL, UPDATED_AT TEXT NOT NULL, "
                        + "PRIMARY KEY (TENANT_ID, ESTABLECIMIENTO, PUNTO, DOC_TYPE))");
        createIfMissing(c, "FE_DOCUMENT",
                "CREATE TABLE IF NOT EXISTS FE_DOCUMENT (ID TEXT NOT NULL, TENANT_ID TEXT NOT NULL, "
                        + "ENVIRONMENT TEXT NOT NULL, DRAFT INTEGER NOT NULL DEFAULT 1, "
                        + "TICKET_ID TEXT, TICKET_TYPE INTEGER, DOC_TYPE INTEGER NOT NULL, "
                        + "ESTABLECIMIENTO INTEGER NOT NULL, PUNTO TEXT NOT NULL, SERIE TEXT, "
                        + "DOC_NUMBER INTEGER NOT NULL, NUMBER_TEXT TEXT, CDC TEXT, "
                        + "STATUS TEXT NOT NULL, SIFEN_ESTADO TEXT, RELATED_DOCUMENT_ID TEXT, "
                        + "RELATED_CDC TEXT, TOTAL REAL, CURRENCY TEXT NOT NULL DEFAULT 'PYG', "
                        + "CUSTOMER_ID TEXT, CUSTOMER_RUC TEXT, CUSTOMER_NAME TEXT, "
                        + "REQUEST_PAYLOAD TEXT, RESPONSE_PAYLOAD TEXT, XML_CONTENT TEXT, QR TEXT, "
                        + "KUDE TEXT, ERROR TEXT, CANCEL_REASON TEXT, CANCEL_RESPONSE TEXT, "
                        + "POLL_ATTEMPTS INTEGER NOT NULL DEFAULT 0, CREATED_AT TEXT NOT NULL, "
                        + "UPDATED_AT TEXT NOT NULL, SENT_AT TEXT, APPROVED_AT TEXT, "
                        + "CANCELED_AT TEXT, NEXT_POLL_AT TEXT, PRIMARY KEY (ID), "
                        + "CONSTRAINT FE_DOC_NUM_UQ UNIQUE (TENANT_ID, ENVIRONMENT, ESTABLECIMIENTO, "
                        + "PUNTO, DOC_TYPE, DOC_NUMBER))");
        createIfMissing(c, "FE_OUTBOX",
                "CREATE TABLE IF NOT EXISTS FE_OUTBOX (ID TEXT NOT NULL, DOCUMENT_ID TEXT NOT NULL, "
                        + "OPERATION TEXT NOT NULL, IDEMPOTENCY_KEY TEXT NOT NULL, PAYLOAD TEXT, "
                        + "STATUS TEXT NOT NULL, ATTEMPTS INTEGER NOT NULL DEFAULT 0, "
                        + "LAST_ERROR TEXT, NEXT_ATTEMPT_AT TEXT, LOCKED_BY TEXT, "
                        + "LOCKED_UNTIL TEXT, CREATED_AT TEXT NOT NULL, UPDATED_AT TEXT NOT NULL, "
                        + "PRIMARY KEY (ID), CONSTRAINT FE_OUTBOX_IDEM_UQ UNIQUE (IDEMPOTENCY_KEY))");
        createIndexIfMissing(c, "FE_DOC_CDC_IDX",
                "CREATE INDEX IF NOT EXISTS FE_DOC_CDC_IDX ON FE_DOCUMENT(CDC)");
        createIndexIfMissing(c, "FE_DOC_STATUS_IDX",
                "CREATE INDEX IF NOT EXISTS FE_DOC_STATUS_IDX ON FE_DOCUMENT(STATUS, NEXT_POLL_AT)");
        createIndexIfMissing(c, "FE_DOC_TICKET_IDX",
                "CREATE INDEX IF NOT EXISTS FE_DOC_TICKET_IDX ON FE_DOCUMENT(TICKET_ID)");
        createIndexIfMissing(c, "FE_OUTBOX_DUE_IDX",
                "CREATE INDEX IF NOT EXISTS FE_OUTBOX_DUE_IDX ON FE_OUTBOX (STATUS, NEXT_ATTEMPT_AT)");
        createIndexIfMissing(c, "FE_OUTBOX_DOC_IDX",
                "CREATE INDEX IF NOT EXISTS FE_OUTBOX_DOC_IDX ON FE_OUTBOX (DOCUMENT_ID)");
    }
    private static void ensureSifenColumns(Connection c) throws SQLException {
        if (!tableExists(c, "CUSTOMERS")) {
            return;
        }
        ensureColumns(c, "CUSTOMERS", new String[][] {
            {"SIFEN_DEPT_CODE", "INTEGER"},
            {"SIFEN_DIST_CODE", "INTEGER"},
            {"SIFEN_CITY_CODE", "INTEGER"},
            {"SIFEN_COUNTRY_CODE", "TEXT"},
            {"SIFEN_FANTASY_NAME", "TEXT"},
            {"SIFEN_TAXPAYER_TYPE", "INTEGER"},
            {"SIFEN_DOC_TYPE", "INTEGER"},
            {"SIFEN_DOC_NUMBER", "TEXT"},
            {"SIFEN_ADDRESS_NUMBER", "TEXT"}
        });
        if (tableExists(c, "PRODUCTS")) {
            ensureColumns(c, "PRODUCTS", new String[][] {
                {"SIFEN_NCM", "TEXT"},
                {"SIFEN_UNIT_CODE", "INTEGER"},
                {"SIFEN_IVA_TIPO", "INTEGER"},
                {"SIFEN_IVA_PROPORTION", "REAL"}
            });
        }
        if (tableExists(c, "PAYMENTS")) {
            ensureColumns(c, "PAYMENTS", new String[][] {
                {"PERSON", "TEXT"}
            });
        }
    }
    private static boolean tableExists(Connection c, String table) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(
                "SELECT COUNT(*) FROM sqlite_master WHERE type='table' AND name=?")) {
            ps.setString(1, table);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() && rs.getInt(1) > 0;
            }
        }
    }
    private static void ensureColumns(Connection c, String table, String[][] columns) throws SQLException {
        Set<String> existing = columns(c, table);
        for (String[] col : columns) {
            if (!existing.contains(col[0])) {
                try (Statement st = c.createStatement()) {
                    st.executeUpdate("ALTER TABLE " + table + " ADD COLUMN " + col[0] + " " + col[1]);
                }
            }
        }
    }
    private static void createIfMissing(Connection c, String table, String ddl) throws SQLException {
        try (Statement st = c.createStatement()) {
            st.executeUpdate(ddl);
        }
    }
    private static void createIndexIfMissing(Connection c, String name, String ddl) throws SQLException {
        try (Statement st = c.createStatement()) {
            st.executeUpdate(ddl);
        }
    }
    private static void ensurePurchaseTables(Connection c) throws SQLException { SQLitePurchaseSchema.ensure(c); }
    private static void ensureExternalEntityMapTable(Connection c) throws SQLException {
        createIfMissing(c, "EXTERNAL_ENTITY_MAP",
                "CREATE TABLE IF NOT EXISTS EXTERNAL_ENTITY_MAP (ID TEXT NOT NULL, "
                        + "ENTITY_TYPE TEXT NOT NULL, EXTERNAL_ID TEXT NOT NULL, "
                        + "LOCAL_ID TEXT NOT NULL, SYNC_STATUS TEXT DEFAULT 'SYNCED', "
                        + "UPDATED_AT TEXT, PRIMARY KEY (ID), "
                        + "CONSTRAINT EXTERNAL_ENTITY_MAP_UQ UNIQUE (ENTITY_TYPE, EXTERNAL_ID))");
        try (Statement st = c.createStatement()) {
            st.execute("CREATE INDEX IF NOT EXISTS EXTERNAL_ENTITY_MAP_LOCAL_IDX ON EXTERNAL_ENTITY_MAP (LOCAL_ID)");
            st.execute("CREATE INDEX IF NOT EXISTS EXTERNAL_ENTITY_MAP_EXTERNAL_IDX ON EXTERNAL_ENTITY_MAP (ENTITY_TYPE, EXTERNAL_ID)");
        }
    }
    private static void rebuildSequence(Connection c, String table) throws SQLException {
        rebuild(c, table,
                "CREATE TABLE %s (ID INTEGER NOT NULL PRIMARY KEY AUTOINCREMENT)",
                "INSERT INTO " + table + "__new(ID) SELECT ID FROM " + table);
    }
    private static void rebuildCustomers(Connection c) throws SQLException {
        Set<String> cols = columns(c, "CUSTOMERS");
        String searchKey = cols.contains("SEARCHKEY")
                ? "COALESCE(NULLIF(TRIM(COALESCE(SEARCHKEY, '')), ''), NULLIF(TRIM(COALESCE(NAME, '')), ''), NULLIF(TRIM(COALESCE(TAXID, '')), ''), ID)"
                : "COALESCE(NULLIF(TRIM(COALESCE(NAME, '')), ''), NULLIF(TRIM(COALESCE(TAXID, '')), ''), ID)";
        String visible = cols.contains("VISIBLE") ? "COALESCE(VISIBLE, 1)"
                : (cols.contains("ISVISIBLE") ? "COALESCE(ISVISIBLE, 1)" : "1");
        String sql = "SELECT ID, __base AS SEARCHKEY, TAXID, NAME, TAXCATEGORY, CARD, "
                + opt(cols, "MAXDEBT", "0") + " AS MAXDEBT, ADDRESS, ADDRESS2, POSTAL, CITY, "
                + opt(cols, "REGION", "NULL") + " AS REGION, "
                + opt(cols, "COUNTRY", "NULL") + " AS COUNTRY, "
                + "FIRSTNAME, LASTNAME, EMAIL, PHONE, PHONE2, FAX, NOTES, "
                + "CASE WHEN COUNT(*) OVER (PARTITION BY __base) > 1 "
                + "THEN __base || ' [' || ID || ']' ELSE __base END AS SEARCHKEY2, "
                + visible + " AS VISIBLE, "
                + opt(cols, "CURDATE", "NULL") + " AS CURDATE, "
                + opt(cols, "CURDEBT", "0") + " AS CURDEBT, IMAGE, "
                + opt(cols, "SIFEN_DEPT_CODE", "NULL") + " AS SIFEN_DEPT_CODE, "
                + opt(cols, "SIFEN_DIST_CODE", "NULL") + " AS SIFEN_DIST_CODE, "
                + opt(cols, "SIFEN_CITY_CODE", "NULL") + " AS SIFEN_CITY_CODE, "
                + opt(cols, "SIFEN_COUNTRY_CODE", "NULL") + " AS SIFEN_COUNTRY_CODE, "
                + opt(cols, "SIFEN_FANTASY_NAME", "NULL") + " AS SIFEN_FANTASY_NAME, "
                + opt(cols, "SIFEN_TAXPAYER_TYPE", "NULL") + " AS SIFEN_TAXPAYER_TYPE, "
                + opt(cols, "SIFEN_DOC_TYPE", "NULL") + " AS SIFEN_DOC_TYPE, "
                + opt(cols, "SIFEN_DOC_NUMBER", "NULL") + " AS SIFEN_DOC_NUMBER, "
                + opt(cols, "SIFEN_ADDRESS_NUMBER", "NULL") + " AS SIFEN_ADDRESS_NUMBER "
                + "FROM (SELECT *, " + searchKey + " AS __base FROM CUSTOMERS)";
        String insert = "INSERT INTO CUSTOMERS__new(ID, SEARCHKEY, TAXID, NAME, TAXCATEGORY, CARD, MAXDEBT, "
                + "ADDRESS, ADDRESS2, POSTAL, CITY, REGION, COUNTRY, FIRSTNAME, LASTNAME, EMAIL, PHONE, "
                + "PHONE2, FAX, NOTES, VISIBLE, CURDATE, CURDEBT, IMAGE, SIFEN_DEPT_CODE, SIFEN_DIST_CODE, SIFEN_CITY_CODE, SIFEN_COUNTRY_CODE, SIFEN_FANTASY_NAME, SIFEN_TAXPAYER_TYPE, SIFEN_DOC_TYPE, SIFEN_DOC_NUMBER, SIFEN_ADDRESS_NUMBER) "
                + "SELECT ID, SEARCHKEY2, TAXID, NAME, TAXCATEGORY, CARD, COALESCE(MAXDEBT, 0), "
                + "ADDRESS, ADDRESS2, POSTAL, CITY, REGION, COUNTRY, FIRSTNAME, LASTNAME, EMAIL, PHONE, "
                + "PHONE2, FAX, NOTES, VISIBLE, CURDATE, COALESCE(CURDEBT, 0), IMAGE, SIFEN_DEPT_CODE, SIFEN_DIST_CODE, SIFEN_CITY_CODE, SIFEN_COUNTRY_CODE, SIFEN_FANTASY_NAME, SIFEN_TAXPAYER_TYPE, SIFEN_DOC_TYPE, SIFEN_DOC_NUMBER, SIFEN_ADDRESS_NUMBER FROM (" + sql + ")";
        rebuild(c, "CUSTOMERS",
                "CREATE TABLE %s (ID TEXT NOT NULL, SEARCHKEY TEXT NOT NULL, TAXID TEXT, NAME TEXT NOT NULL, "
                + "TAXCATEGORY TEXT, CARD TEXT, MAXDEBT REAL DEFAULT 0 NOT NULL, ADDRESS TEXT, ADDRESS2 TEXT, "
                + "POSTAL TEXT, CITY TEXT, REGION TEXT, COUNTRY TEXT, FIRSTNAME TEXT, LASTNAME TEXT, EMAIL TEXT, "
                + "PHONE TEXT, PHONE2 TEXT, FAX TEXT, NOTES TEXT, SIFEN_DEPT_CODE INTEGER, SIFEN_DIST_CODE INTEGER, "
                + "SIFEN_CITY_CODE INTEGER, SIFEN_COUNTRY_CODE TEXT, SIFEN_FANTASY_NAME TEXT, SIFEN_TAXPAYER_TYPE INTEGER, "
                + "SIFEN_DOC_TYPE INTEGER, SIFEN_DOC_NUMBER TEXT, SIFEN_ADDRESS_NUMBER TEXT, VISIBLE INTEGER DEFAULT 1 NOT NULL, CURDATE TEXT, CURDEBT REAL DEFAULT 0, IMAGE BLOB, PRIMARY KEY (ID), "
                + "CONSTRAINT CUSTOMERS_TAXCAT FOREIGN KEY (TAXCATEGORY) REFERENCES TAXCUSTCATEGORIES(ID))",
                insert);
    }
    private static void rebuildStockCurrent(Connection c) throws SQLException {
        Set<String> cols = columns(c, "STOCKCURRENT");
        String units = cols.contains("UNITS") ? "COALESCE(UNITS, 0)" : "COALESCE(STOCK, 0)";
        String insert = "INSERT INTO STOCKCURRENT__new(LOCATION, PRODUCT, ATTRIBUTESETINSTANCE_ID, UNITS) "
                + "SELECT LOCATION, PRODUCT, ATTRIBUTESETINSTANCE_ID, SUM(" + units + ") "
                + "FROM STOCKCURRENT WHERE PRODUCT IN (SELECT ID FROM PRODUCTS) "
                + "AND LOCATION IN (SELECT ID FROM LOCATIONS) "
                + "GROUP BY LOCATION, PRODUCT, ATTRIBUTESETINSTANCE_ID";
        rebuild(c, "STOCKCURRENT",
                "CREATE TABLE %s (LOCATION TEXT NOT NULL, PRODUCT TEXT NOT NULL, ATTRIBUTESETINSTANCE_ID TEXT, "
                + "UNITS REAL NOT NULL, CONSTRAINT STOCKCURRENT_FK_1 FOREIGN KEY (PRODUCT) REFERENCES PRODUCTS(ID), "
                + "CONSTRAINT STOCKCURRENT_ATTSETINST FOREIGN KEY (ATTRIBUTESETINSTANCE_ID) "
                + "REFERENCES ATTRIBUTESETINSTANCE(ID), "
                + "CONSTRAINT STOCKCURRENT_FK_2 FOREIGN KEY (LOCATION) REFERENCES LOCATIONS(ID))",
                insert);
    }
    private static void rebuildStockLevel(Connection c) throws SQLException {
        Set<String> cols = columns(c, "STOCKLEVEL");
        String security = cols.contains("STOCKSECURITY") ? "STOCKSECURITY"
                : (cols.contains("STOCK") ? "STOCK" : "NULL");
        String maximum = cols.contains("STOCKMAXIMUM") ? "STOCKMAXIMUM" : "NULL";
        String insert = "INSERT INTO STOCKLEVEL__new(ID, LOCATION, PRODUCT, STOCKSECURITY, STOCKMAXIMUM) "
                + "SELECT ID, LOCATION, PRODUCT, " + security + ", " + maximum + " FROM STOCKLEVEL";
        rebuild(c, "STOCKLEVEL",
                "CREATE TABLE %s (ID TEXT NOT NULL, LOCATION TEXT NOT NULL, PRODUCT TEXT NOT NULL, "
                + "STOCKSECURITY REAL, STOCKMAXIMUM REAL, PRIMARY KEY (ID), "
                + "CONSTRAINT STOCKLEVEL_PRODUCT FOREIGN KEY (PRODUCT) REFERENCES PRODUCTS(ID), "
                + "CONSTRAINT STOCKLEVEL_LOCATION FOREIGN KEY (LOCATION) REFERENCES LOCATIONS(ID))",
                insert);
    }
    private static void rebuildStockDiary(Connection c) throws SQLException {
        Set<String> cols = columns(c, "STOCKDIARY");
        String appUser = cols.contains("APPUSER") ? "APPUSER" : "NULL";
        String insert = "INSERT INTO STOCKDIARY__new(ID, DATENEW, REASON, LOCATION, PRODUCT, "
                + "ATTRIBUTESETINSTANCE_ID, UNITS, PRICE, APPUSER) "
                + "SELECT ID, DATENEW, REASON, LOCATION, PRODUCT, ATTRIBUTESETINSTANCE_ID, UNITS, PRICE, "
                + appUser + " FROM STOCKDIARY";
        rebuild(c, "STOCKDIARY",
                "CREATE TABLE %s (ID TEXT NOT NULL, DATENEW TEXT NOT NULL, REASON INTEGER NOT NULL, "
                + "LOCATION TEXT NOT NULL, PRODUCT TEXT NOT NULL, ATTRIBUTESETINSTANCE_ID TEXT, "
                + "UNITS REAL NOT NULL, PRICE REAL NOT NULL, APPUSER TEXT, PRIMARY KEY (ID), "
                + "CONSTRAINT STOCKDIARY_FK_1 FOREIGN KEY (PRODUCT) REFERENCES PRODUCTS(ID), "
                + "CONSTRAINT STOCKDIARY_ATTSETINST FOREIGN KEY (ATTRIBUTESETINSTANCE_ID) "
                + "REFERENCES ATTRIBUTESETINSTANCE(ID), "
                + "CONSTRAINT STOCKDIARY_FK_2 FOREIGN KEY (LOCATION) REFERENCES LOCATIONS(ID))",
                insert);
    }
    private static void rebuildAttributeUse(Connection c) throws SQLException {
        Set<String> cols = columns(c, "ATTRIBUTEUSE");
        String lineno = cols.contains("LINENO") ? "LINENO" : "NULL";
        String insert = "INSERT INTO ATTRIBUTEUSE__new(ID, ATTRIBUTESET_ID, ATTRIBUTE_ID, LINENO) "
                + "SELECT ID, ATTRIBUTESET_ID, ATTRIBUTE_ID, " + lineno + " FROM ATTRIBUTEUSE";
        rebuild(c, "ATTRIBUTEUSE",
                "CREATE TABLE %s (ID TEXT NOT NULL, ATTRIBUTESET_ID TEXT NOT NULL, ATTRIBUTE_ID TEXT NOT NULL, "
                + "LINENO INTEGER, PRIMARY KEY (ID), "
                + "CONSTRAINT ATTUSE_SET FOREIGN KEY (ATTRIBUTESET_ID) REFERENCES ATTRIBUTESET(ID) ON DELETE CASCADE, "
                + "CONSTRAINT ATTUSE_ATT FOREIGN KEY (ATTRIBUTE_ID) REFERENCES ATTRIBUTE(ID))",
                insert);
    }
    private static void rebuildAttributeValue(Connection c) throws SQLException {
        Set<String> cols = columns(c, "ATTRIBUTEVALUE");
        String value = cols.contains("VALUE") ? "VALUE" : (cols.contains("NAME") ? "NAME" : "NULL");
        String insert = "INSERT INTO ATTRIBUTEVALUE__new(ID, ATTRIBUTE_ID, VALUE) "
                + "SELECT ID, ATTRIBUTE_ID, " + value + " FROM ATTRIBUTEVALUE";
        rebuild(c, "ATTRIBUTEVALUE",
                "CREATE TABLE %s (ID TEXT NOT NULL, ATTRIBUTE_ID TEXT NOT NULL, VALUE TEXT, PRIMARY KEY (ID), "
                + "CONSTRAINT ATTVAL_ATT FOREIGN KEY (ATTRIBUTE_ID) REFERENCES ATTRIBUTE(ID) ON DELETE CASCADE)",
                insert);
    }
    private static void rebuildProducts(Connection c) throws SQLException {
        Set<String> cols = columns(c, "PRODUCTS");
        String attrSet = cols.contains("ATTRIBUTESET_ID") ? "ATTRIBUTESET_ID"
                : (cols.contains("IDATTRIBUTESET") ? "IDATTRIBUTESET" : "NULL");
        String insert = "INSERT INTO PRODUCTS__new(ID, REFERENCE, CODE, CODETYPE, NAME, PRICEBUY, PRICESELL, "
                + "CATEGORY, TAXCAT, ATTRIBUTESET_ID, STOCKCOST, STOCKVOLUME, IMAGE, ISCOM, ISSCALE, ISKITCHEN, "
                + "PRINTKB, SENDSTATUS, ISSERVICE, ATTRIBUTES, DISPLAY, ISVPRICE, ISVERPATRIB, TEXTTIP, SIFEN_NCM, SIFEN_UNIT_CODE, SIFEN_IVA_TIPO, SIFEN_IVA_PROPORTION, WARRANTY, "
                + "STOCKUNITS) SELECT ID, REFERENCE, CODE, " + opt(cols, "CODETYPE", "NULL") + ", NAME, "
                + "COALESCE(PRICEBUY, 0), COALESCE(PRICESELL, 0), CATEGORY, TAXCAT, " + attrSet + ", "
                + opt(cols, "STOCKCOST", "NULL") + ", " + opt(cols, "STOCKVOLUME", "NULL") + ", IMAGE, "
                + "COALESCE(" + opt(cols, "ISCOM", "0") + ", 0), COALESCE(" + opt(cols, "ISSCALE", "0") + ", 0), "
                + "COALESCE(" + opt(cols, "ISKITCHEN", "0") + ", 0), COALESCE(" + opt(cols, "PRINTKB", "0") + ", 0), "
                + "COALESCE(" + opt(cols, "SENDSTATUS", "0") + ", 0), COALESCE(" + opt(cols, "ISSERVICE", "0") + ", 0), "
                + "ATTRIBUTES, " + opt(cols, "DISPLAY", "NULL") + ", "
                + "COALESCE(" + opt(cols, "ISVPRICE", "0") + ", 0), COALESCE(" + opt(cols, "ISVERPATRIB", "0") + ", 0), "
                + "COALESCE(" + opt(cols, "TEXTTIP", "''") + ", ''), COALESCE(" + opt(cols, "SIFEN_NCM", "NULL") + ", NULL), COALESCE(" + opt(cols, "SIFEN_UNIT_CODE", "NULL") + ", NULL), COALESCE(" + opt(cols, "SIFEN_IVA_TIPO", "NULL") + ", NULL), COALESCE(" + opt(cols, "SIFEN_IVA_PROPORTION", "NULL") + ", NULL), COALESCE(" + opt(cols, "WARRANTY", "0") + ", 0), "
                + "COALESCE(" + opt(cols, "STOCKUNITS", "0") + ", 0) FROM PRODUCTS";
        rebuild(c, "PRODUCTS",
                "CREATE TABLE %s (ID TEXT NOT NULL, REFERENCE TEXT NOT NULL, CODE TEXT NOT NULL, CODETYPE TEXT, "
                + "NAME TEXT NOT NULL, PRICEBUY REAL DEFAULT 0 NOT NULL, PRICESELL REAL DEFAULT 0 NOT NULL, "
                + "CATEGORY TEXT NOT NULL, TAXCAT TEXT NOT NULL, ATTRIBUTESET_ID TEXT, STOCKCOST REAL, "
                + "STOCKVOLUME REAL, IMAGE BLOB, ISCOM INTEGER DEFAULT 0 NOT NULL, ISSCALE INTEGER DEFAULT 0 NOT NULL, "
                + "ISKITCHEN INTEGER DEFAULT 0 NOT NULL, PRINTKB INTEGER DEFAULT 0 NOT NULL, "
                + "SENDSTATUS INTEGER DEFAULT 0 NOT NULL, ISSERVICE INTEGER DEFAULT 0 NOT NULL, ATTRIBUTES BLOB, "
                + "DISPLAY TEXT, ISVPRICE INTEGER DEFAULT 0 NOT NULL, ISVERPATRIB INTEGER DEFAULT 0 NOT NULL, "
                + "TEXTTIP TEXT DEFAULT '', SIFEN_NCM TEXT, SIFEN_UNIT_CODE INTEGER, SIFEN_IVA_TIPO INTEGER, SIFEN_IVA_PROPORTION REAL, WARRANTY INTEGER DEFAULT 0 NOT NULL, STOCKUNITS REAL DEFAULT 0 NOT NULL, "
                + "PRIMARY KEY (ID), CONSTRAINT PRODUCTS_FK_1 FOREIGN KEY (CATEGORY) REFERENCES CATEGORIES(ID), "
                + "CONSTRAINT PRODUCTS_TAXCAT_FK FOREIGN KEY (TAXCAT) REFERENCES TAXCATEGORIES(ID), "
                + "CONSTRAINT PRODUCTS_ATTRSET_FK FOREIGN KEY (ATTRIBUTESET_ID) REFERENCES ATTRIBUTESET(ID))",
                insert);
    }
    private static void rebuildProductsCat(Connection c) throws SQLException {
        Set<String> cols = columns(c, "PRODUCTS_CAT");
        String catOrder = cols.contains("CATORDER") ? "MAX(CATORDER)" : "0";
        String insert = "INSERT INTO PRODUCTS_CAT__new(PRODUCT, CATORDER) "
                + "SELECT PRODUCT, COALESCE(" + catOrder + ", 0) FROM PRODUCTS_CAT "
                + "WHERE PRODUCT IN (SELECT ID FROM PRODUCTS) GROUP BY PRODUCT";
        rebuild(c, "PRODUCTS_CAT",
                "CREATE TABLE %s (PRODUCT TEXT NOT NULL, CATORDER INTEGER, PRIMARY KEY (PRODUCT), "
                + "CONSTRAINT PRODUCTS_CAT_FK_1 FOREIGN KEY (PRODUCT) REFERENCES PRODUCTS(ID))",
                insert);
    }
    private static void rebuildCategories(Connection c) throws SQLException {
        Set<String> cols = columns(c, "CATEGORIES");
        String textTip = cols.contains("TEXTTIP") ? "TEXTTIP" : "NULL";
        String showName = cols.contains("CATSHOWNAME") ? "COALESCE(CATSHOWNAME, 1)" : "1";
        String insert = "INSERT INTO CATEGORIES__new(ID, NAME, PARENTID, IMAGE, TEXTTIP, CATSHOWNAME) "
                + "SELECT ID, NAME, PARENTID, IMAGE, " + textTip + ", " + showName + " FROM CATEGORIES";
        rebuild(c, "CATEGORIES",
                "CREATE TABLE %s (ID TEXT NOT NULL, NAME TEXT NOT NULL, PARENTID TEXT, IMAGE BLOB, "
                + "TEXTTIP TEXT DEFAULT NULL, CATSHOWNAME INTEGER DEFAULT 1 NOT NULL, PRIMARY KEY (ID), "
                + "CONSTRAINT CATEGORIES_FK_1 FOREIGN KEY (PARENTID) REFERENCES CATEGORIES(ID))",
                insert);
    }
    private static void rebuildClosedCash(Connection c) throws SQLException {
        String insert = "INSERT INTO CLOSEDCASH__new(MONEY, HOST, HOSTSEQUENCE, DATESTART, DATEEND, NOSALES, "
                + "OPENINGBALANCE, OPENINGDATE, OPENINGUSER, OPENINGNOTES, COUNTEDBALANCE, DIFFERENCE, "
                + "CLOSINGUSER, CLOSINGNOTES, APPROVEDBY, APPROVALDATE) "
                + "SELECT MONEY, HOST, HOSTSEQUENCE, DATESTART, DATEEND, NOSALES, 0, NULL, NULL, NULL, "
                + "NULL, NULL, NULL, NULL, NULL, NULL FROM CLOSEDCASH";
        rebuild(c, "CLOSEDCASH",
                "CREATE TABLE %s (MONEY TEXT NOT NULL, HOST TEXT NOT NULL, HOSTSEQUENCE INTEGER NOT NULL, "
                + "DATESTART TEXT NOT NULL, DATEEND TEXT, NOSALES INTEGER DEFAULT 0 NOT NULL, "
                + "OPENINGBALANCE REAL DEFAULT 0 NOT NULL, OPENINGDATE TEXT, OPENINGUSER TEXT, "
                + "OPENINGNOTES TEXT, COUNTEDBALANCE REAL, DIFFERENCE REAL, CLOSINGUSER TEXT, "
                + "CLOSINGNOTES TEXT, APPROVEDBY TEXT, APPROVALDATE TEXT, PRIMARY KEY(MONEY))",
                insert);
    }
    private static void rebuildTaxes(Connection c) throws SQLException {
        Set<String> cols = columns(c, "TAXES");
        String custCat = cols.contains("CUSTCATEGORY") ? "CUSTCATEGORY" : "NULL";
        String parent = cols.contains("PARENTID") ? "PARENTID" : "NULL";
        String cascade = cols.contains("RATECASCADE") ? "COALESCE(RATECASCADE, 0)" : "0";
        String rateOrder = cols.contains("RATEORDER") ? "RATEORDER" : "NULL";
        String insert = "INSERT INTO TAXES__new(ID, NAME, CATEGORY, CUSTCATEGORY, PARENTID, RATE, RATECASCADE, "
                + "RATEORDER) SELECT ID, NAME, CATEGORY, " + custCat + ", " + parent + ", RATE, " + cascade + ", "
                + rateOrder + " FROM TAXES";
        rebuild(c, "TAXES",
                "CREATE TABLE %s (ID TEXT NOT NULL, NAME TEXT NOT NULL, CATEGORY TEXT NOT NULL, CUSTCATEGORY TEXT, "
                + "PARENTID TEXT, RATE REAL NOT NULL, RATECASCADE INTEGER DEFAULT 0 NOT NULL, RATEORDER INTEGER, "
                + "PRIMARY KEY (ID), CONSTRAINT TAXES_CAT_FK FOREIGN KEY (CATEGORY) REFERENCES TAXCATEGORIES(ID), "
                + "CONSTRAINT TAXES_CUSTCAT_FK FOREIGN KEY (CUSTCATEGORY) REFERENCES TAXCUSTCATEGORIES(ID), "
                + "CONSTRAINT TAXES_TAXES_FK FOREIGN KEY (PARENTID) REFERENCES TAXES(ID))",
                insert);
    }
    private static void rebuild(Connection c, String table, String ddlTemplate, String insertSql)
            throws SQLException {
        String newTable = table + "__new";
        try (Statement st = c.createStatement()) {
            st.executeUpdate("DROP TABLE IF EXISTS " + newTable);
            st.executeUpdate(String.format(Locale.ROOT, ddlTemplate, newTable));
            st.executeUpdate(insertSql);
            st.executeUpdate("DROP TABLE " + table);
            st.executeUpdate("ALTER TABLE " + newTable + " RENAME TO " + table);
        }
    }
    private static void syncIndexes(Connection c) throws SQLException {
        try (Statement st = c.createStatement()) {
            for (String legacy : LEGACY_INDEXES) {
                st.executeUpdate("DROP INDEX IF EXISTS " + legacy);
            }
            for (Map.Entry<String, String> entry : EXPECTED_INDEXES.entrySet()) {
                String name = entry.getKey();
                String expected = normalizeSql(entry.getValue());
                String current = currentIndexSql(c, name);
                if (current != null && expected.equals(normalizeSql(current))) {
                    continue;
                }
                if (current != null) {
                    st.executeUpdate("DROP INDEX " + name);
                }
                st.executeUpdate(entry.getValue());
            }
        }
    }
    private static void checkForeignKeys(Connection c) throws SQLException {
        try (Statement st = c.createStatement();
                ResultSet rs = st.executeQuery("PRAGMA foreign_key_check")) {
            if (rs.next()) {
                throw new SQLException("Violacion de clave foranea en SQLite: tabla " + rs.getString("table")
                        + ", fila " + rs.getLong("rowid"));
            }
        }
    }
    private static boolean isCurrent(Connection c) throws SQLException {
        if (!tablesExist(c)) {
            return true;
        }
        for (String table : EXPECTED.keySet()) {
            if (!columnsMatch(c, table)) {
                return false;
            }
        }
        for (Map.Entry<String, String> entry : EXPECTED_INDEXES.entrySet()) {
            String current = currentIndexSql(c, entry.getKey());
            if (current == null || !normalizeSql(current).equals(normalizeSql(entry.getValue()))) {
                return false;
            }
        }
        for (String legacy : LEGACY_INDEXES) {
            if (currentIndexSql(c, legacy) != null) {
                return false;
            }
        }
        return true;
    }
    private static boolean tablesExist(Connection c) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(
                "SELECT COUNT(*) FROM sqlite_master WHERE type='table' AND name=?")) {
            ps.setString(1, "CUSTOMERS");
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() && rs.getInt(1) > 0;
            }
        }
    }
    private static boolean columnsMatch(Connection c, String table) throws SQLException {
        String[] expected = EXPECTED.get(table);
        int index = 0;
        try (Statement st = c.createStatement();
                ResultSet rs = st.executeQuery("PRAGMA table_info(" + table + ")")) {
            while (rs.next()) {
                if (index >= expected.length) {
                    return false;
                }
                String actual = rs.getString("name").toUpperCase(Locale.ENGLISH) + "|"
                        + rs.getString("type").toUpperCase(Locale.ENGLISH) + "|"
                        + rs.getInt("notnull") + "|"
                        + (rs.getString("dflt_value") == null ? "" : rs.getString("dflt_value")) + "|"
                        + rs.getInt("pk");
                if (!expected[index].equals(actual)) {
                    return false;
                }
                index++;
            }
        }
        return index == expected.length;
    }
    private static Set<String> columns(Connection c, String table) throws SQLException {
        Set<String> result = new HashSet<String>();
        try (Statement st = c.createStatement();
                ResultSet rs = st.executeQuery("PRAGMA table_info(" + table + ")")) {
            while (rs.next()) {
                result.add(rs.getString("name").toUpperCase(Locale.ENGLISH));
            }
        }
        return result;
    }
    private static String opt(Set<String> cols, String column, String fallback) {
        return cols.contains(column) ? column : fallback;
    }
    private static String currentIndexSql(Connection c, String name) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(
                "SELECT sql FROM sqlite_master WHERE type='index' AND name=?")) {
            ps.setString(1, name);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getString(1) : null;
            }
        }
    }
    private static String normalizeSql(String sql) {
        String normalized = sql.trim();
        while (normalized.endsWith(";")) {
            normalized = normalized.substring(0, normalized.length() - 1).trim();
        }
        return normalized.replaceAll("\\s+", " ")
                .replaceAll("\\s*([(),])\\s*", "$1")
                .toLowerCase(Locale.ENGLISH);
    }
    private static void put(Map<String, String[]> map, String table, String[] columns) {
        map.put(table, columns);
    }
    private static void addIndex(String sql) {
        String name = sql.replaceAll("(?i)^CREATE\\s+(?:UNIQUE\\s+)?INDEX\\s+(\\w+).*$", "$1");
        EXPECTED_INDEXES.put(name, sql);
    }
    private static void addLegacyIndex(String name) {
        LEGACY_INDEXES.add(name);
    }
}
