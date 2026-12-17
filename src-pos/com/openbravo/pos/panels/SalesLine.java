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
 * Sales tax line data.
 */
public class SalesLine implements SerializableRead {

    private String m_SalesTaxName;
    private Double m_SalesTaxes;
    private Double m_SalesTaxNet;
    private Double m_SalesTaxGross;

    /**
     *
     * @param dr
     * @throws BasicException
     */
    @Override
    public void readValues(DataRead dr) throws BasicException {
        m_SalesTaxName = dr.getString(1);
        m_SalesTaxes = dr.getDouble(2);
        m_SalesTaxNet = dr.getDouble(3);
        m_SalesTaxGross = dr.getDouble(4);
    }

    /**
     *
     * @return
     */
    public String printTaxName() {
        return m_SalesTaxName;
    }

    /**
     *
     * @return
     */
    public String printTaxes() {
        return Formats.CURRENCY.formatValue(m_SalesTaxes);
    }

    /**
     * JG June 2014
     * @return
     */
    public String printTaxNet() {
        return Formats.CURRENCY.formatValue(m_SalesTaxNet);
    }

    /**
     * JG June 2014
     * @return
     */
    public String printTaxGross() {
        return Formats.CURRENCY.formatValue(m_SalesTaxes + m_SalesTaxNet);
    }

    /**
     *
     * @return
     */
    public String getTaxName() {
        return m_SalesTaxName;
    }

    /**
     *
     * @return
     */
    public Double getTaxes() {
        return m_SalesTaxes;
    }

    /**
     * JG June 2014
     * @return
     */
    public Double getTaxNet() {
        return m_SalesTaxNet;
    }

    /**
     * JG June 2014
     * @return
     */
    public Double getTaxGross() {
        return m_SalesTaxGross;
    }
}
