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

package com.openbravo.pos.sales.ticket;

import com.openbravo.pos.sales.JPanelTicket;
import com.openbravo.pos.sales.JProductAttEdit;
import com.openbravo.pos.sales.JProductLineEdit;
import com.openbravo.pos.sales.ReceiptSplit;
import com.openbravo.pos.customers.CustomerInfoExt;
import com.openbravo.pos.customers.DataLogicCustomers;
import com.openbravo.pos.customers.JCustomerFinder;
import com.openbravo.pos.forms.AppView;
import com.openbravo.pos.panels.JProductFinder;
import com.openbravo.pos.printer.TicketParser;
import com.openbravo.pos.sales.ticket.*;
import com.openbravo.pos.ticket.ProductInfoExt;
import com.openbravo.pos.ticket.TicketInfo;
import com.openbravo.pos.ticket.TicketLineInfo;
import com.openbravo.pos.util.AltEncrypter;
import com.openbravo.pos.util.JRPrinterAWT300;
import com.openbravo.pos.util.ReportUtils;
import java.awt.Toolkit;
import java.awt.event.ActionEvent;
import java.util.logging.Level;
import java.util.logging.Logger;
import javax.swing.JOptionPane;
import bsh.EvalError;
import bsh.Interpreter;

public class TicketEventHandler {

    private static final Logger logger = Logger.getLogger(JPanelTicket.class.getName());

    private final JPanelTicket host;

    public TicketEventHandler(JPanelTicket host) {
        this.host = host;
    }

    public void m_jEditLineActionPerformed(ActionEvent evt) {
        int i = host.getTicketLines().getSelectedIndex();
        if (i < 0) {
            Toolkit.getDefaultToolkit().beep();
        } else {
            try {
                TicketLineInfo newline = JProductLineEdit.showMessage(host, host.getApp(), host.getTicket().getLine(i));
                if (newline != null) {
                    host.paintTicketLine(i, newline);
                }
            } catch (com.openbravo.basic.BasicException e) {
                new com.openbravo.data.gui.MessageInf(e).show(host);
            }
        }
    }

    public void openProductSearch() {
        ProductInfoExt prod = JProductFinder.showMessage(host, host.getDlSales());
        if (prod != null) {
            host.buttonTransition(prod);
        }
    }

    public void btnCustomerActionPerformed(ActionEvent evt) {
        if (host.getListener() != null) {
            host.getListener().stop();
        }
        JCustomerFinder finder = JCustomerFinder.getCustomerFinder(host, host.getDlCustomers());
        finder.search(host.getTicket().getCustomer());
        finder.setVisible(true);

        try {
            if (finder.getSelectedCustomer() == null) {
                host.getTicket().setCustomer(null);
            } else {
                host.getTicket().setCustomer(host.getDlSales().loadCustomerExt(finder.getSelectedCustomer().getId()));
                if ("restaurant".equals(host.getApp().getProperties().getProperty("machine.ticketsbag"))) {
                    host.getRestDB().setCustomerNameInTableByTicketId(
                            host.getDlSales().loadCustomerExt(finder.getSelectedCustomer().getId()).toString(),
                            host.getTicket().getId());
                }
            }
        } catch (com.openbravo.basic.BasicException e) {
            com.openbravo.data.gui.MessageInf msg = new com.openbravo.data.gui.MessageInf(
                    com.openbravo.data.gui.MessageInf.SGN_WARNING,
                    com.openbravo.pos.forms.AppLocal.getIntString("message.cannotfindcustomer"), e);
            msg.show(host);
        }

        host.refreshTicket();
    }

    public void btnSplitActionPerformed(ActionEvent evt) {

        if (host.getTicket().getLinesCount() > 0) {
            ReceiptSplit splitdialog = ReceiptSplit.getDialog(host,
                    host.getDlSystem().getResourceAsXML("Ticket.Line"),
                    host.getDlSales(), host.getDlCustomers(), host.getTaxesLogic());

            TicketInfo ticket1 = host.getTicket().copyTicket();
            TicketInfo ticket2 = new TicketInfo();
            ticket2.setCustomer(host.getTicket().getCustomer());

            if (splitdialog.showDialog(ticket1, ticket2, host.getTicketExt())) {
                if (host.getPricingService().checkout(ticket2, host.getTicketExt())) {
                    host.setActiveTicket(ticket1, host.getTicketExt());
                }
            }
        }
    }

