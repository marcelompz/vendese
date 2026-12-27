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
import java.sql.DatabaseMetaData;
import java.sql.Statement;
import java.sql.ResultSet;
import java.util.List;
import org.junit.Test;

/**
 * Ejecuta el script de creacion de SQLite sobre una base en memoria para
 * verificar que es sintacticamente valido y que las claves foraneas anadidas al
 * final se aplican correctamente.
 */
public class SQLiteCreateScriptTest {

    @Test
    public void createScriptRunsOnInMemoryDatabase() throws Exception {
        Class.forName("org.sqlite.JDBC");
        Session session = new Session("jdbc:sqlite::memory:", "", "");
        try {
            BatchSentenceResource batch = new BatchSentenceResource(
                    session, "/com/openbravo/pos/scripts/SQLite-create.sql");
            batch.putParameter("APP_ID", "vendese");
            batch.putParameter("APP_NAME", "vendese");
            batch.putParameter("APP_VERSION", "test");
            List errors = batch.list();
            assertTrue("Errores al ejecutar SQLite-create.sql: " + errors, errors.isEmpty());
            assertEquals(51, countForeignKeys(session.getConnection()));
        } finally {
            session.close();
        }
    }

    @Test
    public void createScriptIncludesOutboxAndRequiredSeeds() throws Exception {
        Class.forName("org.sqlite.JDBC");
        Session session = new Session("jdbc:sqlite::memory:", "", "");
        try {
            BatchSentenceResource batch = new BatchSentenceResource(
                    session, "/com/openbravo/pos/scripts/SQLite-create.sql");
            batch.putParameter("APP_ID", "vendese");
            batch.putParameter("APP_NAME", "vendese");
            batch.putParameter("APP_VERSION", "test");
            batch.list();

            assertTrue("SQLite-create.sql debe crear INTEGRATION_OUTBOX",
                    hasTable(session.getConnection(), "INTEGRATION_OUTBOX"));
            assertTrue("SQLite-create.sql debe contener la categoria semilla",
                    containsSeed(session.getConnection(), "CATEGORIES", "NAME", "Category Standard"));
            assertTrue("SQLite-create.sql debe contener el producto semilla",
                    containsSeed(session.getConnection(), "PRODUCTS", "REFERENCE", "xxx999"));
            assertTrue("SQLite-create.sql debe contener el impuesto exento",
                    containsSeed(session.getConnection(), "TAXES", "NAME", "Tax Exempt"));
            assertTrue("SQLite-create.sql debe contener el impuesto estandar",
                    containsSeed(session.getConnection(), "TAXES", "NAME", "Tax Standard"));
        } finally {
            session.close();
        }
    }

    private static boolean hasTable(Connection connection, String table) throws Exception {
        DatabaseMetaData metaData = connection.getMetaData();
        ResultSet tables = metaData.getTables(null, null, table, new String[] {"TABLE"});
        try {
            return tables.next();
        } finally {
            tables.close();
        }
    }

    private static boolean containsSeed(Connection connection, String table, String column, String value) throws Exception {
        Statement statement = connection.createStatement();
        try {
            ResultSet results = statement.executeQuery("SELECT 1 FROM " + table + " WHERE " + column + " = '" + value + "' LIMIT 1");
            try {
                return results.next();
            } finally {
                results.close();
            }
        } finally {
            statement.close();
        }
    }

    private static int countForeignKeys(Connection connection) throws Exception {
        DatabaseMetaData metaData = connection.getMetaData();
        int count = 0;
        ResultSet tables = metaData.getTables(null, null, "%", new String[] {"TABLE"});
        try {
            while (tables.next()) {
                ResultSet keys = metaData.getImportedKeys(null, null, tables.getString("TABLE_NAME"));
                try {
                    while (keys.next()) {
                        count++;
                    }
                } finally {
                    keys.close();
                }
            }
        } finally {
            tables.close();
        }
        return count;
    }
}
