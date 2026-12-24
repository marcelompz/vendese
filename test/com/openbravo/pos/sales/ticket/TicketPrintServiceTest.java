package com.openbravo.pos.sales.ticket;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import com.openbravo.basic.BasicException;
import com.openbravo.data.gui.ListKeyed;
import com.openbravo.data.loader.SentenceFind;
import com.openbravo.pos.forms.AppProperties;
import com.openbravo.pos.forms.AppView;
import com.openbravo.pos.forms.DataLogicSales;
import com.openbravo.pos.forms.DataLogicSystem;
import com.openbravo.pos.printer.DevicePrinter;
import com.openbravo.pos.printer.DeviceTicket;
import com.openbravo.pos.printer.TicketParser;
import com.openbravo.pos.sales.JPanelTicket;
import com.openbravo.pos.sales.JTicketsBag;
import com.openbravo.pos.sales.TaxesLogic;
import com.openbravo.pos.ticket.TaxInfo;
import com.openbravo.pos.ticket.TicketInfo;
import java.awt.Component;
import java.io.File;
import java.lang.reflect.Field;
import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.nio.charset.Charset;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Properties;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;

/**
 * Pruebas de {@link TicketPrintService}: vista previa del ticket renderizado,
 * extraccion de lineas de texto y decision de imprimir segun impresoras
 * configuradas.
 */
public class TicketPrintServiceTest {

    private String originalUserHome;
    private File tempHome;

    @Before
    public void redirectUserHome() throws Exception {
        originalUserHome = System.getProperty("user.home");
        tempHome = Files.createTempDirectory("vendese-ticket-preview").toFile();
        System.setProperty("user.home", tempHome.getAbsolutePath());
    }

    @After
    public void restoreUserHome() {
        if (originalUserHome != null) {
            System.setProperty("user.home", originalUserHome);
        }
        deleteTree(tempHome);
    }

    private static void deleteTree(File file) {
        if (file == null || !file.exists()) {
            return;
        }
        File[] children = file.listFiles();
        if (children != null) {
            for (File child : children) {
                deleteTree(child);
            }
        }
        file.delete();
    }

    private static final String TICKET_XML =
            "<?xml version=\"1.0\" encoding=\"UTF-8\"?>\n"
            + "<output><ticket>"
            + "<line><text>Primera   linea</text><text>  con   espacios  </text></line>"
            + "<line><text>Solo\ttab</text></line>"
            + "</ticket></output>";

    private static final String INVALID_XML =
            "<?xml version=\"1.0\" encoding=\"UTF-8\"?>\n"
            + "<output><ticket><line><text>roto</line></ticket></output>";

    private static class FakePanel extends JPanelTicket {
        AppView app;
        DataLogicSystem dlSystem;
        TicketParser parser;
        boolean refreshed;

        @Override
        public AppView getApp() {
            return app;
        }

        @Override
        public DataLogicSystem getDlSystem() {
            return dlSystem;
        }

        @Override
        public TicketParser getTicketParser() {
            return parser;
        }

        @Override
        public void refreshTicket() {
            refreshed = true;
        }

        @Override
        public ListKeyed getTaxCollection() {
            return new ListKeyed<TaxInfo>(Collections.<TaxInfo>emptyList());
        }

        @Override
        public TaxesLogic getTaxesLogic() {
            return new TaxesLogic(Collections.<TaxInfo>emptyList());
        }

        @Override
        public TicketScriptRunner getTicketScriptRunner() {
            return null;
        }

