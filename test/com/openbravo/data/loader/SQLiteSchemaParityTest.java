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
import static org.junit.Assert.assertTrue;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.Test;

/**
 * Verifica la paridad real de esquema entre Derby (fuente de verdad) y SQLite:
 * 55 tablas, columnas/tipos equivalentes, PK, 51 FK, 47 indices y semillas.
 */
public class SQLiteSchemaParityTest {

    @Test
    public void freshSchemasMatchDerby() throws Exception {
        Class.forName("org.apache.derby.jdbc.EmbeddedDriver");
        Class.forName("org.sqlite.JDBC");
        String derbyUrl = "jdbc:derby:memory:parity_" + System.nanoTime() + ";create=true";
        Session derby = new Session(derbyUrl, "APP", "");
        Session sqlite = new Session("jdbc:sqlite::memory:", "", "");
        try {
            SQLiteTestSupport.executeResource(derby,
                    "/com/openbravo/pos/scripts/Derby-create.sql", "parity");
            SQLiteTestSupport.executeResource(sqlite,
                    "/com/openbravo/pos/scripts/SQLite-create.sql", "parity");

            Map<String, List<String>> derbyColumns = SQLiteTestSupport.derbyColumns(
                    derby.getConnection());
            Map<String, List<String>> sqliteColumns = SQLiteTestSupport.sqliteColumns(
                    sqlite.getConnection());
            assertEquals("Numero de tablas", 55, sqliteColumns.size());
            assertEquals("Tablas Derby vs SQLite", derbyColumns.keySet(), sqliteColumns.keySet());
            for (String table : derbyColumns.keySet()) {
                assertEquals("Columnas de " + table, comparable(table, derbyColumns.get(table)),
                        comparable(table, sqliteColumns.get(table)));
            }

            Map<String, String> derbyIndexes = derbyIndexMap(derby.getConnection());
            Map<String, String> sqliteIndexes = sqliteIndexMap(sqlite.getConnection());
            assertEquals("Numero de indices", 47, sqliteIndexes.size());
            assertTrue("SQLite debe incluir todos los indices de Derby",
                    sqliteIndexes.keySet().containsAll(derbyIndexes.keySet()));

            Set<String> derbyFks = SQLiteTestSupport.derbyForeignKeys(derby.getConnection());
            Set<String> sqliteFks = SQLiteTestSupport.sqliteForeignKeys(sqlite.getConnection());
            assertEquals("Numero de claves foraneas", 51, sqliteFks.size());
            assertEquals("Claves foraneas Derby vs SQLite", derbyFks, sqliteFks);

            assertSeedsEqual(derby.getConnection(), sqlite.getConnection());
        } finally {
            sqlite.close();
            derby.close();
            try {
                DriverManager.getConnection("jdbc:derby:memory:parity_" + System.nanoTime()
                        + ";shutdown=true");
            } catch (SQLException expected) {
                // Derby lanza SQLException 08006 al apagar un motor en memoria.
            }
        }
    }

    private static List<String> comparable(String table, List<String> columns) {
        List<String> result = new ArrayList<String>();
        for (String column : columns) {
            String[] parts = column.split("\\|", -1);
            String def = normalizeDefault(parts[3]);
            String pk = parts[4];
            if (isIdentitySequenceTable(table) && "ID".equals(parts[0])) {
                // Derby expone GENERATED ALWAYS AS IDENTITY sin PK en metadata;
                // SQLite usa INTEGER NOT NULL PRIMARY KEY AUTOINCREMENT equivalente.
                pk = "1";
            } else {
                // SQLite informa el ordinal de PK compuesta (1,2...); Derby solo
                // expone pertenencia a la PK, se normaliza a 0/1.
                pk = "0".equals(pk) ? "0" : "1";
            }
            result.add(parts[0] + "|" + normalizeType(parts[1]) + "|" + parts[2] + "|" + def + "|" + pk);
        }
        return result;
    }

    private static boolean isIdentitySequenceTable(String table) {
        return "TICKETSNUM".equals(table) || "TICKETSNUM_REFUND".equals(table)
                || "TICKETSNUM_PAYMENT".equals(table) || "PICKUP_NUMBER".equals(table);
    }

