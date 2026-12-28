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
 * Resultado de la decisión de apertura de caja en modo estricto (PLAN-APERTURA-CAJA).
 */
public class CashOpeningDecision {
    public final boolean openRequired;
    public final double suggestedBalance;

    public CashOpeningDecision(boolean openRequired, double suggestedBalance) {
        this.openRequired = openRequired;
        this.suggestedBalance = suggestedBalance;
    }
}
