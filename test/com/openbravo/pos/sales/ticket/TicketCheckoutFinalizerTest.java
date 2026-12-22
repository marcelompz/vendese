package com.openbravo.pos.sales.ticket;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import com.openbravo.basic.BasicException;
import com.openbravo.data.loader.Session;
import com.openbravo.pos.forms.AppProperties;
import com.openbravo.pos.forms.AppView;
import com.openbravo.pos.forms.DataLogicSales;
import com.openbravo.pos.sales.JTicketsBag;
import com.openbravo.pos.sales.JPanelTicket;
import com.openbravo.pos.sales.restaurant.RestaurantDBUtils;
import com.openbravo.pos.ticket.TicketInfo;
import java.awt.Component;
import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Properties;
import org.junit.Test;

/**
 * Pruebas del cierre de venta restaurado en la Fase 0: guardado, evento
 * {@code ticket.close}, impresión del ticket, factura y limpieza de mesa.
 */
public class TicketCheckoutFinalizerTest {

    /** Panel mínimo: JPanelTicket sin inicializar Swing; solo getters usados. */
    private static class FakePanel extends JPanelTicket {
        TicketScriptRunner scriptRunner;
        TicketPrintService printService;
        RestaurantDBUtils restDB;
        boolean warrantyPrint;

        @Override
        public TicketScriptRunner getTicketScriptRunner() {
            return scriptRunner;
        }

        @Override
        public TicketPrintService getTicketPrintService() {
            return printService;
        }

        @Override
        public RestaurantDBUtils getRestDB() {
            return restDB;
        }

        @Override
        public boolean isWarrantyPrint() {
            return warrantyPrint;
        }

        @Override
        protected JTicketsBag getJTicketsBag() {
            return null;
        }

        @Override
        protected Component getSouthComponent() {
            return null;
        }

        @Override
        protected void resetSouthComponent() {
        }

        @Override
        public String getTitle() {
            return "Fake";
        }

        @Override
        public void activate() throws BasicException {
        }

        @Override
        public boolean deactivate() {
            return true;
        }
    }

    private static class RecordingScriptRunner extends TicketScriptRunner {
        final List<String> events = new ArrayList<String>();
        ScriptArg[] lastArgs;

        RecordingScriptRunner(JPanelTicket panel, AppView app, DataLogicSales dlSales) {
            super(panel, app, dlSales);
        }

        @Override
        public Object executeEvent(TicketInfo ticket, Object ticketext, String eventkey,
                ScriptArg... args) {
            events.add(eventkey);
            lastArgs = args;
            return null;
        }
    }

    private static class RecordingPrintService extends TicketPrintService {
        final List<String> printed = new ArrayList<String>();

        RecordingPrintService(JPanelTicket panel, AppView app, DataLogicSales dlSales) {
            super(panel, app, dlSales);
        }

        @Override
        public void printTicket(String sresourcename, TicketInfo ticket, Object ticketext) {
            printed.add(sresourcename);
        }
    }

    private static class RecordingRestaurantDB extends RestaurantDBUtils {
        final List<String> cleared = new ArrayList<String>();

        RecordingRestaurantDB(AppView app) {
            super(app);
        }

        @Override
        public void clearCustomerNameInTable(String tableName) {
            cleared.add("customer:" + tableName);
        }

        @Override
        public void clearWaiterNameInTable(String tableName) {
            cleared.add("waiter:" + tableName);
        }

        @Override
        public void clearTicketIdInTable(String tableName) {
            cleared.add("ticket:" + tableName);
        }
    }

    private static class RecordingFinalizer extends TicketCheckoutFinalizer {
        final List<String> calls = new ArrayList<String>();
        boolean failSave;

        RecordingFinalizer(JPanelTicket panel, AppView app, DataLogicSales dlSales) {
            super(panel, app, dlSales);
        }

        @Override
        protected void persistTicket(TicketInfo ticket) throws BasicException {
            calls.add("save");
            if (failSave) {
                throw new BasicException("save failed");
            }
        }

        @Override
        protected void showSaveFailure(BasicException eData) {
            calls.add("error");
        }

        @Override
        protected void executeCloseEvent(TicketInfo ticket, Object ticketext, boolean printSelected) {
            calls.add("close:" + printSelected);
        }

        @Override
        protected void printSaleTicket(TicketInfo ticket, Object ticketext, boolean printSelected) {
            calls.add("print");
        }

        @Override
        protected void printInvoiceIfNeeded(TicketInfo ticket) {
            calls.add("invoice");
        }

        @Override
        protected void clearRestaurantTableIfNeeded(TicketInfo ticket, Object ticketext) {
            calls.add("restaurant");
        }
    }

    private static class InvoiceBranchFinalizer extends TicketCheckoutFinalizer {
        final List<String> calls = new ArrayList<String>();
        boolean jasperEnabled;

        InvoiceBranchFinalizer(JPanelTicket panel, AppView app, DataLogicSales dlSales) {
            super(panel, app, dlSales);
        }

        @Override
        protected boolean isInvoiceJasperEnabled() {
            return jasperEnabled;
        }

        @Override
        protected void printInvoiceJasper(TicketInfo ticket) {
            calls.add("jasper");
        }

        @Override
        protected void printInvoicePreprinted(TicketInfo ticket) {
            calls.add("preprinted");
        }
    }

