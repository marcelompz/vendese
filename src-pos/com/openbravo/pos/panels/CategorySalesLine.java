//    uniCenta oPOS  - Touch Friendly Point Of Sale
//    Copyright (c) 2009-2014 uniCenta & previous Openbravo POS works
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

import com.openbravo.basic.BasicException;
import com.openbravo.data.loader.DataRead;
import com.openbravo.data.loader.SerializableRead;
import com.openbravo.format.Formats;

/**
 * Product category sales line data.
 */
public class CategorySalesLine implements SerializableRead {

    private String m_CategoryName;
    private Double m_CategoryUnits;
    private Double m_CategorySum;

    /**
     *
     * @param dr
     * @throws BasicException
     */
    @Override
    public void readValues(DataRead dr) throws BasicException {
        m_CategoryName = dr.getString(1);
        m_CategoryUnits = dr.getDouble(2);
        m_CategorySum = dr.getDouble(3);
    }

    /**
     *
     * @return
     */
    public String printCategoryName() {
        return m_CategoryName;
    }

    /**
     *
     * @return
     */
    public String printCategoryUnits() {
        return Formats.DOUBLE.formatValue(m_CategoryUnits);
    }

    /**
     *
     * @return
     */
    public Double getCategoryUnits() {
        return m_CategoryUnits;
    }

    /**
     *
     * @return
     */
    public String printCategorySum() {
        return Formats.CURRENCY.formatValue(m_CategorySum);
    }

    /**
     *
     * @return
     */
    public Double getCategorySum() {
        return m_CategorySum;
    }
}
