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
import static org.junit.Assert.assertTrue;
import com.openbravo.basic.BasicException;
import com.openbravo.pos.forms.datalogic.DataLogicCash;
import com.openbravo.pos.forms.datalogic.DataLogicCatalog;
import com.openbravo.pos.ticket.CategoryInfo;
import com.openbravo.pos.ticket.ProductInfoExt;
import java.io.File;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.util.Date;
import java.util.List;
import java.util.UUID;
import org.junit.Test;

/**
 * Pruebas de integracion con el esquema SQLite real y claves foraneas activas:
 * consultas y altas usadas por catalogo, stock, clientes, caja y cierre.
 */
public class SQLiteAppQueryIntegrationTest {

    @Test
    public void realCatalogStockCashAndConstraintFlow() throws Exception {
        Class.forName("org.sqlite.JDBC");
        File file = File.createTempFile("vendese-sqlite-app-", ".db");
        file.delete();
        Session session = new Session("jdbc:sqlite:" + file.getAbsolutePath(), "", "");
        try {
            Connection c = session.getConnection();
            SQLiteTestSupport.executeResource(session,
                    "/com/openbravo/pos/scripts/SQLite-create.sql", "test");
            assertEquals(1, SQLiteTestSupport.queryInt(c, "PRAGMA foreign_keys"));
            SQLiteTestSupport.execute(c,
                    "INSERT INTO STOCKCURRENT(LOCATION,PRODUCT,UNITS) "
                    + "VALUES ('0','xxx999_999xxx_x9x9x9',0.0)");

            DataLogicCatalog catalog = new DataLogicCatalog();
            catalog.init(session);
            assertEquals("xxx999_999xxx_x9x9x9", catalog.getGenericProductID());
            ProductInfoExt generic = catalog.getProductInfoByCode("xxx999");
            assertNotNull(generic);
            assertEquals("xxx999_999xxx_x9x9x9", generic.getID());
            assertNotNull(catalog.getProductInfoByReference("xxx999"));
            assertNotNull(catalog.getProductInfo(generic.getID()));
            assertEquals(0, catalog.getProductCatalog("000").size());
            List<CategoryInfo> categories = catalog.getRootCategories();
            assertTrue("Debe haber categorias raiz", !categories.isEmpty());

            insertProduct(catalog);

            ProductInfoExt inserted = catalog.getProductInfoByCode("BAR1");
            assertNotNull("Producto insertado visible por codigo", inserted);
            assertEquals("Product Test", inserted.getName());
            assertEquals(1, catalog.getProductCatalog("000").size());
            assertEquals(1, SQLiteTestSupport.queryInt(c,
                    "SELECT COUNT(*) FROM PRODUCTS_CAT WHERE PRODUCT='"
                    + inserted.getID() + "'"));
            assertEquals(1, SQLiteTestSupport.queryInt(c,
                    "SELECT COUNT(*) FROM STOCKCURRENT WHERE PRODUCT='"
                    + inserted.getID() + "'"));

            // Categorias, impuestos y atributos con FK activas.
            SQLiteTestSupport.execute(c,
                    "INSERT INTO CATEGORIES(ID,NAME,PARENTID,IMAGE,TEXTTIP,CATSHOWNAME) "
                    + "VALUES ('cat-test','Cat Test',NULL,NULL,NULL,1)");
            SQLiteTestSupport.execute(c,
                    "INSERT INTO TAXCATEGORIES(ID,NAME) VALUES ('tc-test','Tax Cat Test')");
            SQLiteTestSupport.execute(c,
                    "INSERT INTO TAXES(ID,NAME,CATEGORY,CUSTCATEGORY,PARENTID,RATE,"
                    + "RATECASCADE,RATEORDER) VALUES ('tax-test','Tax Test','tc-test',"
                    + "NULL,NULL,0.05,0,1)");
            SQLiteTestSupport.execute(c,
                    "INSERT INTO ATTRIBUTE(ID,NAME) VALUES ('a-test','Color')");
            SQLiteTestSupport.execute(c,
                    "INSERT INTO ATTRIBUTESET(ID,NAME) VALUES ('s-test','Set Test')");
            SQLiteTestSupport.execute(c,
                    "INSERT INTO ATTRIBUTEUSE(ID,ATTRIBUTESET_ID,ATTRIBUTE_ID,LINENO) "
                    + "VALUES ('au-test','s-test','a-test',1)");
            SQLiteTestSupport.execute(c,
                    "INSERT INTO ATTRIBUTEVALUE(ID,ATTRIBUTE_ID,VALUE) "
                    + "VALUES ('av-test','a-test','Azul')");

            // Cliente: SEARCHKEY obligatorio y FK TAXCATEGORY validada.
            SQLiteTestSupport.execute(c,
                    "INSERT INTO TAXCUSTCATEGORIES(ID,NAME) VALUES ('0','Normal')");
            SQLiteTestSupport.executePrepared(c,
                    "INSERT INTO CUSTOMERS(ID,SEARCHKEY,TAXID,NAME,TAXCATEGORY,CARD,"
                    + "MAXDEBT,ADDRESS,ADDRESS2,POSTAL,CITY,REGION,COUNTRY,FIRSTNAME,"
                    + "LASTNAME,EMAIL,PHONE,PHONE2,FAX,NOTES,VISIBLE,CURDATE,CURDEBT,IMAGE) "
                    + "VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?)",
                    "cust-test", "Cliente Test", "123", "Cliente Test", "0", null,
                    0.0, null, null, null, null, null, null, null, null, null, null,
                    null, null, null, 1, null, 0.0, null);

            // Una FK invalida debe fallar con foreign_keys=ON.
            boolean rejected = false;
            try {
                SQLiteTestSupport.executePrepared(c,
                        "INSERT INTO CUSTOMERS(ID,SEARCHKEY,TAXID,NAME,TAXCATEGORY,CARD,"
                        + "MAXDEBT,ADDRESS,ADDRESS2,POSTAL,CITY,REGION,COUNTRY,FIRSTNAME,"
                        + "LASTNAME,EMAIL,PHONE,PHONE2,FAX,NOTES,VISIBLE,CURDATE,CURDEBT,IMAGE) "
                        + "VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?)",
                        "cust-bad", "Cliente Malo", "999", "Cliente Malo", "NO-EXISTE",
                        null, 0.0, null, null, null, null, null, null, null, null, null,
                        null, null, null, null, 1, null, 0.0, null);
            } catch (SQLException expected) {
                rejected = true;
            }
            assertTrue("FK invalida de cliente debe rechazarse", rejected);
            assertFalse(SQLiteTestSupport.sqliteForeignKeys(c).isEmpty());

            // Movimiento de stock mediante la sentencia real de la app.
            catalog.getStockDiaryInsert().exec(new Object[] {
                UUID.randomUUID().toString(),
                new Date(),
                1,
                "0",
                inserted.getID(),
                null,
                5.0,
                2.0,
                "admin"
            });
            assertEquals(5.0, Double.parseDouble(SQLiteTestSupport.queryString(c,
                    "SELECT UNITS FROM STOCKCURRENT WHERE PRODUCT='"
                    + inserted.getID() + "' AND ATTRIBUTESETINSTANCE_ID IS NULL")), 0.0001);
            assertEquals(1, SQLiteTestSupport.queryInt(c,
                    "SELECT COUNT(*) FROM STOCKDIARY WHERE PRODUCT='"
                    + inserted.getID() + "'"));

            // Caja, venta, cobros y cierre con fechas timestamp.
            Timestamp opened = new Timestamp(1700000000123L);
            PreparedStatement cash = c.prepareStatement(
                    "INSERT INTO CLOSEDCASH(MONEY,HOST,HOSTSEQUENCE,DATESTART,DATEEND,"
                    + "NOSALES) VALUES (?,?,?,?,NULL,0)");
            try {
                cash.setString(1, "cash-test");
                cash.setString(2, "host");
                cash.setInt(3, 1);
                cash.setTimestamp(4, opened);
                cash.executeUpdate();
            } finally {
                cash.close();
            }
            SQLiteTestSupport.executePrepared(c,
                    "INSERT INTO RECEIPTS(ID,MONEY,DATENEW,ATTRIBUTES,PERSON) "
                    + "VALUES (?,?,?,?,?)",
                    "receipt-test", "cash-test", new Timestamp(1700000001123L), null, null);
            SQLiteTestSupport.executePrepared(c,
                    "INSERT INTO PAYMENTS(ID,RECEIPT,PAYMENT,TOTAL,TRANSID,RETURNMSG,"
                    + "NOTES,TENDERED,CARDNAME) VALUES (?,?,?,?,?,?,?,?,?)",
                    "payment-test", "receipt-test", "cash", 12.5, null, null, null,
                    12.5, null);

            DataLogicCash dlCash = new DataLogicCash();
            dlCash.init(session);
            assertTrue(dlCash.isCashActive("cash-test"));
            assertEquals(1, dlCash.getActiveCashIndex().list().size());
            assertEquals(1, dlCash.getCashMovements("cash-test").list("cash-test").size());
            assertEquals(1, dlCash.getCashList().list().size());
            assertTrue(dlCash.getPaymentsTypes().list().contains("cash"));

            // Consulta portable de aperturas de cajon (sin {fn TIMESTAMP(...)}).
            PreparedStatement drawer = c.prepareStatement(
                    "SELECT COUNT(*) FROM DRAWEROPENED WHERE OPENDATE > ?");
            try {
                drawer.setTimestamp(1, opened);
                ResultSet rs = drawer.executeQuery();
                try {
                    assertTrue(rs.next());
                    assertEquals(0, rs.getInt(1));
                } finally {
                    rs.close();
                }
            } finally {
                drawer.close();
            }

            PreparedStatement close = c.prepareStatement(
                    "UPDATE CLOSEDCASH SET DATEEND=? WHERE MONEY=?");
            try {
                close.setTimestamp(1, new Timestamp(1700000002000L));
                close.setString(2, "cash-test");
                assertEquals(1, close.executeUpdate());
            } finally {
                close.close();
            }
            assertFalse(dlCash.isCashActive("cash-test"));
            assertEquals(1, dlCash.getCashList().list().size());
        } finally {
            session.close();
            file.delete();
        }
    }

    @SuppressWarnings("unchecked")
    private static void insertProduct(DataLogicCatalog catalog) throws BasicException {
        Object[] values = new Object[25];
        values[0] = "prod-test";
        values[1] = "REF1";
        values[2] = "BAR1";
        values[3] = "Product Test";
        values[4] = false;
        values[5] = false;
        values[6] = 1.0;
        values[7] = 2.0;
        values[8] = "000";
        values[9] = "001";
        values[10] = null;
        values[11] = null;
        values[12] = null;
        values[13] = null;
        values[14] = Boolean.TRUE;
        values[15] = 1;
        values[16] = null;
        values[17] = false;
        values[18] = false;
        values[19] = "<HTML>Product Test";
        values[20] = false;
        values[21] = false;
        values[22] = "Product Test";
        values[23] = false;
        values[24] = 0.0;
        catalog.getProductCatInsert().exec(values);
    }
}