    public void btnGastroLoadActionPerformed(ActionEvent evt) {
        new com.openbravo.pos.integration.GastroPreAccountAction(host).actionPerformed(evt);
    }

    public void jEditAttributesActionPerformed(ActionEvent evt) {
        if (host.getListener() != null) {
            host.getListener().stop();
        }
        int i = host.getTicketLines().getSelectedIndex();
        if (i < 0) {
            Toolkit.getDefaultToolkit().beep();
        } else {
            try {
                TicketLineInfo line = host.getTicket().getLine(i);
                JProductAttEdit attedit = JProductAttEdit.getAttributesEditor(host, host.getApp().getSession());
                attedit.editAttributes(line.getProductAttSetId(), line.getProductAttSetInstId());
                attedit.setVisible(true);
                if (attedit.isOK()) {
                    line.setProductAttSetInstId(attedit.getAttributeSetInst());
                    line.setProductAttSetInstDesc(attedit.getAttributeSetInstDescription());
                    host.paintTicketLine(i, line);
                }
            } catch (com.openbravo.basic.BasicException ex) {
                com.openbravo.data.gui.MessageInf msg = new com.openbravo.data.gui.MessageInf(
                        com.openbravo.data.gui.MessageInf.SGN_WARNING,
                        com.openbravo.pos.forms.AppLocal.getIntString("message.cannotfindattributes"), ex);
                msg.show(host);
            }
        }
        if (host.getListener() != null) {
            host.getListener().restart();
        }
    }

    public void jButton1ActionPerformed(ActionEvent evt) {
        host.getApp().getAppUserView().showTask("com.openbravo.pos.customers.CustomersPanel");
    }

    public void jbtnMooringActionPerformed(ActionEvent evt) {
        if (host.getListener() != null) {
            host.getListener().stop();
        }
        com.openbravo.pos.sales.JMooringDetails mooring = com.openbravo.pos.sales.JMooringDetails.getMooringDetails(host, host.getApp().getSession());
        mooring.setVisible(true);
        if (mooring.isCreate()) {
            if ((mooring.getVesselDays() > 0) && ((mooring.getVesselSize() > 1))) {
                try {
                    ProductInfoExt vProduct = host.getDlSales().getProductInfoByCode("BFeesDay1");
                    vProduct.setName("Berth Fees 1st Day " + mooring.getVesselName());
                    host.getStateMachine().addTicketLine(vProduct, mooring.getVesselSize(), vProduct.getPriceSell());
                    if (mooring.getVesselDays() > 1) {
                        vProduct = host.getDlSales().getProductInfoByCode("BFeesDay2");
                        vProduct.setName("Additional Days " + (mooring.getVesselDays() - 1));
                        host.getStateMachine().addTicketLine(vProduct, mooring.getVesselSize() * (mooring.getVesselDays() - 1), vProduct.getPriceSell());
                    }
                    if (mooring.getVesselPower()) {
                        vProduct = host.getDlSales().getProductInfoByCode("PowerSupplied");
                        host.getStateMachine().addTicketLine(vProduct, mooring.getVesselDays(), vProduct.getPriceSell());
                    }
                } catch (com.openbravo.basic.BasicException e) {
                    logger.log(Level.WARNING, "Cannot add mooring fee lines to ticket", e);
                }
            }
        }
        host.refreshTicket();
    }

    public void j_btnKitchenPrtActionPerformed(ActionEvent evt) {
        String rScript = (host.getDlSystem().getResourceAsText("script.SendOrder"));

        Interpreter i = new Interpreter();
        try {
            i.set("ticket", host.getTicket());
            i.set("place", host.getTicketExt());
            i.set("user", host.getApp().getAppUserView().getUser());
            i.set("sales", host);
            i.set("pickupid", host.getTicket().getPickupId());
            Object result;
            result = i.eval(rScript);
        } catch (EvalError ex) {
            Logger.getLogger(JPanelTicket.class.getName()).log(Level.SEVERE, null, ex);
        }

        String autoLogoff = (host.getApp().getProperties().getProperty("till.autoLogoff"));
        if (autoLogoff != null) {
            if (autoLogoff.equals("true")) {
                ((com.openbravo.pos.forms.JRootApp) host.getApp()).closeAppView();
            }
        }
    }
}
