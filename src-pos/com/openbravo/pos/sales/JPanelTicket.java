//    uniCenta oPOS  - Touch Friendly Point Of Sale
//    Copyright (c) 2009-2014 uniCenta & previous Openbravo POS works
//    http://www.unicenta.com
//
//    This file is part of uniCenta oPOS
//
//    uniCenta oPOS is free software: you can redistribute it and/or modify
//    it under the terms of the GNU General Public License as published by
//    the Free Software Foundation, either version 3 of the License, or
//    (at your option) any later version.
//
//   uniCenta oPOS is distributed in the hope that it will be useful,
//    but WITHOUT ANY WARRANTY; without even the implied warranty of
//    MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
//    GNU General Public License for more details.
//
//    You should have received a copy of the GNU General Public License
//    along with uniCenta oPOS.  If not, see <http://www.gnu.org/licenses/>.

package com.openbravo.pos.sales;
import bsh.EvalError;
import bsh.Interpreter;
import com.openbravo.basic.BasicException;
import com.openbravo.data.gui.ComboBoxValModel;
import com.openbravo.data.gui.JMessageDialog;
import com.openbravo.data.gui.ListKeyed;
import com.openbravo.data.gui.MessageInf;
import com.openbravo.data.loader.SentenceList;
import com.openbravo.pos.customers.CustomerInfoExt;
import com.openbravo.pos.customers.DataLogicCustomers;
import com.openbravo.pos.customers.JCustomerFinder;
import com.openbravo.pos.forms.*;
import com.openbravo.pos.inventory.TaxCategoryInfo;
import com.openbravo.pos.panels.JProductFinder;
import com.openbravo.pos.payment.JPaymentSelect;
import com.openbravo.pos.payment.JPaymentSelectReceipt;
import com.openbravo.pos.payment.JPaymentSelectRefund;
import com.openbravo.pos.payment.JPaymentSelectRefund;
import com.openbravo.pos.printer.TicketParser;
import com.openbravo.pos.printer.TicketPrinterException;
import com.openbravo.pos.printer.invoice.InvoicePrintService;
import com.openbravo.pos.printer.invoice.InvoiceJasperService;
import com.openbravo.pos.sales.restaurant.RestaurantDBUtils;
import com.openbravo.pos.scale.ScaleException;
import com.openbravo.pos.scripting.ScriptEngine;
import com.openbravo.pos.scripting.ScriptException;
import com.openbravo.pos.scripting.ScriptFactory;
import com.openbravo.pos.scripting.ScriptSecurity;
import com.openbravo.pos.sales.ticket.ScriptArg;
import com.openbravo.pos.sales.ticket.ScriptObject;
import com.openbravo.pos.sales.ticket.TicketPricingService;
import com.openbravo.pos.sales.ticket.TicketStateMachine;
import com.openbravo.pos.sales.ticket.TicketPrintService;
import com.openbravo.pos.sales.ticket.TicketScriptRunner;
import com.openbravo.pos.sales.ticket.TicketEventHandler;
import com.openbravo.pos.reports.JasperReportLoader;
import com.openbravo.pos.ticket.PriceBreakInfo;
import com.openbravo.pos.ticket.ProductInfoExt;
import com.openbravo.pos.ticket.TaxInfo;
import com.openbravo.pos.ticket.TicketInfo;
import com.openbravo.pos.ticket.TicketLineInfo;
import com.openbravo.pos.ticket.TicketWarranty;
import com.openbravo.pos.util.AltEncrypter;
import com.openbravo.pos.util.InactivityListener;
import com.openbravo.pos.util.JRPrinterAWT300;
import com.openbravo.pos.util.ReportUtils;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Component;
import java.awt.Toolkit;
import java.awt.EventQueue;
import java.awt.event.ActionEvent;import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;
import java.io.ObjectInputStream;
import java.util.*;
import java.util.logging.Level;
import java.util.logging.Logger;
import javax.print.PrintService;
import javax.swing.AbstractAction;
import javax.swing.Action;
import javax.swing.JComponent;
import javax.swing.KeyStroke;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import net.sf.jasperreports.engine.*;
import net.sf.jasperreports.engine.data.JRMapArrayDataSource;
import net.sf.jasperreports.engine.design.JasperDesign;
import net.sf.jasperreports.engine.xml.JRXmlLoader;

