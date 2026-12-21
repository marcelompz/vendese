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

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import java.io.File;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.Statement;
import org.junit.Test;

/**
 * Ejecuta el migrador sobre el esquema legacy 3.86.4 (fixture anonimizado),
 * comprueba el mapeo de datos, la idempotencia y la paridad final con una base
 * nueva creada desde SQLite-create.sql.
 */
public class SQLiteSchemaMigrationTest {

    private static final File FIXTURE = new File(
            "test/com/openbravo/data/loader/legacy-sqlite-3.86.4.sql");

    @Test
    public void freshSchemaIsNoOp() throws Exception {
        Class.forName("org.sqlite.JDBC");
        Session session = new Session("jdbc:sqlite::memory:", "", "");
        try {
            SQLiteTestSupport.executeResource(session,
                    "/com/openbravo/pos/scripts/SQLite-create.sql", "test");
            assertFalse(SQLiteSchemaMigrator.migrate(session.getConnection()));
            assertForeignKeysValid(session.getConnection());
        } finally {
            session.close();
        }
    }

    @Test
    public void migratesLegacyDataPreservesRowsAndIsIdempotent() throws Exception {
        Class.forName("org.sqlite.JDBC");
        File file = File.createTempFile("vendese-sqlite-legacy-", ".db");
        file.delete();
        Session session = new Session("jdbc:sqlite:" + file.getAbsolutePath(), "", "");
        try {
            Connection c = session.getConnection();
            SQLiteTestSupport.executeSqlScript(c,
                    SQLiteTestSupport.readFile(FIXTURE));
            insertLegacyFixtureData(c);

            assertTrue("La primera migracion debe cambiar el esquema",
                    SQLiteSchemaMigrator.migrate(c));
            assertFalse("La segunda migracion debe ser idempotente",
                    SQLiteSchemaMigrator.migrate(c));
            assertForeignKeysValid(c);

            assertDataMapping(c);
            assertSchemaMatchesFresh(c);
        } finally {
            session.close();
            file.delete();
        }
    }

