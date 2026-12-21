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
import java.io.File;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.Timestamp;
import org.junit.Test;

public class SessionDBSQLiteTest {

    @Test
    public void trueLiteralIsOne() {
        SessionDBSQLite db = new SessionDBSQLite();
        assertEquals("1", db.TRUE());
    }

    @Test
    public void falseLiteralIsZero() {
        SessionDBSQLite db = new SessionDBSQLite();
        assertEquals("0", db.FALSE());
    }

    @Test
    public void nameIsSQLite() {
        SessionDBSQLite db = new SessionDBSQLite();
        assertEquals("SQLite", db.getName());
    }

    @Test
    public void integerNullIsCast() {
        SessionDBSQLite db = new SessionDBSQLite();
        assertEquals("CAST(NULL AS INTEGER)", db.INTEGER_NULL());
    }

    @Test
    public void charNullIsCast() {
        SessionDBSQLite db = new SessionDBSQLite();
        assertEquals("CAST(NULL AS TEXT)", db.CHAR_NULL());
    }

    @Test
    public void connectionAppliesPragmasAndDateRoundTrip() throws Exception {
        Class.forName("org.sqlite.JDBC");
        File file = File.createTempFile("vendese-sqlite-pragmas-", ".db");
        file.delete();
        Session session = new Session("jdbc:sqlite:" + file.getAbsolutePath(), "", "");
        try {
            Connection c = session.getConnection();
            assertEquals(1, SQLiteTestSupport.queryInt(c, "PRAGMA foreign_keys"));
            assertEquals(5000, SQLiteTestSupport.queryInt(c, "PRAGMA busy_timeout"));
            assertEquals(1, SQLiteTestSupport.queryInt(c, "PRAGMA synchronous"));
            assertEquals("wal", SQLiteTestSupport.queryString(c, "PRAGMA journal_mode")
                    .toLowerCase());
            Timestamp ts = new Timestamp(1700000000123L);
            PreparedStatement ps = c.prepareStatement("SELECT ?");
            try {
                ps.setTimestamp(1, ts);
                ResultSet rs = ps.executeQuery();
                try {
                    rs.next();
                    Timestamp out = rs.getTimestamp(1);
                    assertNotNull(out);
                    assertEquals(ts.getTime(), out.getTime());
                } finally {
                    rs.close();
                }
            } finally {
                ps.close();
            }
        } finally {
            session.close();
            file.delete();
        }
    }

    @Test
    public void sequencesIncrementAndReset() throws Exception {
        Class.forName("org.sqlite.JDBC");
        File file = File.createTempFile("vendese-sqlite-seq-", ".db");
        file.delete();
        Session session = new Session("jdbc:sqlite:" + file.getAbsolutePath(), "", "");
        try {
            SQLiteTestSupport.executeResource(session,
                    "/com/openbravo/pos/scripts/SQLite-create.sql", "test");
            SessionDBSQLite db = (SessionDBSQLite) session.DB;
            assertEquals(Integer.valueOf(2),
                    db.getSequenceSentence(session, "TICKETSNUM").find());
            assertEquals(Integer.valueOf(3),
                    db.getSequenceSentence(session, "TICKETSNUM").find());
            assertEquals(Integer.valueOf(1),
                    db.resetSequenceSentence(session, "TICKETSNUM").find());
            assertEquals(Integer.valueOf(2),
                    db.getSequenceSentence(session, "TICKETSNUM").find());
            assertEquals(Integer.valueOf(1),
                    db.resetSequenceSentence(session, "PICKUP_NUMBER").find());
        } finally {
            session.close();
            file.delete();
        }
    }

    @Test
    public void dialectSqlDoesNotUseUnsupportedConstructs() throws Exception {
        String[] files = {
            "src-pos/com/openbravo/pos/forms/datalogic/DataLogicCash.java",
            "src-pos/com/openbravo/pos/forms/datalogic/DataLogicCatalog.java",
            "src-pos/com/openbravo/pos/panels/JPanelCloseMoney.java"
        };
        for (String file : files) {
            String source = SQLiteTestSupport.readFile(new File(file));
            assertFalse(file + " conserva = ANY", source.contains("= ANY"));
            assertFalse(file + " conserva {fn", source.contains("{fn"));
        }
    }
}