/**
 *
 * @author adrianromero
 */
public abstract class JPanelTicket extends JPanel implements JPanelView, BeanFactoryApp, TicketsEditor {
    private static final Logger logger = Logger.getLogger(JPanelTicket.class.getName());

    // Variable numerica
    private final static int NUMBERZERO = 0;
    private final static int NUMBERVALID = 1;
    private final static int NUMBER_INPUTZERO = 0;
    private final static int NUMBER_INPUTZERODEC = 1;
    private final static int NUMBER_INPUTINT = 2;
    private final static int NUMBER_INPUTDEC = 3;
    private final static int NUMBER_PORZERO = 4;
    private final static int NUMBER_PORZERODEC = 5;
    private final static int NUMBER_PORINT = 6;
    private final static int NUMBER_PORDEC = 7;

    /**
     *
     */
    protected JTicketLines m_ticketlines;

    // private Template m_tempLine;
    private TicketParser m_TTP;

    /** Impresión opcional de factura sobre formulario preimpreso. */
    private InvoicePrintService invoicePrintService;
    private InvoiceJasperService invoiceJasperService;

    /**
     *
     */
    protected TicketInfo m_oTicket;

    /**
     *
     */
    protected Object m_oTicketExt;

    // Estas tres variables forman el estado...
    private int m_iNumberStatus;
    private int m_iNumberStatusInput;
    private int m_iNumberStatusPor;
    private StringBuffer m_sBarcode;
    private JTicketsBag m_ticketsbag;
    private SentenceList senttax;
    private ListKeyed taxcollection;
    // private ComboBoxValModel m_TaxModel;

    private SentenceList senttaxcategories;
    private ListKeyed taxcategoriescollection;
    private ComboBoxValModel taxcategoriesmodel;
    private TaxesLogic taxeslogic;

    /**
     *
     */
    protected JPanelButtons m_jbtnconfig;

    /**
     *
     */
    protected AppView m_App;

    /**
     *
     */
    protected DataLogicSystem dlSystem;

    /**
     *
     */
    protected DataLogicSales dlSales;

    /**
     *
     */
    protected DataLogicCustomers dlCustomers;
    private JPaymentSelect paymentdialogreceipt;
    private JPaymentSelect paymentdialogrefund;

// added 27.04.13 JDL
    private JRootApp root;
    private Object m_principalapp;
    private Boolean restaurant;

// added 27.04.13 JDL for inactivity and Auto logoff
    private Action logout;
    private InactivityListener listener;
    private Integer delay = 0;
    private final String m_sCurrentTicket = null;

    /**
     *
     */
    protected TicketsEditor m_panelticket;
    private DataLogicReceipts dlReceipts = null;
// added 16.05.13 JDL customer name on table
    private Boolean priceWith00;
    private final String temp_jPrice = "";
    private String tableDetails;
    private RestaurantDBUtils restDB;
    private KitchenDisplay kitchenDisplay;
    private String ticketPrintType;

// added 25.05.13 JDl warranty receipt
    private Boolean warrantyPrint = false;
//   private String loyaltyCardNumber=null;

    // ---- Extracted services (Fase 4 refactoring) ----
    private TicketPricingService pricingService;
    private TicketStateMachine stateMachine;
    private TicketPrintService printService;
    private TicketScriptRunner scriptRunner;

    // ---- Form UI (extracted to TicketForm) ----
    private TicketForm ticketForm;
    private TicketEventHandler ticketEventHandler;

    // ---- Accessors for extracted services (Fase 4 refactoring) ----

