package com.openbravo.pos.sales.ticket;

import com.openbravo.data.gui.MessageInf;
import com.openbravo.pos.forms.AppLocal;
import com.openbravo.pos.forms.AppView;
import com.openbravo.pos.forms.DataLogicSales;
import com.openbravo.pos.payment.JPaymentSelect;
import com.openbravo.pos.sales.JPanelTicket;
import com.openbravo.pos.sales.TaxesException;
import com.openbravo.pos.ticket.TaxInfo;
import com.openbravo.pos.ticket.TicketInfo;
import com.openbravo.pos.ticket.TicketWarranty;
import java.util.Date;

public class TicketPricingService {

    private final JPanelTicket panel;
    private final AppView app;
    private final DataLogicSales dlSales;
    private final TicketCheckoutFinalizer checkoutFinalizer;

    public TicketPricingService(JPanelTicket panel, AppView app, DataLogicSales dlSales) {
        this(panel, app, dlSales, new TicketCheckoutFinalizer(panel, app, dlSales));
    }

    TicketPricingService(JPanelTicket panel, AppView app, DataLogicSales dlSales,
            TicketCheckoutFinalizer checkoutFinalizer) {
        this.panel = panel;
        this.app = app;
        this.dlSales = dlSales;
        this.checkoutFinalizer = checkoutFinalizer;
    }

    public double includeTaxes(String tcid, double dValue) {
        if (panel.isTaxesIncluded()) {
            TaxInfo tax = panel.getTaxesLogic().getTaxInfo(tcid, panel.getTicket().getCustomer());
            double dTaxRate = tax == null ? 0.0 : tax.getRate();
            return dValue / (1.0 + dTaxRate);
        } else {
            return dValue;
        }
    }

    public double excludeTaxes(String tcid, double dValue) {
        TaxInfo tax = panel.getTaxesLogic().getTaxInfo(tcid, panel.getTicket().getCustomer());
        double dTaxRate = tax == null ? 0.0 : tax.getRate();
        return dValue / (1.0 + dTaxRate);
    }

    public double getInputValue() {
        try {
            return Double.parseDouble(panel.getPriceText());
        } catch (NumberFormatException e) {
            return 0.0;
        }
    }

    public double getPorValue() {
        try {
            return Double.parseDouble(panel.getPorText().substring(1));
        } catch (NumberFormatException | StringIndexOutOfBoundsException e) {
            return 1.0;
        }
    }

    public static String setTempjPrice(String jPrice) {
        jPrice = jPrice.replace(".", "");
        long tempL = Long.parseLong(jPrice);
        jPrice = Long.toString(tempL);
        while (jPrice.length() < 3) {
            jPrice = "0" + jPrice;
        }
        return (jPrice.length() <= 2) ? jPrice : (new StringBuffer(jPrice).insert(jPrice.length() - 2, ".").toString());
    }

    public boolean checkout(TicketInfo ticket, Object ticketext) {
        if (panel.getListener() != null) {
            panel.getListener().stop();
        }
        boolean resultok = false;
        if (app.getAppUserView().getUser().hasPermission("sales.Total")) {
            panel.setWarrantyPrint(TicketWarranty.containsWarranty(ticket));
            try {
                panel.getTaxesLogic().calculateTaxes(ticket);
                if (ticket.getTotal() >= 0.0) {
                    ticket.resetPayments();
                }
                if (panel.getTicketScriptRunner().executeEvent(ticket, ticketext, "ticket.total") == null) {
                    if (panel.getListener() != null) {
                        panel.getListener().stop();
                    }
                    panel.getTicketPrintService().printTicket("Printer.TicketTotal", ticket, ticketext);
                    JPaymentSelect paymentdialog = ticket.getTicketType() == TicketInfo.RECEIPT_NORMAL
                            ? panel.getPaymentDialogReceipt()
                            : panel.getPaymentDialogRefund();
                    paymentdialog.setPrintSelected("true".equals(panel.getJbtnconfig().getProperty("printselected", "true")));
                    paymentdialog.setTransactionID(ticket.getTransactionID());
                    if (paymentdialog.showDialog(ticket.getTotal(), ticket.getCustomer())) {
                        ticket.setPayments(paymentdialog.getSelectedPayments());
                        ticket.setUser(app.getAppUserView().getUser().getUserInfo());
                        ticket.setActiveCash(app.getActiveCashIndex());
                        ticket.setDate(new Date());
                        if (panel.getTicketScriptRunner().executeEvent(ticket, ticketext, "ticket.save") == null) {
                            resultok = finishCheckout(ticket, ticketext, paymentdialog.isPrintSelected());
                        }
                    }
                }
            } catch (TaxesException e) {
                MessageInf msg = new MessageInf(MessageInf.SGN_WARNING,
                        AppLocal.getIntString("message.cannotcalculatetaxes"));
                msg.show(panel);
                resultok = false;
            }
            if (panel.getTicket() != null) {
                panel.getTicket().resetTaxes();
                panel.getTicket().resetPayments();
            }
        }
        return resultok;
    }

    /** Finaliza una venta ya cobrada (guardado, evento close, impresión e invoice). */
    boolean finishCheckout(TicketInfo ticket, Object ticketext, boolean printSelected) {
        return checkoutFinalizer.completeTicket(ticket, ticketext, printSelected);
    }
}
