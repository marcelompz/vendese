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
import com.openbravo.pos.util.StringUtils;

/**
 * Product sales line data.
 */
public class ProductSalesLine implements SerializableRead {

    private String m_ProductName;
    private Double m_ProductUnits;
    private Double m_ProductPrice;
    private Double m_TaxRate;
    private Double m_ProductPriceTax;
    private Double m_ProductPriceNet;

    /**
     *
     * @param dr
     * @throws BasicException
     */
    @Override
    public void readValues(DataRead dr) throws BasicException {
        m_ProductName = dr.getString(1);
        m_ProductUnits = dr.getDouble(2);
        m_ProductPrice = dr.getDouble(3);
        m_TaxRate = dr.getDouble(4);

        m_ProductPriceTax = m_ProductPrice + m_ProductPrice * m_TaxRate;
        m_ProductPriceNet = m_ProductPrice * m_TaxRate;
    }

    /**
     *
     * @return
     */
    public String printProductName() {
        return StringUtils.encodeXML(m_ProductName);
    }

    /**
     *
     * @return
     */
    public String printProductUnits() {
        return Formats.DOUBLE.formatValue(m_ProductUnits);
    }

    /**
     *
     * @return
     */
    public Double getProductUnits() {
        return m_ProductUnits;
    }

    /**
     *
     * @return
     */
    public String printProductPrice() {
        return Formats.CURRENCY.formatValue(m_ProductPrice);
    }

    /**
     *
     * @return
     */
    public Double getProductPrice() {
        return m_ProductPrice;
    }

    /**
     *
     * @return
     */
    public String printTaxRate() {
        return Formats.PERCENT.formatValue(m_TaxRate);
    }

    /**
     *
     * @return
     */
    public Double getTaxRate() {
        return m_TaxRate;
    }

    /**
     *
     * @return
     */
    public String printProductPriceTax() {
        return Formats.CURRENCY.formatValue(m_ProductPriceTax);
    }

    /**
     *
     * @return
     */
    public String printProductSubValue() {
        return Formats.CURRENCY.formatValue(m_ProductPriceTax * m_ProductUnits);
    }

    /**
     * JG 4 Jun 2014
     * @return
     */
    public String printProductPriceNet() {
        return Formats.CURRENCY.formatValue(m_ProductPrice * m_ProductUnits);
    }
}
