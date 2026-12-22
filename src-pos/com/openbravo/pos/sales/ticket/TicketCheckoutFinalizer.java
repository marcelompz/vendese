package com.openbravo.pos.sales.ticket;

import com.openbravo.basic.BasicException;
import com.openbravo.data.gui.MessageInf;
import com.openbravo.pos.forms.AppLocal;
import com.openbravo.pos.forms.AppView;
import com.openbravo.pos.forms.DataLogicSales;
import com.openbravo.pos.sales.JPanelTicket;
import com.openbravo.pos.ticket.TicketInfo;

/**
 * Cierra una venta ya cobrada: guarda el ticket, ejecuta el evento
 * {@code ticket.close}, imprime el ticket, dispara la factura preimpresa o
 * Jasper y limpia la mesa en modo restaurante.
 *
 * <p>Se extrajo de {@link TicketPricingService#checkout(TicketInfo, Object)}
 * para poder probar el flujo sin abrir el diálogo de pago (Swing/JDialog). Si
 * el guardado falla, la venta no se considera completada y no se imprime el
 * comprobante, para que el operador pueda reintentar sin perder el ticket.</p>
 */
public class TicketCheckoutFinalizer {

    private final JPanelTicket panel;
    private final AppView app;
    private final DataLogicSales dlSales;

    public TicketCheckoutFinalizer(JPanelTicket panel, AppView app, DataLogicSales dlSales) {
        this.panel = panel;
        this.app = app;
        this.dlSales = dlSales;
    }

    public boolean completeTicket(TicketInfo ticket, Object ticketext, boolean printSelected) {
        try {
            persistTicket(ticket);
        } catch (BasicException eData) {
            showSaveFailure(eData);
            return false;
        }
        executeCloseEvent(ticket, ticketext, printSelected);
        printSaleTicket(ticket, ticketext, printSelected);
        printInvoiceIfNeeded(ticket);
        clearRestaurantTableIfNeeded(ticket, ticketext);
        return true;
    }

    /** Guarda el ticket y sus movimientos en la misma transacción. */
    protected void persistTicket(TicketInfo ticket) throws BasicException {
        dlSales.saveTicket(ticket, app.getInventoryLocation());
    }

    protected void showSaveFailure(BasicException eData) {
        MessageInf msg = new MessageInf(MessageInf.SGN_NOTICE,
                AppLocal.getIntString("message.nosaveticket"), eData);
        msg.show(panel);
    }

    protected void executeCloseEvent(TicketInfo ticket, Object ticketext, boolean printSelected) {
        panel.getTicketScriptRunner().executeEvent(ticket, ticketext, "ticket.close",
                new ScriptArg("print", printSelected));
    }

    protected void printSaleTicket(TicketInfo ticket, Object ticketext, boolean printSelected) {
        panel.getTicketPrintService().printTicket(
                printSelected || panel.isWarrantyPrint()
                        ? "Printer.Ticket"
                        : "Printer.Ticket2",
                ticket, ticketext);
    }

    protected void printInvoiceIfNeeded(TicketInfo ticket) {
        if (ticket.getTicketType() == TicketInfo.RECEIPT_NORMAL) {
            if (isInvoiceJasperEnabled()) {
                printInvoiceJasper(ticket);
            } else {
                printInvoicePreprinted(ticket);
            }
        }
    }

    protected boolean isInvoiceJasperEnabled() {
        return panel.getInvoiceJasperService() != null
                && panel.getInvoiceJasperService().isEnabled();
    }

    protected void printInvoiceJasper(TicketInfo ticket) {
        panel.getInvoiceJasperService().printIfEnabled(ticket);
    }

    protected void printInvoicePreprinted(TicketInfo ticket) {
        if (panel.getInvoicePrintService() != null) {
            panel.getInvoicePrintService().printIfEnabled(ticket);
        }
    }

    protected void clearRestaurantTableIfNeeded(TicketInfo ticket, Object ticketext) {
        if ("restaurant".equals(app.getProperties().getProperty("machine.ticketsbag"))
                && !ticket.getOldTicket()) {
            String table = ticketext.toString();
            panel.getRestDB().clearCustomerNameInTable(table);
            panel.getRestDB().clearWaiterNameInTable(table);
            panel.getRestDB().clearTicketIdInTable(table);
        }
    }
}
