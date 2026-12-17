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

package com.openbravo.pos.ticket;

import java.util.Date;

/**
 * Informacion de una caja cerrada.
 */
public class ClosedCashInfo {

    private String m_sMoney;
    private String m_sHost;
    private int m_iHostSequence;
    private Date m_dDateStart;
    private Date m_dDateEnd;

    public ClosedCashInfo(String money, String host, int hostSequence, Date dateStart, Date dateEnd) {
        m_sMoney = money;
        m_sHost = host;
        m_iHostSequence = hostSequence;
        m_dDateStart = dateStart;
        m_dDateEnd = dateEnd;
    }

    public String getMoney() { return m_sMoney; }
    public String getHost() { return m_sHost; }
    public int getHostSequence() { return m_iHostSequence; }
    public Date getDateStart() { return m_dDateStart; }
    public Date getDateEnd() { return m_dDateEnd; }
}
