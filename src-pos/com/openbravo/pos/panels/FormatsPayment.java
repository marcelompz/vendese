//    uniCenta oPOS  - Touch Friendly Point Of Sale
//    Copyright (c) 2009-2014 uniCenta
//    http://www.unicenta.com
//
//    This file is part of uniCenta oPOS
//
//    uniCenta oPOS is free software: you can redistribute it and/or modify
//    it under the terms of the GNU General Public License as published by
//    the Free Software Foundation, either version 3 of the License, or
//    (at your option) any later version.
//
//   uniCenta oPOS is distributed in the hope that it will be useful,
//    but WITHOUT ANY WARRANTY; without even the implied warranty of
//    MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
//    GNU General Public License for more details.
//
//    You should have received a copy of the GNU General Public License
//    along with uniCenta oPOS.  If not, see <http://www.gnu.org/licenses/>.

package com.openbravo.pos.panels;

import com.openbravo.format.Formats;
import com.openbravo.pos.forms.AppLocal;
import java.text.ParseException;
import javax.swing.SwingConstants;

/**
 * Format renderer for payment types in the close money panel.
 */
public class FormatsPayment extends Formats {

    @Override
    protected String formatValueInt(Object value) {
        return AppLocal.getIntString("transpayment." + (String) value);
    }

    @Override
    protected Object parseValueInt(String value) throws ParseException {
        return value;
    }

    @Override
    public int getAlignment() {
        return SwingConstants.LEFT;
    }
}
