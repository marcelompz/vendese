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
import static org.junit.Assert.assertTrue;
import org.junit.Test;

import com.openbravo.pos.forms.CashExpectedCalculator;

/**
 * Pruebas del calculador de saldo esperado de caja (PLAN-APERTURA-CAJA).
 */
public class CashExpectedTest {

    @Test
    public void onlyOpeningExpectedEqualsOpening() {
        double expected = CashExpectedCalculator.calculateExpected(100.0, 0.0, 0.0, 0.0, 0.0);
        assertEquals(100.0, expected, 0.0001);
    }

    @Test
    public void openingPlusCashSalesAddsUp() {
        double expected = CashExpectedCalculator.calculateExpected(100.0, 50.0, 0.0, 0.0, 0.0);
        assertEquals(150.0, expected, 0.0001);
    }

    @Test
    public void cardSaleDoesNotAdd() {
        // Venta con tarjeta no suma al esperado de efectivo
        double expected = CashExpectedCalculator.calculateExpected(100.0, 0.0, 0.0, 0.0, 0.0);
        assertEquals(100.0, expected, 0.0001);
    }

    @Test
    public void cashinAddsCashoutSubtracts() {
        double expected = CashExpectedCalculator.calculateExpected(100.0, 0.0, 30.0, 20.0, 0.0);
        assertEquals(110.0, expected, 0.0001);
    }

    @Test
    public void cashrefundSubtracts() {
        double expected = CashExpectedCalculator.calculateExpected(100.0, 0.0, 0.0, 0.0, 10.0);
        assertEquals(90.0, expected, 0.0001);
    }

    @Test
    public void fullFormula() {
        // 100 apertura + 200 ventas efectivo + 50 cashin - 30 cashout - 10 cashrefund
        double expected = CashExpectedCalculator.calculateExpected(100.0, 200.0, 50.0, 30.0, 10.0);
        assertEquals(310.0, expected, 0.0001);
    }

    @Test
    public void differencePositiveWhenCountedMoreThanExpected() {
        double diff = CashExpectedCalculator.difference(350.0, 310.0);
        assertEquals(40.0, diff, 0.0001);
    }

    @Test
    public void differenceNegativeWhenCountedLessThanExpected() {
        double diff = CashExpectedCalculator.difference(250.0, 310.0);
        assertEquals(-60.0, diff, 0.0001);
    }

    @Test
    public void exceedsThresholdTrue() {
        assertTrue(CashExpectedCalculator.exceedsThreshold(40.0, 10.0));
    }

    @Test
    public void exceedsThresholdFalse() {
        assertTrue(!CashExpectedCalculator.exceedsThreshold(5.0, 10.0));
    }
}