        @Override
        public TicketPrintService getTicketPrintService() {
            return null;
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

    private static class FakeDeviceTicket extends DeviceTicket {
        private final List<DevicePrinter> printers;

        FakeDeviceTicket(List<DevicePrinter> printers) {
            super((Component) null, appProperties(new Properties()));
            this.printers = printers;
        }

        @Override
        public List<DevicePrinter> getDevicePrinterAll() {
            return printers;
        }
    }

    private static class RecordingTicketParser extends TicketParser {
        final List<String> printed = new ArrayList<String>();

        RecordingTicketParser(DeviceTicket device, DataLogicSystem dlSystem) {
            super(device, dlSystem);
        }

        @Override
        public void printTicket(String sIn, TicketInfo ticket) {
            printed.add(sIn);
        }
    }

    private static class RecordingPrintService extends TicketPrintService {
        final List<String> previewTitles = new ArrayList<String>();
        final List<String> previews = new ArrayList<String>();

        RecordingPrintService(JPanelTicket panel, AppView app, DataLogicSales dlSales) {
            super(panel, app, dlSales);
        }

        @Override
        protected void showPreview(String title, String text) {
            previewTitles.add(title);
            previews.add(text);
        }
    }

    private static class Fixture {
        final FakePanel panel = new FakePanel();
        final RecordingTicketParser parser;
        final RecordingPrintService service;

        Fixture(String template, List<DevicePrinter> printers) {
            FakeDeviceTicket device = new FakeDeviceTicket(printers);
            AppView app = app(new Properties(), device);
            DataLogicSystem dlSystem = dlSystem(template);
            panel.app = app;
            panel.dlSystem = dlSystem;
            parser = new RecordingTicketParser(device, dlSystem);
            panel.parser = parser;
            service = new RecordingPrintService(panel, app, null);
        }

        void printTicket() {
            TicketInfo ticket = new TicketInfo();
            ticket.setPickupId(7);
            service.printTicket("Printer.Test", ticket, "T1");
        }
    }

    @Test
    public void printsAndPreviewsWhenPrinterIsConfigured() {
        Fixture fixture = new Fixture(TICKET_XML,
                Collections.singletonList(printerStub()));

        fixture.printTicket();

        assertEquals(1, fixture.service.previews.size());
        assertEquals("Vista previa del ticket", fixture.service.previewTitles.get(0));
        assertEquals("Primera linea con espacios\nSolo tab\n",
                fixture.service.previews.get(0));
        assertEquals(1, fixture.parser.printed.size());
        assertTrue(fixture.parser.printed.get(0).contains(
                "<text>Primera   linea</text>"));
        assertTrue(fixture.panel.refreshed);
    }

    @Test
    public void previewsButSkipsParserWhenNoPrinterIsConfigured() {
        Fixture fixture = new Fixture(TICKET_XML,
                Collections.<DevicePrinter>emptyList());

        fixture.printTicket();

        assertEquals(1, fixture.service.previews.size());
        assertEquals("Primera linea con espacios\nSolo tab\n",
                fixture.service.previews.get(0));
        assertTrue(fixture.parser.printed.isEmpty());
    }

    @Test
    public void previewReportsRenderErrorForMalformedXml() {
        Fixture fixture = new Fixture(INVALID_XML,
                Collections.singletonList(printerStub()));

        fixture.printTicket();

        assertEquals(1, fixture.service.previews.size());
        assertTrue(fixture.service.previews.get(0).startsWith(
                "(no se pudo renderizar:"));
        assertEquals(1, fixture.parser.printed.size());
    }

    private static AppProperties appProperties(final Properties props) {
        return (AppProperties) Proxy.newProxyInstance(
                AppProperties.class.getClassLoader(),
                new Class<?>[] {AppProperties.class},
                new InvocationHandler() {
                    @Override
                    public Object invoke(Object proxy, Method method, Object[] args) {
                        if ("getProperty".equals(method.getName())) {
                            return props.getProperty((String) args[0]);
                        }
                        if ("getConfigFile".equals(method.getName())) {
                            return new File(".");
                        }
                        if ("getHost".equals(method.getName())) {
                            return "localhost";
                        }
                        return null;
                    }
                });
    }

    private static AppView app(final Properties props, final DeviceTicket device) {
        final AppProperties appProps = appProperties(props);
        return (AppView) Proxy.newProxyInstance(
                AppView.class.getClassLoader(),
                new Class<?>[] {AppView.class},
                new InvocationHandler() {
                    @Override
                    public Object invoke(Object proxy, Method method, Object[] args) {
                        if ("getProperties".equals(method.getName())) {
                            return appProps;
                        }
                        if ("getDeviceTicket".equals(method.getName())) {
                            return device;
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

    private static DataLogicSystem dlSystem(final String template) {
        final byte[] bytes = template.getBytes(Charset.forName("UTF-8"));
        DataLogicSystem dlSystem = new DataLogicSystem();
        try {
            Field field = DataLogicSystem.class.getDeclaredField("m_resourcebytes");
            field.setAccessible(true);
            field.set(dlSystem, new SentenceFind() {
                @Override
                public Object find() {
                    return bytes;
                }

                @Override
                public Object find(Object params) {
                    return bytes;
                }

                @Override
                public Object find(Object... params) {
                    return bytes;
                }
            });
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
        dlSystem.resetResourcesCache();
        return dlSystem;
    }

    private static DevicePrinter printerStub() {
        return (DevicePrinter) Proxy.newProxyInstance(
                DevicePrinter.class.getClassLoader(),
                new Class<?>[] {DevicePrinter.class},
                new InvocationHandler() {
                    @Override
                    public Object invoke(Object proxy, Method method, Object[] args) {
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
}
