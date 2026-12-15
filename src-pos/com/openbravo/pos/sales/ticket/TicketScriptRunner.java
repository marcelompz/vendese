package com.openbravo.pos.sales.ticket;

import com.openbravo.pos.forms.AppView;
import com.openbravo.pos.forms.DataLogicSales;
import com.openbravo.pos.sales.JPanelTicket;
import com.openbravo.pos.ticket.TicketInfo;
import com.openbravo.pos.scripting.ScriptEngine;
import com.openbravo.pos.scripting.ScriptException;
import com.openbravo.pos.scripting.ScriptFactory;
import com.openbravo.pos.scripting.ScriptSecurity;
import com.openbravo.pos.util.AltEncrypter;
import com.openbravo.data.gui.MessageInf;
import com.openbravo.pos.forms.AppLocal;

public class TicketScriptRunner {

    private final JPanelTicket panel;
    private final AppView app;
    private final DataLogicSales dlSales;

    public TicketScriptRunner(JPanelTicket panel, AppView app, DataLogicSales dlSales) {
        this.panel = panel;
        this.app = app;
        this.dlSales = dlSales;
    }

    public Object evalScript(ScriptObject scr, String resource, ScriptArg... args) {
        try {
            scr.setSelectedIndex(panel.getTicketLines().getSelectedIndex());
            String code = ScriptSecurity.resolve(resource, panel.getDlSystem().getResourceAsXML(resource), null);
            if (code == null) {
                MessageInf msg = new MessageInf(MessageInf.SGN_WARNING, AppLocal.getIntString("message.cannotexecute"));
                msg.show(panel);
                return msg;
            }
            return scr.evalScript(code, args);
        } catch (ScriptException e) {
            MessageInf msg = new MessageInf(MessageInf.SGN_WARNING, AppLocal.getIntString("message.cannotexecute"), e);
            msg.show(panel);
            return msg;
        }
    }

    public void evalScriptAndRefresh(String resource, ScriptArg... args) {
        if (resource == null) {
            MessageInf msg = new MessageInf(MessageInf.SGN_WARNING, AppLocal.getIntString("message.cannotexecute"));
            msg.show(panel);
        } else {
            ScriptObject scr = new ScriptObject(panel, panel.getTicket(), panel.getTicketExt());
            scr.setSelectedIndex(panel.getTicketLines().getSelectedIndex());
            evalScript(scr, resource, args);
            panel.refreshTicket();
            panel.setSelectedIndex(scr.getSelectedIndex());
        }
    }

    public Object executeEventAndRefresh(String eventkey, ScriptArg... args) {
        String resource = panel.getJbtnconfig().getEvent(eventkey);
        if (resource == null) {
            return null;
        } else {
            ScriptObject scr = new ScriptObject(panel, panel.getTicket(), panel.getTicketExt());
            scr.setSelectedIndex(panel.getTicketLines().getSelectedIndex());
            Object result = evalScript(scr, resource, args);
            panel.refreshTicket();
            panel.setSelectedIndex(scr.getSelectedIndex());
            return result;
        }
    }

    public Object executeEvent(TicketInfo ticket, Object ticketext, String eventkey, ScriptArg... args) {
        String resource = panel.getJbtnconfig().getEvent(eventkey);
        if (resource == null) {
            return null;
        } else {
            ScriptObject scr = new ScriptObject(panel, ticket, ticketext);
            return evalScript(scr, resource, args);
        }
    }
}
