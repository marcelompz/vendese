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
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.fail;
import org.junit.Test;

public class SequenceNameValidatorTest {

    private static final String[] VALID_SEQUENCES = {
        "PICKUP_NUMBER",
        "TICKETSNUM",
        "TICKETSNUM_REFUND",
        "TICKETSNUM_PAYMENT"
    };

    private static SessionDB[] engines() {
        return new SessionDB[]{
            new SessionDBSQLite(),
            new SessionDBMySQL(),
            new SessionDBPostgreSQL(),
            new SessionDBGeneric("Generic"),
            new SessionDBHSQLDB(),
            new SessionDBOracle()
        };
    }

    @Test
    public void acceptsKnownSequences() {
        for (String sequence : VALID_SEQUENCES) {
            SequenceNameValidator.validate(sequence);
            SequenceNameValidator.validate(sequence.toLowerCase());
        }
    }

    @Test
    public void rejectsUnknownAndInjectedNames() {
        String[] invalid = {
            null,
            "",
            "OTHER_SEQUENCE",
            "TICKETSNUM; DROP TABLE PRODUCTS",
            "TICKETSNUM'",
            " TICKETSNUM",
            "TICKETSNUM "
        };
        for (String sequence : invalid) {
            try {
                SequenceNameValidator.validate(sequence);
                fail("Debio rechazar: " + sequence);
            } catch (IllegalArgumentException expected) {
                // ok
            }
        }
    }

    @Test
    public void allEnginesRejectInvalidSequence() {
        String invalid = "TICKETSNUM; DROP TABLE PRODUCTS";
        for (SessionDB engine : engines()) {
            assertRejected(engine, invalid, false);
            assertRejected(engine, invalid, true);
        }
    }

    @Test
    public void allEnginesAcceptValidSequence() {
        for (SessionDB engine : engines()) {
            assertNotNull(engine.getSequenceSentence(null, "TICKETSNUM"));
            assertNotNull(engine.resetSequenceSentence(null, "PICKUP_NUMBER"));
        }
        assertEquals("SELECT setval('PICKUP_NUMBER', 1, true)",
                SessionDBPostgreSQL.resetSequenceSql("PICKUP_NUMBER"));
    }

    private static void assertRejected(SessionDB engine, String sequence, boolean reset) {
        try {
            if (reset) {
                engine.resetSequenceSentence(null, sequence);
            } else {
                engine.getSequenceSentence(null, sequence);
            }
            fail("El motor " + engine.getName() + " debio rechazar la secuencia: " + sequence);
        } catch (IllegalArgumentException expected) {
            // ok
        }
    }
}
