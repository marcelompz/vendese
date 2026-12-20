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
}
