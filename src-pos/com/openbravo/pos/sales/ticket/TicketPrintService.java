package com.openbravo.pos.sales.ticket;

import com.openbravo.basic.BasicException;
import com.openbravo.data.gui.MessageInf;
import com.openbravo.pos.forms.AppView;
import com.openbravo.pos.forms.DataLogicSales;
import com.openbravo.pos.sales.JPanelTicket;
import com.openbravo.pos.ticket.TicketInfo;
import com.openbravo.pos.ticket.TicketLineInfo;
import com.openbravo.pos.util.JRPrinterAWT300;
import com.openbravo.pos.util.ReportUtils;
import java.io.IOException;
import java.io.StringReader;
import java.util.HashMap;
import java.util.Map;
import javax.print.PrintService;
import javax.swing.JDialog;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.SwingUtilities;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.NodeList;
import org.xml.sax.InputSource;
import net.sf.jasperreports.engine.JRException;
import net.sf.jasperreports.engine.JasperPrint;
import net.sf.jasperreports.engine.JasperReport;
import net.sf.jasperreports.engine.data.JRMapArrayDataSource;
import net.sf.jasperreports.engine.xml.JRXmlLoader;

public class TicketPrintService {

    private final JPanelTicket panel;
    private final AppView app;
    private final DataLogicSales dlSales;

    public TicketPrintService(JPanelTicket panel, AppView app, DataLogicSales dlSales) {
        this.panel = panel;
        this.app = app;
        this.dlSales = dlSales;
    }

    public String getPickupString(TicketInfo pTicket) {
        if (pTicket == null) {
            return "0";
        }
        String tmpPickupId = Integer.toString(pTicket.getPickupId());
        String pickupSize = panel.getApp().getProperties().getProperty("till.pickupsize");
        if (pickupSize != null && (Integer.parseInt(pickupSize) >= tmpPickupId.length())) {
            while (tmpPickupId.length() < Integer.parseInt(pickupSize)) {
                tmpPickupId = "0" + tmpPickupId;
            }
        }
        return tmpPickupId;
    }

    public void printTicket(String sresourcename, TicketInfo ticket, Object ticketext) {
        String sresource = panel.getDlSystem().getResourceAsXML(sresourcename);
        if (sresource == null) {
            com.openbravo.pos.util.GlobalClickLogger.logAction("printTicket: template MISSING: " + sresourcename);
            MessageInf msg = new MessageInf(MessageInf.SGN_WARNING, com.openbravo.pos.forms.AppLocal.getIntString("message.cannotprintticket"));
            msg.show(panel);
        } else {
            com.openbravo.pos.util.GlobalClickLogger.logAction("printTicket: template OK: " + sresourcename + " (ticketId=" + ticket.getTicketId() + ")");
            if (ticket.getPickupId() == 0) {
                try {
                    ticket.setPickupId(dlSales.getNextPickupIndex());
                } catch (BasicException e) {
                    ticket.setPickupId(0);
                }
            }
            try {
                com.openbravo.pos.scripting.ScriptEngine script = com.openbravo.pos.scripting.ScriptFactory.getScriptEngine(com.openbravo.pos.scripting.ScriptFactory.VELOCITY);
                if (Boolean.parseBoolean(panel.getApp().getProperties().getProperty("receipt.newlayout"))) {
                    script.put("taxes", ticket.getTaxLines());
                } else {
                    script.put("taxes", panel.getTaxCollection());
                }
                script.put("taxeslogic", panel.getTaxesLogic());
                script.put("ticket", ticket);
                script.put("place", ticketext);
                script.put("warranty", panel.isWarrantyPrint());
                script.put("pickupid", getPickupString(ticket));
                panel.refreshTicket();
                final String rendered = script.eval(sresource).toString();
                com.openbravo.pos.util.GlobalClickLogger.logAction("printTicket: rendering ok, printers=" + panel.getApp().getDeviceTicket().getDevicePrinterAll().size());
                if (panel.getApp().getDeviceTicket().getDevicePrinterAll().isEmpty()) {
                    com.openbravo.pos.util.GlobalClickLogger.logAction("printTicket: NO printers configured -> showing preview");
                    try {
                        showPreview("Vista previa del ticket", renderTicketToText(rendered));
                    } catch (Exception e) {
                        com.openbravo.pos.util.GlobalClickLogger.logAction("printTicket: preview error: " + e);
                    }
                }
                panel.getTicketParser().printTicket(rendered, ticket);
            } catch (Exception e) {
                com.openbravo.pos.util.GlobalClickLogger.logAction("printTicket FAILED: " + sresourcename + " : " + e);
                MessageInf msg = new MessageInf(MessageInf.SGN_WARNING, com.openbravo.pos.forms.AppLocal.getIntString("message.cannotprintticket"), e);
                msg.show(panel);
            }
        }
    }

