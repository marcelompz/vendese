//    vendese - Touch Friendly Point Of Sale
//    Copyright (c) 2009-2027 @vendese
//
//    This file is part of vendese (fork of uniCenta oPOS).
//
//    vendese is free software: you can redistribute it and/or modify
//    it under the terms of the GNU General Public License as published by
//    the Free Software Foundation, either version 3 of the License, or
//    (at your option) any later version.
//
//    vendese is distributed in the hope that it will be useful,
//    but WITHOUT ANY WARRANTY; without even the implied warranty of
//    MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
//    GNU General Public License for more details.
//
//    You should have received a copy of the GNU General Public License
//    along with vendese.  If not, see <http://www.gnu.org/licenses/>.

package com.openbravo.pos;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import java.util.Date;
import org.junit.Test;

import com.openbravo.pos.forms.CashOpeningDecision;
import com.openbravo.pos.forms.CashOpeningService;

/**
 * Pruebas de la decision de apertura de caja en modo estricto (PLAN-APERTURA-CAJA).
 * Pruebas puras de logica, sin dependencia de Swing ni de base de datos.
 */
public class CashOpeningServiceTest {

    @Test
    public void nonStrictModeReturnsFalse() {
        CashOpeningDecision d = CashOpeningService.decide(null, null, null);
        assertFalse(d.openRequired);
        assertEquals(0.0, d.suggestedBalance, 0.0001);
    }

    @Test
    public void strictModePropertyFalseReturnsFalse() {
        CashOpeningDecision d = CashOpeningService.decide("false", null, null);
        assertFalse(d.openRequired);
    }

    @Test
    public void strictModeWithOpenCashReturnsFalse() {
        CashOpeningDecision d = CashOpeningService.decide("true", new java.util.Date(), null);
        assertFalse(d.openRequired);
    }

    @Test
    public void strictModeWithPendingCashReturnsTrueAndSuggested() {
        CashOpeningDecision d = CashOpeningService.decide("true", null, 150.0);
        assertTrue(d.openRequired);
        assertEquals(150.0, d.suggestedBalance, 0.0001);
    }

    @Test
    public void strictModeWithPendingCashNoHistorySuggestsZero() {
        CashOpeningDecision d = CashOpeningService.decide("true", null, null);
        assertTrue(d.openRequired);
        assertEquals(0.0, d.suggestedBalance, 0.0001);
    }

    @Test
    public void decisionObjectIsNotNull() {
        CashOpeningDecision d = CashOpeningService.decide("true", null, null);
        assertNotNull(d);
        assertTrue(d.openRequired);
    }
}
