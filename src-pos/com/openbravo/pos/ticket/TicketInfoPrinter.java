//    uniCenta oPOS  - Touch Friendly Point Of Sale
//    Copyright (c) 2009-2014 uniCenta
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

import com.openbravo.pos.forms.AppConfig;
import com.openbravo.pos.forms.AppLocal;
import com.openbravo.format.Formats;
import com.openbravo.pos.util.StringUtils;
import java.io.File;

/**
 * Formatting helpers for rendering TicketInfo data for printing and display.
 * Keeps presentation logic out of the data model class.
 */
public final class TicketInfoPrinter {

    private static String receiptSize;
    private static String receiptPrefix;
    private static boolean configLoaded;

    private TicketInfoPrinter() {
    }

    private static void ensureConfigLoaded() {
        if (configLoaded) {
            return;
        }
        AppConfig m_config = new AppConfig(new File(System.getProperty("user.home"), AppLocal.APP_ID + ".properties"));
        m_config.load();
        receiptSize = m_config.getProperty("till.receiptsize");
        receiptPrefix = m_config.getProperty("till.receiptprefix");
        configLoaded = true;
    }

    public static String printId(TicketInfo ticket) {
        if (ticket.getTicketId() <= 0) {
            return "";
        }

        ensureConfigLoaded();
        String receiptSize = TicketInfoPrinter.receiptSize;
        String receiptPrefix = TicketInfoPrinter.receiptPrefix;

        String tmpTicketId = Integer.toString(ticket.getTicketId());
        if (receiptSize == null || (Integer.parseInt(receiptSize) <= tmpTicketId.length())) {
            if (receiptPrefix != null) {
                tmpTicketId = receiptPrefix + tmpTicketId;
            }
            return tmpTicketId;
        }
        while (tmpTicketId.length() < Integer.parseInt(receiptSize)) {
            tmpTicketId = "0" + tmpTicketId;
        }
        if (receiptPrefix != null) {
            tmpTicketId = receiptPrefix + tmpTicketId;
        }
        return tmpTicketId;
    }

    public static String printDate(TicketInfo ticket) {
        return Formats.TIMESTAMP.formatValue(ticket.getDate());
    }

    public static String printUser(TicketInfo ticket) {
        return ticket.getUser() == null ? "" : ticket.getUser().getName();
    }

    public static String printHost(TicketInfo ticket) {
        return StringUtils.encodeXML(ticket.getHost());
    }

    public static String printCustomer(TicketInfo ticket) {
        return ticket.getCustomer() == null ? "" : ticket.getCustomer().getName();
    }

    public static String printArticlesCount(TicketInfo ticket) {
        return Formats.DOUBLE.formatValue(ticket.getArticlesCount());
    }

    public static String printSubTotal(TicketInfo ticket) {
        return Formats.CURRENCY.formatValue(ticket.getSubTotal());
    }

    public static String printTax(TicketInfo ticket) {
        return Formats.CURRENCY.formatValue(ticket.getTax());
    }

    public static String printTotal(TicketInfo ticket) {
        return Formats.CURRENCY.formatValue(ticket.getTotal());
    }

    public static String printTotalPaid(TicketInfo ticket) {
        return Formats.CURRENCY.formatValue(ticket.getTotalPaid());
    }

    public static String printTendered(TicketInfo ticket) {
        return Formats.CURRENCY.formatValue(ticket.getTendered());
    }

    public static String voucherReturned(TicketInfo ticket) {
        return Formats.CURRENCY.formatValue(ticket.getTotalPaid() - ticket.getTotal());
    }
}