    public TicketPricingService getPricingService() {
        return pricingService;
    }
    public TicketStateMachine getStateMachine() {
        return stateMachine;
    }
    public TicketPrintService getTicketPrintService() {
        return printService;
    }
    public TicketScriptRunner getTicketScriptRunner() {
        return scriptRunner;
    }
    public TicketForm getTicketForm() {
        return ticketForm;
    }
    public TicketEventHandler getTicketEventHandler() {
        return ticketEventHandler;
    }
    public boolean isTaxesIncluded() {
        return ticketForm.getM_jaddtax().isSelected();
    }
    public com.openbravo.pos.sales.TaxesLogic getTaxesLogic() {
        return taxeslogic;
    }
    public com.openbravo.data.gui.ListKeyed getTaxCollection() {
        return taxcollection;
    }
    public boolean isWarrantyPrint() {
        return warrantyPrint;
    }
    public void setWarrantyPrint(boolean warrantyPrint) {
        this.warrantyPrint = warrantyPrint;
    }
    public String getPriceText() {
        return ticketForm.getM_jPrice().getText();
    }
    public void setPriceText(String text) {
        ticketForm.getM_jPrice().setText(text);
    }
    public String getPorText() {
        return ticketForm.getM_jPor().getText();
    }
    public void setPorText(String text) {
        ticketForm.getM_jPor().setText(text);
    }
    public void setSubtotalText(String text) {
        ticketForm.getM_jSubtotalEuros().setText(text);
    }
    public void setTaxesText(String text) {
        ticketForm.getM_jTaxesEuros().setText(text);
    }
    public void setTotalText(String text) {
        ticketForm.getM_jTotalEuros().setText(text);
    }
    public int getNumberStatus() {
        return m_iNumberStatus;
    }
    public void setNumberStatus(int status) {
        m_iNumberStatus = status;
    }
    public int getNumberStatusInput() {
        return m_iNumberStatusInput;
    }
    public void setNumberStatusInput(int status) {
        m_iNumberStatusInput = status;
    }
    public int getNumberStatusPor() {
        return m_iNumberStatusPor;
    }
    public void setNumberStatusPor(int status) {
        m_iNumberStatusPor = status;
    }
    public boolean isNumberStatusInputValid() {
        return m_iNumberStatusInput == 1;
    }
    public boolean isNumberStatusPorZero() {
        return m_iNumberStatusPor == 0;
    }
    public boolean isPriceWith00() {
        return priceWith00;
    }
    public java.lang.StringBuffer getBarcode() {
        return m_sBarcode;
    }
    public void setBarcode(java.lang.StringBuffer barcode) {
        m_sBarcode = barcode;
    }
    public void setTicketIdText(String text) {
        ticketForm.getM_jTicketId().setText(text);
    }
    public JTicketLines getTicketLines() {
        return m_ticketlines;
    }
    
    public int getSelectedIndex() {
        return m_ticketlines.getSelectedIndex();
    }
    public com.openbravo.pos.sales.JTicketsBag getTicketsBag() {
        return m_ticketsbag;
    }
    public javax.swing.JButton getJEditLine() {
        return ticketForm.getM_jEditLine();
    }
    public Object getTicketExt() {
        return m_oTicketExt;
    }
    public TicketInfo getTicket() {
        return m_oTicket;
    }
    public com.openbravo.pos.printer.TicketParser getTicketParser() {
        return m_TTP;
    }
    public DataLogicSales getDlSales() {
        return dlSales;
    }
    public DataLogicSystem getDlSystem() {
        return dlSystem;
    }
    public DataLogicCustomers getDlCustomers() {
        return dlCustomers;
    }
    public JPaymentSelect getPaymentDialogReceipt() {
        return paymentdialogreceipt;
    }
    public JPaymentSelect getPaymentDialogRefund() {
        return paymentdialogrefund;
    }
    public RestaurantDBUtils getRestDB() {
        return restDB;
    }
    public InvoiceJasperService getInvoiceJasperService() {
        return invoiceJasperService;
    }
    public InvoicePrintService getInvoicePrintService() {
        return invoicePrintService;
    }
    public InactivityListener getListener() {
        return listener;
    }
    public com.openbravo.pos.sales.JPanelButtons getJbtnconfig() {
        return m_jbtnconfig;
    }
    public AppView getApp() {
        return m_App;
    }
    public void setSelectedIndex(int i) {
        if (i >= 0 && i < m_oTicket.getLinesCount()) {
            m_ticketlines.setSelectedIndex(i);
        } else if (m_oTicket.getLinesCount() > 0) {
            m_ticketlines.setSelectedIndex(m_oTicket.getLinesCount() - 1);
        }
    }

    /** Creates new form JTicketView */
    public JPanelTicket() {
    }

