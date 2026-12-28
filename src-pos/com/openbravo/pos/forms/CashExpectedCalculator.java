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

package com.openbravo.pos.forms;

/**
 * Calculadora de saldo esperado de caja (PLAN-APERTURA-CAJA).
 * Suma solo movimientos de efectivo: apertura, ventas efectivo, cashin,
 * cashout y cashrefund (con signo). Tarjetas/cheques no entran.
 */
public class CashExpectedCalculator {

    public static double calculateExpected(double openingBalance,
                                           double cashSales,
                                           double cashIns,
                                           double cashOuts,
                                           double cashRefunds) {
        return openingBalance + cashSales + cashIns - cashOuts - cashRefunds;
    }

    public static double difference(double countedBalance, double expected) {
        return countedBalance - expected;
    }

    public static boolean exceedsThreshold(double difference, double threshold) {
        return Math.abs(difference) > threshold;
    }
}