    private static String normalizeDefault(String value) {
        String v = value.trim();
        if ("NULL".equalsIgnoreCase(v) || v.toUpperCase().startsWith("AUTOINCREMENT")) {
            return "";
        }
        while (v.startsWith("(") && v.endsWith(")")) {
            v = v.substring(1, v.length() - 1).trim();
        }
        if (v.startsWith("'") && v.endsWith("'")) {
            v = v.substring(1, v.length() - 1);
        }
        return v;
    }

    private static String normalizeType(String type) {
        String t = type.toUpperCase();
        if ("SMALLINT".equals(t)) {
            return "INTEGER";
        }
        return t;
    }

    private static Map<String, String> derbyIndexMap(Connection connection) throws SQLException {
        Map<String, List<String>> columns = SQLiteTestSupport.derbyIndexColumns(connection);
        Map<String, String> result = new java.util.TreeMap<String, String>();
        for (Map.Entry<String, List<String>> entry : columns.entrySet()) {
            List<String> values = entry.getValue();
            result.put(entry.getKey(), values.get(0) + "|"
                    + SQLiteTestSupport.join(values.subList(1, values.size()), ","));
        }
        return result;
    }

    private static Map<String, String> sqliteIndexMap(Connection connection) throws SQLException {
        return SQLiteTestSupport.sqliteIndexes(connection);
    }

    private static void assertSeedsEqual(Connection derby, Connection sqlite) throws SQLException {
        assertRowsEqual("CATEGORIES", derby, sqlite,
                "SELECT ID, NAME FROM CATEGORIES ORDER BY ID");
        assertRowsEqual("TAXCATEGORIES", derby, sqlite,
                "SELECT ID, NAME FROM TAXCATEGORIES ORDER BY ID");
        assertRowsEqual("TAXES", derby, sqlite,
                "SELECT ID, NAME, CATEGORY, RATE FROM TAXES ORDER BY ID");
        assertRowsEqual("LOCATIONS", derby, sqlite,
                "SELECT ID, NAME FROM LOCATIONS ORDER BY ID");
        assertRowsEqual("PRODUCTS generico", derby, sqlite,
                "SELECT ID, REFERENCE, CODE, NAME, CATEGORY, TAXCAT FROM PRODUCTS "
                + "WHERE ID = 'xxx999_999xxx_x9x9x9'");
        assertEquals("PRODUCTS_CAT sin fila semilla en ambos motores",
                queryRows(derby, "SELECT PRODUCT, CATORDER FROM PRODUCTS_CAT ORDER BY PRODUCT"),
                queryRows(sqlite, "SELECT PRODUCT, CATORDER FROM PRODUCTS_CAT ORDER BY PRODUCT"));
    }

    private static void assertRowsEqual(String label, Connection derby, Connection sqlite,
            String sql) throws SQLException {
        List<List<String>> derbyRows = queryRows(derby, sql);
        List<List<String>> sqliteRows = queryRows(sqlite, sql);
        assertTrue(label + " no debe estar vacio", !derbyRows.isEmpty());
        assertEquals(label, derbyRows, sqliteRows);
    }

    private static List<List<String>> queryRows(Connection connection, String sql)
            throws SQLException {
        List<List<String>> rows = new ArrayList<List<String>>();
        Statement st = connection.createStatement();
        try {
            ResultSet rs = st.executeQuery(sql);
            try {
                int count = rs.getMetaData().getColumnCount();
                while (rs.next()) {
                    List<String> row = new ArrayList<String>();
                    for (int i = 1; i <= count; i++) {
                        Object value = rs.getObject(i);
                        if (value instanceof Number) {
                            row.add(String.format(java.util.Locale.ROOT, "%.4f",
                                    ((Number) value).doubleValue()));
                        } else {
                            row.add(value == null ? "<null>" : value.toString());
                        }
                    }
                    rows.add(row);
                }
            } finally {
                rs.close();
            }
        } finally {
            st.close();
        }
        return rows;
    }
}
