package com.openbravo.pos.sales.ticket;

import com.openbravo.pos.forms.AppView;
import com.openbravo.pos.sales.JPanelTicket;
import com.openbravo.pos.scripting.ScriptEngine;
import com.openbravo.pos.scripting.ScriptException;
import com.openbravo.pos.scripting.ScriptFactory;
import com.openbravo.pos.scripting.ScriptSecurity;
import com.openbravo.pos.util.AltEncrypter;
import com.openbravo.pos.ticket.TicketInfo;

public class ScriptObject {

    private final JPanelTicket panel;
    private final TicketInfo ticket;
    private final Object ticketext;
    private int selectedindex;

    public ScriptObject(JPanelTicket panel, TicketInfo ticket, Object ticketext) {
        this.panel = panel;
        this.ticket = ticket;
        this.ticketext = ticketext;
    }

    public double getInputValue() {
        if (panel.isNumberStatusInputValid() && panel.isNumberStatusPorZero()) {
            return panel.getInputValue();
        } else {
            return 0.0;
        }
    }

    public int getSelectedIndex() {
        return selectedindex;
    }

    public void setSelectedIndex(int i) {
        selectedindex = i;
    }

    public void printReport(String resourcefile) {
        panel.getTicketPrintService().printReport(resourcefile, ticket, ticketext);
    }

    public void printTicket(String sresourcename) {
        panel.getTicketPrintService().printTicket(sresourcename, ticket, ticketext);
    }

    public Object evalScript(String code, ScriptArg... args) throws ScriptException {
        ScriptEngine script = ScriptFactory.getScriptEngine(ScriptFactory.BEANSHELL);

        String sDBUser = panel.getApp().getProperties().getProperty("db.user");
        String sDBPassword = "<redacted>";
        if (Boolean.getBoolean(ScriptSecurity.EXPOSE_DB_PASSWORD_PROPERTY)) {
            String storedPassword = panel.getApp().getProperties().getProperty("db.password");
            if (sDBUser != null && storedPassword != null && storedPassword.startsWith("crypt:")) {
                AltEncrypter cypher = new AltEncrypter("cypherkey" + sDBUser);
                sDBPassword = cypher.decrypt(storedPassword.substring(6));
            } else {
                sDBPassword = storedPassword;
            }
        }
        script.put("hostname", panel.getApp().getProperties().getProperty("machine.hostname"));
        script.put("dbURL", panel.getApp().getProperties().getProperty("db.URL"));
        script.put("dbUser", sDBUser);
        script.put("dbPassword", sDBPassword);

        script.put("ticket", ticket);
        script.put("place", ticketext);
        script.put("taxes", panel.getTaxCollection());
        script.put("taxeslogic", panel.getTaxesLogic());
        script.put("user", panel.getApp().getAppUserView().getUser());
        script.put("sales", panel);
        script.put("taxesinc", panel.isTaxesIncluded());
        script.put("warranty", panel.isWarrantyPrint());
        script.put("pickupid", panel.getTicketPrintService().getPickupString(ticket));

        for (ScriptArg arg : args) {
            script.put(arg.getKey(), arg.getValue());
        }

        return script.eval(code);
    }
}
