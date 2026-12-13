package com.openbravo.pos.sales.ticket;

import com.openbravo.pos.forms.AppView;
import com.openbravo.pos.forms.DataLogicSales;
import com.openbravo.pos.sales.JPanelTicket;

public class TicketScriptRunner {

    private final JPanelTicket panel;
    private final AppView app;
    private final DataLogicSales dlSales;

    public TicketScriptRunner(JPanelTicket panel, AppView app, DataLogicSales dlSales) {
        this.panel = panel;
        this.app = app;
        this.dlSales = dlSales;
    }
}