    private static void insertLegacyFixtureData(Connection c) throws Exception {
        String[] sql = {
            "INSERT INTO APPLICATIONS VALUES ('unicentaopos','vendese','3.86.4')",
            "INSERT INTO TAXCUSTCATEGORIES VALUES ('0','Normal')",
            "INSERT INTO CATEGORIES(ID,NAME,PARENTID,IMAGE,ISLEAF,TEXTTIP,CATSHOWNAME) "
                + "VALUES ('0','Category Standard',NULL,NULL,1,NULL,1)",
            "INSERT INTO CATEGORIES(ID,NAME,PARENTID,IMAGE,ISLEAF,TEXTTIP,CATSHOWNAME) "
                + "VALUES ('1','Consumables',NULL,NULL,0,NULL,1)",
            "INSERT INTO TAXCATEGORIES VALUES ('0','Tax Exempt')",
            "INSERT INTO TAXCATEGORIES VALUES ('1','Tax Standard')",
            "INSERT INTO TAXES(ID,NAME,CATEGORY,CUSTCATEGORY,PARENTID,RATE,RATECASCADE,"
                + "ORDERSALES,ORDERPURCHASE,VALIDFROM,RATEORDER) "
                + "VALUES ('0','Tax Exempt','0',NULL,NULL,0.0,0,0,0,'2020-01-01',NULL)",
            "INSERT INTO TAXES(ID,NAME,CATEGORY,CUSTCATEGORY,PARENTID,RATE,RATECASCADE,"
                + "ORDERSALES,ORDERPURCHASE,VALIDFROM,RATEORDER) "
                + "VALUES ('1','Tax Standard','1',NULL,NULL,16.0,0,0,0,'2020-01-01',7)",
            "INSERT INTO LOCATIONS VALUES ('0','Default',NULL)",
            "INSERT INTO CUSTOMERS(ID,NAME,TAXID,TAXCATEGORY,CARD,FIRSTNAME,LASTNAME,EMAIL,"
                + "PHONE,PHONE2,FAX,NOTES,ADDRESS,ADDRESS2,POSTAL,CITY,ISVISIBLE,IMAGE) "
                + "VALUES ('c1','Cliente Uno','123','0',NULL,NULL,NULL,NULL,NULL,NULL,NULL,"
                + "NULL,NULL,NULL,NULL,NULL,0,NULL)",
            "INSERT INTO CUSTOMERS(ID,NAME,TAXID,TAXCATEGORY,CARD,FIRSTNAME,LASTNAME,EMAIL,"
                + "PHONE,PHONE2,FAX,NOTES,ADDRESS,ADDRESS2,POSTAL,CITY,ISVISIBLE,IMAGE) "
                + "VALUES ('c2','Cliente Dos','456','0',NULL,NULL,NULL,NULL,NULL,NULL,NULL,"
                + "NULL,NULL,NULL,NULL,NULL,1,NULL)",
            "INSERT INTO ATTRIBUTE VALUES ('a1','Color')",
            "INSERT INTO ATTRIBUTESET VALUES ('s1','Set 1')",
            "INSERT INTO ATTRIBUTESETINSTANCE VALUES ('i1','s1','Instancia 1')",
            "INSERT INTO ATTRIBUTEUSE(ID,ATTRIBUTESET_ID,ATTRIBUTE_ID) "
                + "VALUES ('au1','s1','a1')",
            "INSERT INTO ATTRIBUTEVALUE(ID,ATTRIBUTE_ID,NAME) VALUES ('av1','a1','Rojo')",
            "INSERT INTO PRODUCTS(ID,REFERENCE,CODE,NAME,IDATTRIBUTESET,PRICEBUY,PRICESELL,"
                + "CATEGORY,TAXCAT,ATTRIBUTESET_ID,STOCK,STOCKVOLUME,IMAGE,ISCOM,ISSCALE,"
                + "ATTRIBUTES,STOCKCOST,CODETYPE,ISKITCHEN,PRINTKB,SENDSTATUS,ISSERVICE,"
                + "DISPLAY,ISVPRICE,ISVERPATRIB,TEXTTIP,WARRANTY,STOCKUNITS) "
                + "VALUES ('xxx999','999','999','Product Generic',NULL,0,0,'0','0',NULL,"
                + "10,0,NULL,0,0,NULL,0,NULL,0,0,0,0,NULL,0,0,'',0,0)",
            "INSERT INTO PRODUCTS_CAT(ID,PRODUCT,CATORDER) VALUES ('pc_999','xxx999',2)",
            "INSERT INTO STOCKCURRENT(ID,LOCATION,PRODUCT,ATTRIBUTESETINSTANCE_ID,STOCK) "
                + "VALUES ('sc1','0','xxx999',NULL,2)",
            "INSERT INTO STOCKCURRENT(ID,LOCATION,PRODUCT,ATTRIBUTESETINSTANCE_ID,STOCK) "
                + "VALUES ('sc2','0','xxx999',NULL,3)",
            "INSERT INTO STOCKLEVEL(ID,LOCATION,PRODUCT,ATTRIBUTESETINSTANCE_ID,STOCK) "
                + "VALUES ('sl1','0','xxx999',NULL,10)",
            "INSERT INTO STOCKDIARY(ID,DATENEW,REASON,LOCATION,PRODUCT,"
                + "ATTRIBUTESETINSTANCE_ID,UNITS,PRICE) VALUES "
                + "('sd1','2026-01-01 10:00:00',1,'0','xxx999',NULL,1.0,2.0)"
        };
        for (String statement : sql) {
            SQLiteTestSupport.execute(c, statement);
        }
    }

