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

import static org.junit.Assert.assertTrue;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;

/**
 * Utilidades compartidas por las pruebas de esquema SQLite.
 */
final class SQLiteTestSupport {

    private SQLiteTestSupport() {
    }

    static void executeResource(Session session, String resource, String version) throws Exception {
        BatchSentenceResource batch = new BatchSentenceResource(session, resource);
        batch.putParameter("APP_ID", "vendese");
        batch.putParameter("APP_NAME", "vendese");
        batch.putParameter("APP_VERSION", version);
        List errors = batch.list();
        assertTrue("Errores al ejecutar " + resource + ": " + errors, errors.isEmpty());
    }

    static String readFile(File file) throws IOException {
        FileInputStream in = new FileInputStream(file);
        try {
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            byte[] buffer = new byte[4096];
            int read;
            while ((read = in.read(buffer)) >= 0) {
                out.write(buffer, 0, read);
            }
            return new String(out.toByteArray(), "UTF-8");
        } finally {
            in.close();
        }
    }

    static void executeSqlScript(Connection connection, String script) throws SQLException {
        StringBuilder current = new StringBuilder();
        String[] lines = script.split("\\r?\\n");
        for (String line : lines) {
            String trimmed = line.trim();
            if (trimmed.startsWith("--")) {
                continue;
            }
            current.append(line).append('\n');
        }
        for (String statement : current.toString().split(";")) {
            String sql = statement.trim();
            if (sql.length() > 0) {
                Statement st = connection.createStatement();
                try {
                    st.execute(sql);
                } finally {
                    st.close();
                }
            }
        }
    }

    static Map<String, List<String>> sqliteColumns(Connection connection) throws SQLException {
        Map<String, List<String>> result = new TreeMap<String, List<String>>();
        for (String table : sqliteTables(connection)) {
            List<String> columns = new ArrayList<String>();
            Statement st = connection.createStatement();
            try {
                ResultSet rs = st.executeQuery("PRAGMA table_info(\"" + table + "\")");
                try {
                    while (rs.next()) {
                        String dflt = rs.getString("dflt_value");
                        columns.add(rs.getString("name").toUpperCase() + "|"
                                + rs.getString("type").toUpperCase() + "|"
                                + rs.getInt("notnull") + "|"
                                + (dflt == null ? "" : dflt) + "|"
                                + rs.getInt("pk"));
                    }
                } finally {
                    rs.close();
                }
            } finally {
                st.close();
            }
            result.put(table.toUpperCase(), columns);
        }
        return result;
    }

    static List<String> sqliteTables(Connection connection) throws SQLException {
        List<String> tables = new ArrayList<String>();
        Statement st = connection.createStatement();
        try {
            ResultSet rs = st.executeQuery(
                    "SELECT name FROM sqlite_master WHERE type='table' "
                    + "AND name NOT LIKE 'sqlite_%' ORDER BY name");
            try {
                while (rs.next()) {
                    tables.add(rs.getString(1));
                }
            } finally {
                rs.close();
            }
        } finally {
            st.close();
        }
        return tables;
    }

    static Map<String, String> sqliteIndexes(Connection connection) throws SQLException {
        Map<String, String> result = new TreeMap<String, String>();
        for (String table : sqliteTables(connection)) {
            Statement st = connection.createStatement();
            try {
                ResultSet rs = st.executeQuery("PRAGMA index_list(\"" + table + "\")");
                try {
                    while (rs.next()) {
                        String origin = rs.getString("origin");
                        if (!"c".equals(origin)) {
                            continue;
                        }
                        String name = rs.getString("name");
                        boolean unique = rs.getInt("unique") != 0;
                        List<String> columns = new ArrayList<String>();
                        Statement info = connection.createStatement();
                        try {
                            ResultSet cols = info.executeQuery("PRAGMA index_info(\"" + name + "\")");
                            try {
                                while (cols.next()) {
                                    columns.add(cols.getString("name").toUpperCase());
                                }
                            } finally {
                                cols.close();
                            }
                        } finally {
                            info.close();
                        }
                        result.put(name.toUpperCase(), table.toUpperCase() + "|"
                                + (unique ? "1" : "0") + "|" + join(columns, ","));
                    }
                } finally {
                    rs.close();
                }
            } finally {
                st.close();
            }
        }
        return result;
    }

    static Set<String> sqliteForeignKeys(Connection connection) throws SQLException {
        Set<String> result = new TreeSet<String>();
        for (String table : sqliteTables(connection)) {
            Statement st = connection.createStatement();
            try {
                ResultSet rs = st.executeQuery("PRAGMA foreign_key_list(\"" + table + "\")");
                try {
                    Map<Integer, List<String[]>> byId = new LinkedHashMap<Integer, List<String[]>>();
                    while (rs.next()) {
                        int id = rs.getInt("id");
                        List<String[]> rows = byId.get(id);
                        if (rows == null) {
                            rows = new ArrayList<String[]>();
                            byId.put(id, rows);
                        }
                        rows.add(new String[] {
                            String.valueOf(rs.getInt("seq")),
                            rs.getString("from"),
                            rs.getString("table"),
                            rs.getString("to")
                        });
                    }
                    for (List<String[]> rows : byId.values()) {
                        sortBySeq(rows);
                        List<String> from = new ArrayList<String>();
                        List<String> to = new ArrayList<String>();
                        String refTable = null;
                        for (String[] row : rows) {
                            from.add(row[1].toUpperCase());
                            refTable = row[2].toUpperCase();
                            to.add(row[3] == null ? "ID" : row[3].toUpperCase());
                        }
                        result.add(table.toUpperCase() + "|" + join(from, ",") + "->"
                                + refTable + "|" + join(to, ","));
                    }
                } finally {
                    rs.close();
                }
            } finally {
                st.close();
            }
        }
        return result;
    }

    private static void sortBySeq(List<String[]> rows) {
        for (int i = 1; i < rows.size(); i++) {
            String[] current = rows.get(i);
            int j = i - 1;
            while (j >= 0 && Integer.parseInt(rows.get(j)[0]) > Integer.parseInt(current[0])) {
                rows.set(j + 1, rows.get(j));
                j--;
            }
            rows.set(j + 1, current);
        }
    }

    static int queryInt(Connection connection, String sql) throws SQLException {
        Statement st = connection.createStatement();
        try {
            ResultSet rs = st.executeQuery(sql);
            try {
                assertTrue("Sin filas para " + sql, rs.next());
                return rs.getInt(1);
            } finally {
                rs.close();
            }
        } finally {
            st.close();
        }
    }

    static String queryString(Connection connection, String sql) throws SQLException {
        Statement st = connection.createStatement();
        try {
            ResultSet rs = st.executeQuery(sql);
            try {
                assertTrue("Sin filas para " + sql, rs.next());
                return rs.getString(1);
            } finally {
                rs.close();
            }
        } finally {
            st.close();
        }
    }

    static void execute(Connection connection, String sql) throws SQLException {
        Statement st = connection.createStatement();
        try {
            st.execute(sql);
        } finally {
            st.close();
        }
    }

    static void executePrepared(Connection connection, String sql, Object... params)
            throws SQLException {
        PreparedStatement ps = connection.prepareStatement(sql);
        try {
            for (int i = 0; i < params.length; i++) {
                ps.setObject(i + 1, params[i]);
            }
            ps.executeUpdate();
        } finally {
            ps.close();
        }
    }

    static String join(List<String> values, String separator) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < values.size(); i++) {
            if (i > 0) {
                sb.append(separator);
            }
            sb.append(values.get(i));
        }
        return sb.toString();
    }
}