    /**
     *
     * @param app
     * @throws BeanFactoryException
     */
    @Override
    public void init(AppView app) throws BeanFactoryException {
        m_App = app;
        restDB = new RestaurantDBUtils(m_App);
        dlSystem = (DataLogicSystem) m_App.getBean("com.openbravo.pos.forms.DataLogicSystem");
        dlSales = (DataLogicSales) m_App.getBean("com.openbravo.pos.forms.DataLogicSales");
        dlCustomers = (DataLogicCustomers) m_App.getBean("com.openbravo.pos.customers.DataLogicCustomers");
        dlReceipts = (DataLogicReceipts) app.getBean("com.openbravo.pos.sales.DataLogicReceipts");

        // Fase 4: el formulario y su handler deben existir antes de cualquier
        // uso en init() (botones, paneles, atajos); crearlos al principio.
        ticketEventHandler = new TicketEventHandler(this);
        ticketForm = new TicketForm(this, ticketEventHandler);
        setLayout(new CardLayout());
        add(ticketForm, "ticket");

        // Atajos de teclado para abrir el buscador de productos (F2 o Ctrl+F).
        registerKeyboardAction(new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent e) {
                ticketEventHandler.openProductSearch();
            }
        }, KeyStroke.getKeyStroke("F2"), JComponent.WHEN_IN_FOCUSED_WINDOW);
        registerKeyboardAction(new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent e) {
                ticketEventHandler.openProductSearch();
            }
        }, KeyStroke.getKeyStroke("control F"), JComponent.WHEN_IN_FOCUSED_WINDOW);

        // borramos el boton de bascula si no hay bascula conectada
        if (!m_App.getDeviceScale().existsScale()) {
            ticketForm.getM_jbtnScale().setVisible(false);
        }
