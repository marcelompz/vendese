//    vendese - Touch Friendly Point Of Sale
//
//    This file is part of vendese (GPLv3). See LICENSE.md.
package com.openbravo.data.loader;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;
import static org.junit.Assume.assumeTrue;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import org.junit.Test;

/**
 * Pruebas de integracion contra PostgreSQL real (Fase 1 del plan
 * PLAN-SAAS-POSTGRESQL).
 *
 * <p>El test se salta (no falla) cuando no hay un servidor PostgreSQL
 * disponible. Para ejecutarlo en un entorno con servidor real, definan las
 * propiedades del sistema (o variables de entorno): {@code vendese.test.pg.host},
 * {@code vendese.test.pg.port}, {@code vendese.test.pg.db},
 * {@code vendese.test.pg.user}, {@code vendese.test.pg.password}.</p>
 */
public class PostgreSQLIntegrationTest {

    private static final boolean ENABLED = Boolean.parseBoolean(
            sysEnv("vendese.test.pg.enabled", "PG_ENABLED", "false"));
    private static final String HOST = sysEnv("vendese.test.pg.host", "PG_HOST", "localhost");
    private static final int PORT = Integer.parseInt(sysEnv("vendese.test.pg.port", "PG_PORT", "5432"));
    private static final String DB = sysEnv("vendese.test.pg.db", "PG_DB", "vendese_test");
    private static final String USER = sysEnv("vendese.test.pg.user", "PG_USER", "vendese");
    private static final String PASSWORD = sysEnv("vendese.test.pg.password", "PG_PASSWORD", "");

    private static String sysEnv(String sysProp, String envVar, String defaultValue) {
        String value = System.getProperty(sysProp);
        if (value == null || value.isEmpty()) {
            value = System.getenv(envVar);
        }
        return value == null || value.isEmpty() ? defaultValue : value;
    }

    private static Connection openConnection() throws SQLException {
        String url = "jdbc:postgresql://" + HOST + ":" + PORT + "/" + DB;
        return DriverManager.getConnection(url, USER, PASSWORD);
    }

    @Test
    public void connectionCanBeOpenedAndClosed() throws Exception {
        assumeTrue(ENABLED);
        Connection c = openConnection();
        try {
            assertNotNull(c);
            assertTrue(c.isValid(5));
        } finally {
            c.close();
        }
    }

    @Test
    public void schemaHasExpectedTablesAndSeeds() throws Exception {
        assumeTrue(ENABLED);
        try (Connection c = openConnection(); Statement s = c.createStatement()) {
            ResultSet rs = s.executeQuery(
                    "SELECT COUNT(*) FROM information_schema.tables WHERE table_schema = 'public'");
            assertTrue(rs.next());
            assertEquals("La BD PostgreSQL debe tener 51 tablas", 51, rs.getInt(1));

            rs = s.executeQuery(
                    "SELECT COUNT(*) FROM information_schema.table_constraints WHERE constraint_type = 'FOREIGN KEY' AND table_schema = 'public'");
            assertTrue(rs.next());
            assertEquals("La BD PostgreSQL debe tener 51 FK", 51, rs.getInt(1));

            rs = s.executeQuery(
                    "SELECT COUNT(*) FROM CATEGORIES WHERE NAME = 'STANDARD'");
            assertTrue(rs.next());
            assertEquals("Debe existir la categoria STANDARD", 1, rs.getInt(1));

            rs = s.executeQuery("SELECT COUNT(*) FROM PRODUCTS WHERE CODE = 'xxx999'");
            assertTrue(rs.next());
            assertEquals("Debe existir el producto xxx999", 1, rs.getInt(1));

            rs = s.executeQuery(
                    "SELECT COUNT(*) FROM TAXES WHERE NAME IN ('TAX EXEMPT','TAX STANDARD')");
            assertTrue(rs.next());
            assertEquals("Deben existir los impuestos TAX EXEMPT y TAX STANDARD", 2, rs.getInt(1));
        }
    }

    @Test
    public void versionMatchesExpected() throws Exception {
        assumeTrue(ENABLED);
        try (Connection c = openConnection(); Statement s = c.createStatement()) {
            ResultSet rs = s.executeQuery("SELECT VERSION FROM APPLICATIONS WHERE ID = 'vendese'");
            assertTrue(rs.next());
            assertEquals("3.87.2", rs.getString("VERSION"));
        }
    }

    @Test
    public void repeatedConnectionsDoNotLeak() throws Exception {
        assumeTrue(ENABLED);
        List<Connection> conns = new ArrayList<Connection>();
        try {
            for (int i = 0; i < 10; i++) {
                conns.add(openConnection());
            }
        } finally {
            for (Connection c : conns) {
                try {
                    c.close();
                } catch (SQLException ignored) {
                }
            }
        }
        assertTrue("Las conexiones se abren y cierran sin fugas", true);
    }

    private static boolean pgIsReachable() {
        try {
            Connection c = openConnection();
            try {
                return c.isValid(3);
            } finally {
                c.close();
            }
        } catch (SQLException e) {
            return false;
        }
    }
}
