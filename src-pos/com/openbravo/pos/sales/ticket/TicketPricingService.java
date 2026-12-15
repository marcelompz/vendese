package com.openbravo.pos.sales.ticket;

import com.openbravo.pos.forms.AppView;
import com.openbravo.pos.forms.DataLogicSales;
import com.openbravo.pos.sales.JPanelTicket;
import com.openbravo.pos.ticket.TaxInfo;
import com.openbravo.pos.ticket.TicketInfo;

public class TicketPricingService {

    private final JPanelTicket panel;
    private final AppView app;
    private final DataLogicSales dlSales;

    public TicketPricingService(JPanelTicket panel, AppView app, DataLogicSales dlSales) {
        this.panel = panel;
        this.app = app;
        this.dlSales = dlSales;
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
}