//      JG 19 Feb 14 unnecessary parse - if (Boolean.valueOf(m_App.getProperties().getProperty("till.amountattop")).booleanValue()){
        if (Boolean.valueOf(m_App.getProperties().getProperty("till.amountattop"))) {
            // reorder entries panel
        }
        ticketForm.getJbtnMooring().setVisible(Boolean.valueOf(m_App.getProperties().getProperty("till.marineoption")));
        priceWith00 = ("true".equals(m_App.getProperties().getProperty("till.pricewith00")));
        if (priceWith00) {
            // use '00' instead of '.'
            ticketForm.getM_jNumberKeys().dotIs00(true);
        }
        m_ticketsbag = getJTicketsBag();
        ticketForm.getM_jPanelBag().add(m_ticketsbag.getBagComponent(), BorderLayout.LINE_START);
        add(m_ticketsbag.getNullComponent(), "null");
        m_ticketlines = new JTicketLines(dlSystem.getResourceAsXML("Ticket.Line"));
        ticketForm.getM_jPanelCentral().add(m_ticketlines, java.awt.BorderLayout.CENTER);
        m_TTP = new TicketParser(m_App.getDeviceTicket(), dlSystem);
        Properties invoiceProps = new Properties();
        String preprinted = m_App.getProperties().getProperty("machine.invoice.preprinted");
        String invoicePrinter = m_App.getProperties().getProperty("machine.invoice.printername");
        String invoiceJasper = m_App.getProperties().getProperty("machine.invoice.jasper");
        invoiceProps.setProperty("machine.invoice.preprinted", preprinted == null ? "false" : preprinted);
        invoiceProps.setProperty("machine.invoice.printername", invoicePrinter == null ? "(Default)" : invoicePrinter);
        invoiceProps.setProperty("machine.invoice.jasper", invoiceJasper == null ? "false" : invoiceJasper);
        invoicePrintService = new InvoicePrintService(invoiceProps);
        invoiceJasperService = new InvoiceJasperService(invoiceProps);

        // Fase 4: servicios extraídos de JPanelTicket
        pricingService = new TicketPricingService(this, m_App, dlSales);
        stateMachine = new TicketStateMachine(this, m_App, dlSales);
        printService = new TicketPrintService(this, m_App, dlSales);
        scriptRunner = new TicketScriptRunner(this, m_App, dlSales);

        // Los botones configurables...
        m_jbtnconfig = new JPanelButtons("Ticket.Buttons", this);
        ticketForm.getM_jButtonsExt().add(m_jbtnconfig);

        // El panel de los productos o de las lineas...
        ticketForm.getCatcontainer().add(getSouthComponent(), BorderLayout.CENTER);

        // El modelo de impuestos
        senttax = dlSales.getTaxList();
        senttaxcategories = dlSales.getTaxCategoriesList();
        taxcategoriesmodel = new ComboBoxValModel();

        // ponemos a cero el estado
        stateMachine.stateToZero();

        // inicializamos
        m_oTicket = null;
        m_oTicketExt = null;

        // Wire up taxes combo after form exists
        ticketForm.getM_jTax().setModel(taxcategoriesmodel);
    }

    /**
     *
     * @return
     */
    @Override
    public Object getBean() {
        return this;
    }

    /**
     *
     * @return
     */
    @Override
    public JComponent getComponent() {
        return this;
    }
    private class logout extends AbstractAction {
        public logout() {
        }

        @Override
        public void actionPerformed(ActionEvent ae) {
            switch (m_App.getProperties().getProperty("machine.ticketsbag")) {
                case "restaurant":
                    if ("false".equals(m_App.getProperties().getProperty("till.autoLogoffrestaurant"))) {
                        deactivate();
                        ((JRootApp) m_App).closeAppView();
                        break;
                    }
                    deactivate();
                    setActiveTicket(null, null);
                    break;
                default:
                    deactivate();
                    ((JRootApp) m_App).closeAppView();
            }
        }
    }
    private void saveCurrentTicket() {
        String currentTicket = (String) m_oTicketExt;
        if (currentTicket != null) {
            try {
                dlReceipts.updateSharedTicket(currentTicket, m_oTicket, m_oTicket.getPickupId());
            } catch (BasicException e) {
                new MessageInf(e).show(this);
            }
        }
    }

    /**
     *
     * @throws BasicException
     */
    @Override
    public void activate() throws BasicException {
        Action logoutAction = new logout();
        String autoLogoff = (m_App.getProperties().getProperty("till.autoLogoff"));
        if (autoLogoff != null) {
            if (autoLogoff.equals("true")) {
                try {
                    delay = Integer.parseInt(m_App.getProperties().getProperty("till.autotimer"));
                } catch (NumberFormatException e) {
                    delay = 0;
                }
                delay *= 1000;
            }
        }
        if (delay != 0) {
            listener = new InactivityListener(logoutAction, delay);
            listener.start();
        }
        paymentdialogreceipt = JPaymentSelectReceipt.getDialog(this);
        paymentdialogreceipt.init(m_App);
        paymentdialogrefund = JPaymentSelectRefund.getDialog(this);
        paymentdialogrefund.init(m_App);

        // impuestos incluidos seleccionado ?
        ticketForm.getM_jaddtax().setSelected("true".equals(m_jbtnconfig.getProperty("taxesincluded")));
        java.util.List<TaxInfo> taxlist = senttax.list();
        taxcollection = new ListKeyed<>(taxlist);
        java.util.List<TaxCategoryInfo> taxcategorieslist = senttaxcategories.list();
        taxcategoriescollection = new ListKeyed<>(taxcategorieslist);
        taxcategoriesmodel = new ComboBoxValModel(taxcategorieslist);
        ticketForm.getM_jTax().setModel(taxcategoriesmodel);
        String taxesid = m_jbtnconfig.getProperty("taxcategoryid");
        if (taxesid == null) {
            if (ticketForm.getM_jTax().getItemCount() > 0) {
                ticketForm.getM_jTax().setSelectedIndex(0);
            }
        } else {
            taxcategoriesmodel.setSelectedKey(taxesid);
        }
        taxeslogic = new TaxesLogic(taxlist);
        ticketForm.getM_jaddtax().setSelected((Boolean.parseBoolean(m_App.getProperties().getProperty("till.taxincluded"))));

        // Show taxes options
        if (m_App.getAppUserView().getUser().hasPermission("sales.ChangeTaxOptions")) {
            ticketForm.getM_jTax().setVisible(true);
            ticketForm.getM_jaddtax().setVisible(true);
        } else {
            ticketForm.getM_jTax().setVisible(false);
            ticketForm.getM_jaddtax().setVisible(false);
        }

        // Authorization for buttons
        ticketForm.getBtnSplit().setEnabled(m_App.getAppUserView().getUser().hasPermission("sales.Total"));
        ticketForm.getM_jDelete().setEnabled(m_App.getAppUserView().getUser().hasPermission("sales.EditLines"));
        ticketForm.getM_jNumberKeys().setMinusEnabled(m_App.getAppUserView().getUser().hasPermission("sales.EditLines"));
        ticketForm.getM_jNumberKeys().setEqualsEnabled(m_App.getAppUserView().getUser().hasPermission("sales.Total"));
        m_jbtnconfig.setPermissions(m_App.getAppUserView().getUser());
        m_ticketsbag.activate();
    }

    @Override
    public boolean deactivate() {
        if (listener != null) {
            listener.stop();
        }
        return m_ticketsbag.deactivate();
    }

    /**
     *
     * @return
     */
    protected abstract JTicketsBag getJTicketsBag();

    /**
     *
     * @return
     */
    protected abstract Component getSouthComponent();

    /**
     *
     */
    protected abstract void resetSouthComponent();

    /**
     *
     * @param oTicket
     * @param oTicketExt
     */
    @SuppressWarnings("empty-statement")
    @Override
    public void setActiveTicket(TicketInfo oTicket, Object oTicketExt) {
        switch (m_App.getProperties().getProperty("machine.ticketsbag")) {
            case "restaurant":
                if ("true".equals(m_App.getProperties().getProperty("till.autoLogoffrestaurant"))) {
                    if (listener != null) {
                        listener.restart();
                    }
                }
        }
        m_oTicket = oTicket;
        m_oTicketExt = oTicketExt;
        if (m_oTicket != null) {
            m_oTicket.setUser(m_App.getAppUserView().getUser().getUserInfo());
            m_oTicket.setActiveCash(m_App.getActiveCashIndex());
            m_oTicket.setDate(new Date());
            stateMachine.restaurantSetup(m_oTicket, m_oTicketExt);
        }
        executeEvent(m_oTicket, m_oTicketExt, "ticket.show");
        if ("restaurant".equals(m_App.getProperties().getProperty("machine.ticketsbag"))) {
        } else {
            ticketForm.getJ_btnKitchenPrt().setVisible(m_App.getAppUserView().getUser().hasPermission("sales.PrintKitchen"));
        }
        refreshTicket();
    }

    /**
     *
     * @return
     */
    @Override
    public TicketInfo getActiveTicket() {
        return m_oTicket;
    }
    public void refreshTicket() {
        CardLayout cl = (CardLayout) (getLayout());
        if (m_oTicket == null) {
            ticketForm.getM_jTicketId().setText(null);
            m_ticketlines.clearTicketLines();
            ticketForm.getM_jSubtotalEuros().setText(null);
            ticketForm.getM_jTaxesEuros().setText(null);
            ticketForm.getM_jTotalEuros().setText(null);
            stateToZero();
            repaint();
            cl.show(this, "null");
            if ((m_oTicket != null) && (m_oTicket.getLinesCount() == 0)) {
                resetSouthComponent();
            }
        } else {
            if (m_oTicket.getTicketType() == TicketInfo.RECEIPT_REFUND) {
                ticketForm.getM_jEditLine().setVisible(false);
                ticketForm.getM_jList().setVisible(false);
            }
            for (TicketLineInfo line : m_oTicket.getLines()) {
                line.setTaxInfo(taxeslogic.getTaxInfo(line.getProductTaxCategoryID(), m_oTicket.getCustomer()));
            }
            ticketForm.getM_jTicketId().setText(m_oTicket.getName(m_oTicketExt));
            m_ticketlines.clearTicketLines();
            for (int i = 0; i < m_oTicket.getLinesCount(); i++) {
                m_ticketlines.addTicketLine(m_oTicket.getLine(i));
            }
            printPartialTotals();
            stateToZero();
            cl.show(this, "ticket");
            if (m_oTicket.getLinesCount() == 0) {
                resetSouthComponent();
            }
            ticketForm.getM_jKeyFactory().setText(null);
            EventQueue.invokeLater(new Runnable() {
                @Override
                public void run() {
                    ticketForm.getM_jKeyFactory().requestFocus();
                }
            });
        }
    }
    public void printPartialTotals() {
        printService.printPartialTotals();
    }

    public void addTicketLine(TicketLineInfo oLine) {
        stateMachine.addTicketLine(oLine);
    }

    public void paintTicketLine(int index, TicketLineInfo oLine) {
        if (executeEventAndRefresh("ticket.setline", new ScriptArg("index", index), new ScriptArg("line", oLine)) == null) {
            m_oTicket.setLine(index, oLine);
            m_ticketlines.setTicketLine(index, oLine);
            m_ticketlines.setSelectedIndex(index);
            visorTicketLine(oLine);
            printPartialTotals();
            stateToZero();
            executeEventAndRefresh("ticket.change");
        }
    }
    public ProductInfoExt getInputProduct() {
        ProductInfoExt oProduct = new ProductInfoExt();
        String genericId = "xxx999_999xxx_x9x9x9";
        try {
            genericId = dlSales.getGenericProductID();
        } catch (BasicException e) {
            // Se conserva el ID por defecto; la venta fallara de forma visible si no existe.
        }
        oProduct.setID(genericId);
        oProduct.setReference(null);
        oProduct.setCode(null);
        oProduct.setName("");
        oProduct.setTaxCategoryID(((TaxCategoryInfo) taxcategoriesmodel.getSelectedItem()).getID());
        oProduct.setPriceSell(includeTaxes(oProduct.getTaxCategoryID(), getInputValue()));
        return oProduct;
    }
    private double includeTaxes(String tcid, double dValue) {
        return pricingService.includeTaxes(tcid, dValue);
    }
    private double excludeTaxes(String tcid, double dValue) {
        return pricingService.excludeTaxes(tcid, dValue);
    }
    public double getInputValue() {
        return pricingService.getInputValue();
    }
    public double getPorValue() {
        return pricingService.getPorValue();
    }
    public void stateToZero() {
        stateMachine.stateToZero();
    }
    private void incProductByCode(String sCode) {
        stateMachine.incProductByCode(sCode);
    }
    private void incProductByCodePrice(String sCode, double dPriceSell) {
        stateMachine.incProductByCodePrice(sCode, dPriceSell);
    }
    private void incProduct(ProductInfoExt prod) {
        stateMachine.incProduct(prod);
    }
    private void incProduct(double dPor, ProductInfoExt prod) {
        stateMachine.incProduct(dPor, prod);
    }
    public void buttonTransition(ProductInfoExt prod) {
        stateMachine.buttonTransition(prod);
    }

    @SuppressWarnings("empty-statement")
    public void stateTransition(char cTrans) {
        stateMachine.stateTransition(cTrans);
    }
    public String getResourceAsXML(String sresourcename) {
        return dlSystem.getResourceAsXML(sresourcename);
    }
    public BufferedImage getResourceAsImage(String sresourcename) {
        return dlSystem.getResourceAsImage(sresourcename);
    }
    public String getPickupString(TicketInfo pTicket) {
        return printService.getPickupString(pTicket);
    }
    private void printTicket(String sresourcename, TicketInfo ticket, Object ticketext) {
        printService.printTicket(sresourcename, ticket, ticketext);
    }
    private void printReport(String resourcefile, TicketInfo ticket, Object ticketext) {
        printService.printReport(resourcefile, ticket, ticketext);
    }
    public void visorTicketLine(TicketLineInfo oLine) {
        printService.visorTicketLine(oLine);
    }
    private Object evalScript(ScriptObject scr, String resource, ScriptArg... args) {
        return scriptRunner.evalScript(scr, resource, args);
    }
    public void evalScriptAndRefresh(String resource, ScriptArg... args) {
        scriptRunner.evalScriptAndRefresh(resource, args);
    }
    public void printTicket(String resource) {
        printService.printTicket(resource, m_oTicket, m_oTicketExt);
    }
    public Object executeEventAndRefresh(String eventkey, ScriptArg... args) {
        return scriptRunner.executeEventAndRefresh(eventkey, args);
    }
    public Object executeEvent(TicketInfo ticket, Object ticketext, String eventkey, ScriptArg... args) {
        return scriptRunner.executeEvent(ticket, ticketext, eventkey, args);
    }
    private String setTempjPrice(String jPrice) {
        return TicketPricingService.setTempjPrice(jPrice);
    }
}
