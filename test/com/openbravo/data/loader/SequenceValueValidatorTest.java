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
import static org.junit.Assert.fail;
import org.junit.Test;

public class SequenceValueValidatorTest {

    @Test
    public void acceptsDecimalValues() {
        assertEquals(0L, SequenceValueValidator.parse("0"));
        assertEquals(1L, SequenceValueValidator.parse("1"));
        assertEquals(42L, SequenceValueValidator.parse(" 42 "));
        assertEquals(2147483647L, SequenceValueValidator.parse("2147483647"));
    }

    @Test
    public void rejectsNonDecimalValues() {
        String[] invalid = {
            null,
            "",
            "   ",
            "-1",
            "+1",
            "1.5",
            "1e3",
            "1; DROP TABLE TICKETSNUM",
            "1 OR 1=1",
            "abc",
            "999999999999999999999999999999"
        };
        for (String value : invalid) {
            try {
                SequenceValueValidator.parse(value);
                fail("Debio rechazar el valor: " + value);
            } catch (IllegalArgumentException expected) {
                // ok
            }
        }
    }
}
