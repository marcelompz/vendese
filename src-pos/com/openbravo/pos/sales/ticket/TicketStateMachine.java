package com.openbravo.pos.sales.ticket;

import com.openbravo.pos.forms.AppView;
import com.openbravo.pos.forms.DataLogicSales;
import com.openbravo.pos.sales.JPanelTicket;

public class TicketStateMachine {

    private final JPanelTicket panel;
    private final AppView app;
    private final DataLogicSales dlSales;

    public TicketStateMachine(JPanelTicket panel, AppView app, DataLogicSales dlSales) {
        this.panel = panel;
        this.app = app;
        this.dlSales = dlSales;
    }

    public JPanelTicket getPanel() {
        return panel;
    }

    public AppView getApp() {
        return app;
    }

    public DataLogicSales getDlSales() {
        return dlSales;
    }
}