    public void printReport(String resourcefile, TicketInfo ticket, Object ticketext) {
        try {
            JasperReport jr = com.openbravo.pos.reports.JasperReportLoader.load(getClass(), resourcefile);
            Map reportparams = new HashMap();
            try {
                reportparams.put("REPORT_RESOURCE_BUNDLE", java.util.ResourceBundle.getBundle(resourcefile + ".properties"));
            } catch (java.util.MissingResourceException e) {
            }
            reportparams.put("TAXESLOGIC", panel.getTaxesLogic());
            Map reportfields = new HashMap();
            reportfields.put("TICKET", ticket);
            reportfields.put("PLACE", ticketext);
            JasperPrint jp = net.sf.jasperreports.engine.JasperFillManager.fillReport(jr, reportparams, new JRMapArrayDataSource(new Object[] { reportfields }));
            PrintService service = ReportUtils.getPrintService(panel.getApp().getProperties().getProperty("machine.printername"));
            JRPrinterAWT300.printPages(jp, 0, jp.getPages().size() - 1, service);
        } catch (JRException | IOException | ClassNotFoundException e) {
            MessageInf msg = new MessageInf(MessageInf.SGN_WARNING, com.openbravo.pos.forms.AppLocal.getIntString("message.cannotloadreport"), e);
            msg.show(panel);
        }
    }

    public void visorTicketLine(TicketLineInfo oLine) {
        if (oLine == null) {
            panel.getApp().getDeviceTicket().getDeviceDisplay().clearVisor();
        } else {
            try {
                com.openbravo.pos.scripting.ScriptEngine script = com.openbravo.pos.scripting.ScriptFactory.getScriptEngine(com.openbravo.pos.scripting.ScriptFactory.VELOCITY);
                script.put("ticketline", oLine);
                panel.getTicketParser().printTicket(script.eval(panel.getDlSystem().getResourceAsXML("Printer.TicketLine")).toString());
            } catch (Exception e) {
                MessageInf msg = new MessageInf(MessageInf.SGN_WARNING, com.openbravo.pos.forms.AppLocal.getIntString("message.cannotprintline"), e);
                msg.show(panel);
            }
        }
    }

    public void printPartialTotals() {
        TicketInfo ticket = panel.getTicket();
        if (ticket.getLinesCount() == 0) {
            panel.setSubtotalText(null);
            panel.setTaxesText(null);
            panel.setTotalText(null);
            panel.repaint();
        } else {
            panel.setSubtotalText(ticket.printSubTotal());
            panel.setTaxesText(ticket.printTax());
            panel.setTotalText(ticket.printTotal());
        }
    }

    private static String renderTicketToText(String xml) {
        StringBuilder sb = new StringBuilder();
        try {
            Document doc = javax.xml.parsers.DocumentBuilderFactory.newInstance()
                    .newDocumentBuilder().parse(new InputSource(new StringReader(xml)));
            NodeList lines = doc.getElementsByTagName("line");
            for (int i = 0; i < lines.getLength(); i++) {
                Element line = (Element) lines.item(i);
                StringBuilder l = new StringBuilder();
                NodeList texts = line.getElementsByTagName("text");
                for (int j = 0; j < texts.getLength(); j++) {
                    l.append(texts.item(j).getTextContent());
                }
                sb.append(l.toString().replaceAll("[ \t]+", " ").trim()).append('\n');
            }
        } catch (Exception e) {
            return "(no se pudo renderizar: " + e + ")";
        }
        return sb.toString();
    }

    private void showPreview(final String title, final String text) {
        SwingUtilities.invokeLater(new Runnable() {
            @Override
            public void run() {
                JDialog d = new JDialog((java.awt.Frame) null, title, true);
                JTextArea area = new JTextArea(text);
                area.setEditable(false);
                area.setFont(new java.awt.Font("Monospaced", java.awt.Font.PLAIN, 13));
                d.add(new JScrollPane(area));
                d.setSize(420, 400);
                d.setLocationRelativeTo(panel);
                d.setVisible(true);
                d.dispose();
            }
        });
    }
}