    private static AppView app(final Properties props, final Session session) {
        final AppProperties appProperties = (AppProperties) Proxy.newProxyInstance(
                AppProperties.class.getClassLoader(),
                new Class<?>[] {AppProperties.class},
                new InvocationHandler() {
                    @Override
                    public Object invoke(Object proxy, Method method, Object[] args) {
                        if ("getProperty".equals(method.getName())) {
                            return props.getProperty((String) args[0]);
                        }
                        return null;
                    }
                });
        return (AppView) Proxy.newProxyInstance(
                AppView.class.getClassLoader(),
                new Class<?>[] {AppView.class},
                new InvocationHandler() {
                    @Override
                    public Object invoke(Object proxy, Method method, Object[] args) {
                        if ("getProperties".equals(method.getName())) {
                            return appProperties;
                        }
                        if ("getInventoryLocation".equals(method.getName())) {
                            return "LOC-1";
                        }
                        if ("getSession".equals(method.getName())) {
                            return session;
                        }
                        Class<?> type = method.getReturnType();
                        if (type == boolean.class) {
                            return Boolean.FALSE;
                        }
                        if (type == int.class) {
                            return Integer.valueOf(0);
                        }
                        return null;
                    }
                });
    }

    @Test
    public void successfulCheckoutRunsFullFlowInOrder() {
        FakePanel panel = new FakePanel();
        RecordingFinalizer finalizer = new RecordingFinalizer(panel, null, null);

        assertTrue(finalizer.completeTicket(new TicketInfo(), "T1", true));

        assertEquals(Arrays.asList("save", "close:true", "print", "invoice", "restaurant"),
                finalizer.calls);
    }

    @Test
    public void failedSaveAbortsCloseAndPrinting() {
        FakePanel panel = new FakePanel();
        RecordingFinalizer finalizer = new RecordingFinalizer(panel, null, null);
        finalizer.failSave = true;

        assertFalse(finalizer.completeTicket(new TicketInfo(), "T1", true));

        assertEquals(Arrays.asList("save", "error"), finalizer.calls);
    }

    @Test
    public void finishCheckoutDelegatesToFinalizer() {
        RecordingFinalizer finalizer = new RecordingFinalizer(null, null, null);
        TicketPricingService service = new TicketPricingService(null, null, null, finalizer);

        assertTrue(service.finishCheckout(new TicketInfo(), "T1", false));
        assertEquals(Arrays.asList("save", "close:false", "print", "invoice", "restaurant"),
                finalizer.calls);
    }

    @Test
    public void closeEventReceivesPrintScriptArg() {
        Properties props = new Properties();
        FakePanel panel = new FakePanel();
        RecordingScriptRunner runner = new RecordingScriptRunner(panel, null, null);
        panel.scriptRunner = runner;
        TicketCheckoutFinalizer finalizer = new TicketCheckoutFinalizer(panel, app(props, null), null);

        finalizer.executeCloseEvent(new TicketInfo(), "T1", true);

        assertEquals(Arrays.asList("ticket.close"), runner.events);
        assertEquals(1, runner.lastArgs.length);
        assertEquals("print", runner.lastArgs[0].getKey());
        assertEquals(Boolean.TRUE, runner.lastArgs[0].getValue());
    }

    @Test
    public void printResourceRespectsPrintSelectionAndWarranty() {
        Properties props = new Properties();
        FakePanel panel = new FakePanel();
        RecordingPrintService printer = new RecordingPrintService(panel, null, null);
        panel.printService = printer;
        TicketCheckoutFinalizer finalizer = new TicketCheckoutFinalizer(panel, app(props, null), null);
        TicketInfo ticket = new TicketInfo();

        finalizer.printSaleTicket(ticket, "T1", true);
        finalizer.printSaleTicket(ticket, "T1", false);
        panel.warrantyPrint = true;
        finalizer.printSaleTicket(ticket, "T1", false);

        assertEquals(Arrays.asList("Printer.Ticket", "Printer.Ticket2", "Printer.Ticket"),
                printer.printed);
    }

    @Test
    public void invoiceOnlyRunsForNormalTicketsAndChoosesJasperOrPreprinted() {
        FakePanel panel = new FakePanel();
        InvoiceBranchFinalizer finalizer = new InvoiceBranchFinalizer(panel, null, null);
        TicketInfo normal = new TicketInfo();

        finalizer.jasperEnabled = true;
        finalizer.printInvoiceIfNeeded(normal);
        finalizer.jasperEnabled = false;
        finalizer.printInvoiceIfNeeded(normal);

        TicketInfo refund = new TicketInfo();
        refund.setTicketType(TicketInfo.RECEIPT_REFUND);
        finalizer.printInvoiceIfNeeded(refund);

        assertEquals(Arrays.asList("jasper", "preprinted"), finalizer.calls);
    }

    @Test
    public void restaurantModeClearsTableOnlyForNewTickets() throws Exception {
        Class.forName("org.hsqldb.jdbc.JDBCDriver");
        Session session = new Session("jdbc:hsqldb:mem:checkout_finalizer_test", "SA", "");
        try {
            Properties props = new Properties();
            props.setProperty("machine.ticketsbag", "restaurant");
            AppView app = app(props, session);
            FakePanel panel = new FakePanel();
            RecordingRestaurantDB restDB = new RecordingRestaurantDB(app);
            panel.restDB = restDB;
            TicketCheckoutFinalizer finalizer = new TicketCheckoutFinalizer(panel, app, null);

            TicketInfo ticket = new TicketInfo();
            ticket.setOldTicket(Boolean.FALSE);
            finalizer.clearRestaurantTableIfNeeded(ticket, "MESA-1");

            TicketInfo oldTicket = new TicketInfo();
            oldTicket.setOldTicket(Boolean.TRUE);
            finalizer.clearRestaurantTableIfNeeded(oldTicket, "MESA-1");

            assertEquals(Arrays.asList("customer:MESA-1", "waiter:MESA-1", "ticket:MESA-1"),
                    restDB.cleared);
        } finally {
            session.close();
        }
    }
}
