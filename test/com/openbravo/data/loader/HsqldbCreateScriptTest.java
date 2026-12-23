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
import java.sql.ResultSet;
import java.util.List;
import org.junit.Test;

/**
 * Ejecuta el script de creacion de HSQLDB sobre una base en memoria para
 * verificar que es sintacticamente valido y que las claves foraneas anadidas al
 * final se aplican correctamente.
 */
public class HsqldbCreateScriptTest {

    @Test
    public void createScriptRunsOnInMemoryDatabase() throws Exception {
        Class.forName("org.hsqldb.jdbc.JDBCDriver");
        Session session = new Session("jdbc:hsqldb:mem:create_script_test", "SA", "");
        try {
            BatchSentenceResource batch = new BatchSentenceResource(
                    session, "/com/openbravo/pos/scripts/HSQLDB-create.sql");
            batch.putParameter("APP_ID", "vendese");
            batch.putParameter("APP_NAME", "vendese");
            batch.putParameter("APP_VERSION", "test");
            List errors = batch.list();
            assertTrue("Errores al ejecutar HSQLDB-create.sql: " + errors, errors.isEmpty());
            assertEquals(51, countForeignKeys(session.getConnection()));
        } finally {
            session.close();
        }
    }

    private static int countForeignKeys(Connection connection) throws Exception {
        DatabaseMetaData metaData = connection.getMetaData();
        int count = 0;
        ResultSet tables = metaData.getTables(null, "PUBLIC", "%", new String[] {"TABLE"});
        try {
            while (tables.next()) {
                ResultSet keys = metaData.getImportedKeys(null, "PUBLIC", tables.getString("TABLE_NAME"));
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