    private static void assertDataMapping(Connection c) throws Exception {
        assertEquals("versión legacy preservada", "3.86.4",
                scalar(c, "SELECT VERSION FROM APPLICATIONS WHERE ID='unicentaopos'"));
        assertFalse("CUSTOMERS ya no tiene ISVISIBLE",
                columnExists(c, "CUSTOMERS", "ISVISIBLE"));
        assertEquals(2, count(c, "SELECT COUNT(*) FROM CUSTOMERS"));
        assertEquals(0, count(c,
                "SELECT COUNT(*) FROM CUSTOMERS WHERE SEARCHKEY IS NULL OR SEARCHKEY=''"));
        assertEquals(2, count(c, "SELECT COUNT(DISTINCT SEARCHKEY) FROM CUSTOMERS"));
        assertEquals(1, count(c, "SELECT VISIBLE FROM CUSTOMERS WHERE ID='c2'"));
        assertEquals(0, count(c, "SELECT VISIBLE FROM CUSTOMERS WHERE ID='c1'"));
        assertEquals(0, count(c, "SELECT COUNT(*) FROM CUSTOMERS WHERE MAXDEBT<>0 OR CURDEBT<>0"));
        assertNull("CURDATE nulo", scalar(c, "SELECT CURDATE FROM CUSTOMERS WHERE ID='c1'"));

        assertFalse(columnExists(c, "PRODUCTS", "STOCK"));
        assertFalse(columnExists(c, "PRODUCTS", "IDATTRIBUTESET"));
        assertFalse(columnExists(c, "PRODUCTS_CAT", "ID"));
        assertEquals("xxx999", scalar(c, "SELECT ID FROM PRODUCTS WHERE ID='xxx999'"));
        assertEquals(2, count(c, "SELECT CATORDER FROM PRODUCTS_CAT WHERE PRODUCT='xxx999'"));
        assertEquals(1, count(c, "SELECT COUNT(*) FROM PRODUCTS_CAT"));

        assertFalse(columnExists(c, "STOCKCURRENT", "ID"));
        assertFalse(columnExists(c, "STOCKCURRENT", "STOCK"));
        assertEquals(1, count(c, "SELECT COUNT(*) FROM STOCKCURRENT"));
        assertEquals(5.0, Double.parseDouble(scalar(c,
                "SELECT UNITS FROM STOCKCURRENT WHERE PRODUCT='xxx999'")), 0.0001);

        assertEquals(10.0, Double.parseDouble(scalar(c,
                "SELECT STOCKSECURITY FROM STOCKLEVEL WHERE ID='sl1'")), 0.0001);
        assertNull("STOCKMAXIMUM nulo", scalar(c, "SELECT STOCKMAXIMUM FROM STOCKLEVEL"));
        assertNull("APPUSER nulo", scalar(c, "SELECT APPUSER FROM STOCKDIARY WHERE ID='sd1'"));
        assertNull("LINENO nulo", scalar(c, "SELECT LINENO FROM ATTRIBUTEUSE WHERE ID='au1'"));
        assertFalse(columnExists(c, "ATTRIBUTEVALUE", "NAME"));
        assertEquals("Rojo", scalar(c, "SELECT VALUE FROM ATTRIBUTEVALUE WHERE ID='av1'"));
        assertFalse(columnExists(c, "CATEGORIES", "ISLEAF"));
        assertEquals("Category Standard", scalar(c,
                "SELECT NAME FROM CATEGORIES WHERE ID='0'"));
        assertFalse(columnExists(c, "TAXES", "ORDERSALES"));
        assertFalse(columnExists(c, "TAXES", "ORDERPURCHASE"));
        assertFalse(columnExists(c, "TAXES", "VALIDFROM"));
        assertEquals(7, count(c, "SELECT RATEORDER FROM TAXES WHERE ID='1'"));
        assertEquals(16.0, Double.parseDouble(scalar(c,
                "SELECT RATE FROM TAXES WHERE ID='1'")), 0.0001);
    }

    private static void assertSchemaMatchesFresh(Connection migrated) throws Exception {
        Session fresh = new Session("jdbc:sqlite::memory:", "", "");
        try {
            SQLiteTestSupport.executeResource(fresh,
                    "/com/openbravo/pos/scripts/SQLite-create.sql", "test");
            Connection target = fresh.getConnection();
            assertEquals("Columnas migradas vs frescas",
                    SQLiteTestSupport.sqliteColumns(target),
                    SQLiteTestSupport.sqliteColumns(migrated));
            assertEquals("Indices migrados vs frescos",
                    SQLiteTestSupport.sqliteIndexes(target),
                    SQLiteTestSupport.sqliteIndexes(migrated));
            assertEquals("FK migradas vs frescas",
                    SQLiteTestSupport.sqliteForeignKeys(target),
                    SQLiteTestSupport.sqliteForeignKeys(migrated));
            assertEquals(33, SQLiteTestSupport.sqliteIndexes(migrated).size());
        } finally {
            fresh.close();
        }
    }

    private static void assertForeignKeysValid(Connection c) throws Exception {
        Statement st = c.createStatement();
        try {
            ResultSet rs = st.executeQuery("PRAGMA foreign_key_check");
            try {
                assertFalse("foreign_key_check devolvio violaciones", rs.next());
            } finally {
                rs.close();
            }
        } finally {
            st.close();
        }
    }

    private static boolean columnExists(Connection c, String table, String column)
            throws Exception {
        Statement st = c.createStatement();
        try {
            ResultSet rs = st.executeQuery("PRAGMA table_info(" + table + ")");
            try {
                while (rs.next()) {
                    if (column.equalsIgnoreCase(rs.getString("name"))) {
                        return true;
                    }
                }
                return false;
            } finally {
                rs.close();
            }
        } finally {
            st.close();
        }
    }

    private static int count(Connection c, String sql) throws Exception {
        return Integer.parseInt(scalar(c, sql));
    }

    private static String scalar(Connection c, String sql) throws Exception {
        Statement st = c.createStatement();
        try {
            ResultSet rs = st.executeQuery(sql);
            try {
                assertTrue("Sin filas: " + sql, rs.next());
                Object value = rs.getObject(1);
                return value == null ? null : value.toString();
            } finally {
                rs.close();
            }
        } finally {
            st.close();
        }
    }
}
