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
 * Removed product line data.
 */
public class RemovedProductLines implements SerializableRead {

    private String m_Name;
    private String m_TicketId;
    private String m_ProductName;
    private Double m_TotalUnits;

    /**
     *
     * @param dr
     * @throws BasicException
     */
    @Override
    public void readValues(DataRead dr) throws BasicException {
        m_Name = dr.getString(1);
        m_TicketId = dr.getString(2);
        m_ProductName = dr.getString(3);
        m_TotalUnits = dr.getDouble(4);
    }

    /**
     *
     * @return
     */
    public String printWorkerName() {
        return StringUtils.encodeXML(m_Name);
    }

    /**
     *
     * @return
     */
    public String printTicketId() {
        return StringUtils.encodeXML(m_TicketId);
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
    public String printTotalUnits() {
        return Formats.DOUBLE.formatValue(m_TotalUnits);
    }
}
