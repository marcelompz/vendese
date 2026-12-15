package com.openbravo.pos.sales.ticket;

import com.openbravo.basic.BasicException;
import com.openbravo.data.gui.MessageInf;
import com.openbravo.pos.forms.AppView;
import com.openbravo.pos.forms.DataLogicSales;
import com.openbravo.pos.sales.JPanelTicket;
import com.openbravo.pos.customers.CustomerInfoExt;
import com.openbravo.pos.inventory.TaxCategoryInfo;
import com.openbravo.pos.panels.JProductFinder;
import com.openbravo.pos.scale.ScaleException;
import com.openbravo.pos.ticket.ProductInfoExt;
import com.openbravo.pos.ticket.TaxInfo;
import com.openbravo.pos.ticket.TicketInfo;
import com.openbravo.pos.ticket.TicketLineInfo;
import java.awt.Toolkit;
import javax.swing.JOptionPane;

public class TicketStateMachine {

    private static final int NUMBERZERO = 0;
    private static final int NUMBERVALID = 1;
    private static final int NUMBER_INPUTZERO = 0;
    private static final int NUMBER_INPUTZERODEC = 1;
    private static final int NUMBER_INPUTINT = 2;
    private static final int NUMBER_INPUTDEC = 3;
    private static final int NUMBER_PORZERO = 4;
    private static final int NUMBER_PORZERODEC = 5;
    private static final int NUMBER_PORINT = 6;
    private static final int NUMBER_PORDEC = 7;

    private final JPanelTicket panel;
    private final AppView app;
    private final DataLogicSales dlSales;

    public TicketStateMachine(JPanelTicket panel, AppView app, DataLogicSales dlSales) {
        this.panel = panel;
        this.app = app;
        this.dlSales = dlSales;
    }

    public void stateToZero() {
        panel.setPorText("");
        panel.setPriceText("");
        panel.setBarcode(new StringBuffer());
        panel.setNumberStatus(NUMBER_INPUTZERO);
        panel.setNumberStatusInput(NUMBERZERO);
        panel.setNumberStatusPor(NUMBERZERO);
        panel.repaint();
    }

    public void incProductByCode(String sCode) {
        try {
            ProductInfoExt oProduct = dlSales.getProductInfoByCode(sCode);
            if (oProduct == null) {
                Toolkit.getDefaultToolkit().beep();
                JOptionPane.showMessageDialog(null,
                    sCode + " - " + com.openbravo.pos.forms.AppLocal.getIntString("message.noproduct"), "Check", JOptionPane.WARNING_MESSAGE);
                stateToZero();
            } else {
                incProduct(oProduct);
            }
        } catch (BasicException eData) {
            stateToZero();
            new MessageInf(eData).show(panel);
        }
    }

    public void incProductByCodePrice(String sCode, double dPriceSell) {
        try {
            ProductInfoExt oProduct = dlSales.getProductInfoByCode(sCode);
            if (oProduct == null) {
                Toolkit.getDefaultToolkit().beep();
                new MessageInf(com.openbravo.data.gui.MessageInf.SGN_WARNING, com.openbravo.pos.forms.AppLocal.getIntString("message.noproduct")).show(panel);
                stateToZero();
            } else {
                if (panel.isTaxesIncluded()) {
                    TaxInfo tax = panel.getTaxesLogic().getTaxInfo(oProduct.getTaxCategoryID(), panel.getTicket().getCustomer());
                    panel.addTicketLine(oProduct, 1.0, dPriceSell / (1.0 + tax.getRate()));
                } else {
                    panel.addTicketLine(oProduct, 1.0, dPriceSell);
                }
            }
        } catch (BasicException eData) {
            stateToZero();
            new MessageInf(eData).show(panel);
        }
    }

    public void incProduct(ProductInfoExt prod) {
        if (prod.isScale() && app.getDeviceScale().existsScale()) {
            try {
                Double value = app.getDeviceScale().readWeight();
                if (value != null) {
                    incProduct(value, prod);
                }
            } catch (ScaleException e) {
                Toolkit.getDefaultToolkit().beep();
                new MessageInf(com.openbravo.data.gui.MessageInf.SGN_WARNING, com.openbravo.pos.forms.AppLocal.getIntString("message.noweight"), e).show(panel);
                stateToZero();
            }
        } else {
            if (!prod.isVprice()) {
                incProduct(1.0, prod);
            } else {
                Toolkit.getDefaultToolkit().beep();
                JOptionPane.showMessageDialog(null,
                    com.openbravo.pos.forms.AppLocal.getIntString("message.novprice"));
            }
        }
    }

    public void incProduct(double dPor, ProductInfoExt prod) {
        if (prod.isVprice()) {
            panel.addTicketLine(prod, panel.getPorValue(), panel.getInputValue());
        } else {
            panel.addTicketLine(prod, dPor, prod.getPriceSell());
        }
    }

    public void buttonTransition(ProductInfoExt prod) {
        if (panel.getNumberStatusInput() == NUMBERZERO && panel.getNumberStatusPor() == NUMBERZERO) {
            incProduct(prod);
        } else if (panel.getNumberStatusInput() == NUMBERVALID && panel.getNumberStatusPor() == NUMBERZERO) {
            incProduct(panel.getInputValue(), prod);
        } else if (prod.isVprice()) {
            panel.addTicketLine(prod, panel.getPorValue(), panel.getInputValue());
        } else {
            Toolkit.getDefaultToolkit().beep();
        }
    }

    public void stateTransition(char cTrans) {
        if ((cTrans == '\n') || (cTrans == '?')) {
            if (panel.getBarcode().length() > 0) {
                String sCode = panel.getBarcode().toString();
                if (sCode.startsWith("c")) {
                    try {
                        CustomerInfoExt newcustomer = dlSales.findCustomerExt(sCode);
                        if (newcustomer == null) {
                            Toolkit.getDefaultToolkit().beep();
                            new MessageInf(com.openbravo.data.gui.MessageInf.SGN_WARNING, com.openbravo.pos.forms.AppLocal.getIntString("message.nocustomer")).show(panel);
                        } else {
                            panel.getTicket().setCustomer(newcustomer);
                            panel.setTicketIdText(panel.getTicket().getName(panel.getTicketExt()));
                        }
                    } catch (BasicException e) {
                        Toolkit.getDefaultToolkit().beep();
                        new MessageInf(com.openbravo.data.gui.MessageInf.SGN_WARNING, com.openbravo.pos.forms.AppLocal.getIntString("message.nocustomer"), e).show(panel);
                    }
                    stateToZero();
                } else if (sCode.startsWith(";")) {
                    stateToZero();
                } else if ((sCode.length() == 13) || (sCode.length() == 8) || (sCode.startsWith("2") || sCode.startsWith("02"))) {
                    try {
                        ProductInfoExt oProduct = dlSales.getProductInfoByCode(sCode);
                        if (oProduct == null) {
                            Toolkit.getDefaultToolkit().beep();
                            JOptionPane.showMessageDialog(null,
                                sCode + " - " + com.openbravo.pos.forms.AppLocal.getIntString("message.noproduct"),
                                "Check", JOptionPane.WARNING_MESSAGE);
                            stateToZero();
                        } else {
                            oProduct.setProperty("product.barcode", sCode);
                            double dPriceSell = oProduct.getPriceSell();
                            double weight = 1.0;
                            String sVariableTypePrefix = sCode.substring(0, 2);
                            String sVariableNum;
                            if (sCode.length() > 8) {
                                sVariableNum = sCode.substring(8, 12);
                            } else {
                                sVariableNum = null;
                            }
                            if (sVariableTypePrefix.equals("20")) {
                                dPriceSell = Double.parseDouble(sVariableNum) / 100;
                            } else if (sVariableTypePrefix.equals("21")) {
                                dPriceSell = Double.parseDouble(sVariableNum) / 10;
                            } else if (sVariableTypePrefix.equals("22")) {
                                dPriceSell = Double.parseDouble(sVariableNum);
                            } else if (sVariableTypePrefix.equals("23")) {
                                weight = Double.parseDouble(sVariableNum) / 1000;
                            } else if (sVariableTypePrefix.equals("24")) {
                                weight = Double.parseDouble(sVariableNum) / 100;
                            } else if (sVariableTypePrefix.equals("25")) {
                                weight = Double.parseDouble(sVariableNum) / 10;
                            } else if (sVariableTypePrefix.equals("28")) {
                                sVariableNum = sCode.substring(7, 12);
                                dPriceSell = Double.parseDouble(sVariableNum) / 100;
                            }
                            if ((sVariableTypePrefix.equals("20")) || (sVariableTypePrefix.equals("21")) || (sVariableTypePrefix.equals("22"))) {
                                TaxInfo tax = panel.getTaxesLogic().getTaxInfo(oProduct.getTaxCategoryID(), panel.getTicket().getCustomer());
                                dPriceSell /= (1.0 + tax.getRate());
                                oProduct.setProperty("product.price", Double.toString(dPriceSell));
                            } else if ((sVariableTypePrefix.equals("23")) || (sVariableTypePrefix.equals("24")) || (sVariableTypePrefix.equals("25"))) {
                                oProduct.setProperty("product.weight", Double.toString(weight));
                            } else if (sVariableTypePrefix.equals("28")) {
                                TaxInfo tax = panel.getTaxesLogic().getTaxInfo(oProduct.getTaxCategoryID(), panel.getTicket().getCustomer());
                                dPriceSell /= (1.0 + tax.getRate());
                                oProduct.setProperty("product.price", Double.toString(dPriceSell));
                                weight = -1.0;
                            }
                            if (panel.isTaxesIncluded()) {
                                TaxInfo tax = panel.getTaxesLogic().getTaxInfo(oProduct.getTaxCategoryID(), panel.getTicket().getCustomer());
                                panel.addTicketLine(oProduct, weight, dPriceSell / (1.0 + tax.getRate()));
                            } else {
                                panel.addTicketLine(oProduct, weight, dPriceSell);
                            }
                        }
                    } catch (BasicException eData) {
                        stateToZero();
                        new MessageInf(eData).show(panel);
                    }
                } else {
                    incProductByCode(sCode);
                }
            } else {
                Toolkit.getDefaultToolkit().beep();
            }
        } else {
            panel.getBarcode().append(cTrans);
            if (cTrans == '\u007f') {
                stateToZero();
            } else if ((cTrans == '0') && (panel.getNumberStatus() == NUMBER_INPUTZERO)) {
                panel.setPriceText("0");
            } else if ((cTrans >= '1' && cTrans <= '9') && (panel.getNumberStatus() == NUMBER_INPUTZERO)) {
                if (!panel.isPriceWith00()) {
                    panel.setPriceText(Character.toString(cTrans));
                } else {
                    panel.setPriceText(setTempjPrice(Character.toString(cTrans)));
                }
                panel.setNumberStatus(NUMBER_INPUTINT);
                panel.setNumberStatusInput(NUMBERVALID);
            } else if ((cTrans >= '0' && cTrans <= '9') && (panel.getNumberStatus() == NUMBER_INPUTINT)) {
                if (!panel.isPriceWith00()) {
                    panel.setPriceText(panel.getPriceText() + cTrans);
                } else {
                    panel.setPriceText(setTempjPrice(panel.getPriceText() + cTrans));
                }
            } else if (cTrans == '.' && panel.getNumberStatus() == NUMBER_INPUTZERO && !panel.isPriceWith00()) {
                panel.setPriceText("0.");
                panel.setNumberStatus(NUMBER_INPUTZERODEC);
            } else if (cTrans == '.' && panel.getNumberStatus() == NUMBER_INPUTZERO) {
                panel.setPriceText("");
                panel.setNumberStatus(NUMBER_INPUTZERO);
            } else if (cTrans == '.' && panel.getNumberStatus() == NUMBER_INPUTINT && !panel.isPriceWith00()) {
                panel.setPriceText(panel.getPriceText() + ".");
                panel.setNumberStatus(NUMBER_INPUTDEC);
            } else if (cTrans == '.' && panel.getNumberStatus() == NUMBER_INPUTINT) {
                if (!panel.isPriceWith00()) {
                    panel.setPriceText(panel.getPriceText() + "00");
                } else {
                    panel.setPriceText(setTempjPrice(panel.getPriceText() + "00"));
                }
                panel.setNumberStatus(NUMBER_INPUTINT);
            } else if ((cTrans == '0') && (panel.getNumberStatus() == NUMBER_INPUTZERODEC || panel.getNumberStatus() == NUMBER_INPUTDEC)) {
                if (!panel.isPriceWith00()) {
                    panel.setPriceText(panel.getPriceText() + cTrans);
                } else {
                    panel.setPriceText(setTempjPrice(panel.getPriceText() + cTrans));
                }
            } else if ((cTrans >= '1' && cTrans <= '9') && (panel.getNumberStatus() == NUMBER_INPUTZERODEC || panel.getNumberStatus() == NUMBER_INPUTDEC)) {
                panel.setPriceText(panel.getPriceText() + cTrans);
                panel.setNumberStatus(NUMBER_INPUTDEC);
                panel.setNumberStatusInput(NUMBERVALID);
            } else if (cTrans == '*' && (panel.getNumberStatus() == NUMBER_INPUTINT || panel.getNumberStatus() == NUMBER_INPUTDEC)) {
                panel.setPorText("x");
                panel.setNumberStatus(NUMBER_PORZERO);
            } else if (cTrans == '*' && (panel.getNumberStatus() == NUMBER_INPUTZERO || panel.getNumberStatus() == NUMBER_INPUTZERODEC)) {
                panel.setPriceText("0");
                panel.setPorText("x");
                panel.setNumberStatus(NUMBER_PORZERO);
            } else if ((cTrans == '0') && (panel.getNumberStatus() == NUMBER_PORZERO)) {
                panel.setPorText("x0");
            } else if ((cTrans >= '1' && cTrans <= '9') && (panel.getNumberStatus() == NUMBER_PORZERO)) {
                panel.setPorText("x" + Character.toString(cTrans));
                panel.setNumberStatus(NUMBER_PORINT);
                panel.setNumberStatusPor(NUMBERVALID);
            } else if ((cTrans >= '0' && cTrans <= '9') && (panel.getNumberStatus() == NUMBER_PORINT)) {
                panel.setPorText(panel.getPorText() + cTrans);
            } else if (cTrans == '.' && panel.getNumberStatus() == NUMBER_PORZERO && !panel.isPriceWith00()) {
                panel.setPorText("x0.");
                panel.setNumberStatus(NUMBER_PORZERODEC);
            } else if (cTrans == '.' && panel.getNumberStatus() == NUMBER_PORZERO) {
                panel.setPorText("x");
                panel.setNumberStatus(NUMBERVALID);
            } else if (cTrans == '.' && panel.getNumberStatus() == NUMBER_PORINT && !panel.isPriceWith00()) {
                panel.setPorText(panel.getPorText() + ".");
                panel.setNumberStatus(NUMBER_PORDEC);
            } else if (cTrans == '.' && panel.getNumberStatus() == NUMBER_PORINT) {
                panel.setPorText(panel.getPorText() + "00");
                panel.setNumberStatus(NUMBERVALID);
            } else if ((cTrans == '0') && (panel.getNumberStatus() == NUMBER_PORZERODEC || panel.getNumberStatus() == NUMBER_PORDEC)) {
                panel.setPorText(panel.getPorText() + cTrans);
            } else if ((cTrans >= '1' && cTrans <= '9') && (panel.getNumberStatus() == NUMBER_PORZERODEC || panel.getNumberStatus() == NUMBER_PORDEC)) {
                panel.setPorText(panel.getPorText() + cTrans);
                panel.setNumberStatus(NUMBER_PORDEC);
                panel.setNumberStatusPor(NUMBERVALID);
            } else if (cTrans == '\u00a7' && panel.getNumberStatusInput() == NUMBERVALID && panel.getNumberStatusPor() == NUMBERZERO) {
                if (app.getDeviceScale().existsScale() && app.getAppUserView().getUser().hasPermission("sales.EditLines")) {
                    try {
                        Double value = app.getDeviceScale().readWeight();
                        if (value != null) {
                            ProductInfoExt product = panel.getInputProduct();
                            panel.addTicketLine(product, value, product.getPriceSell());
                        }
                    } catch (ScaleException e) {
                        Toolkit.getDefaultToolkit().beep();
                        new MessageInf(com.openbravo.data.gui.MessageInf.SGN_WARNING, com.openbravo.pos.forms.AppLocal.getIntString("message.noweight"), e).show(panel);
                        stateToZero();
                    }
                } else {
                    Toolkit.getDefaultToolkit().beep();
                }
            } else if (cTrans == '\u00a7' && panel.getNumberStatusInput() == NUMBERZERO && panel.getNumberStatusPor() == NUMBERZERO) {
                int i = panel.getTicketLines().getSelectedIndex();
                if (i < 0) {
                    Toolkit.getDefaultToolkit().beep();
                } else if (app.getDeviceScale().existsScale()) {
                    try {
                        Double value = app.getDeviceScale().readWeight();
                        if (value != null) {
                            TicketLineInfo newline = new TicketLineInfo(panel.getTicket().getLine(i));
                            newline.setMultiply(value);
                            newline.setPrice(Math.abs(newline.getPrice()));
                            panel.paintTicketLine(i, newline);
                        }
                    } catch (ScaleException e) {
                        Toolkit.getDefaultToolkit().beep();
                        new MessageInf(com.openbravo.data.gui.MessageInf.SGN_WARNING, com.openbravo.pos.forms.AppLocal.getIntString("message.noweight"), e).show(panel);
                        stateToZero();
                    }
                } else {
                    Toolkit.getDefaultToolkit().beep();
                }
            } else if (cTrans == '+' && panel.getNumberStatusInput() == NUMBERZERO && panel.getNumberStatusPor() == NUMBERZERO) {
                int i = panel.getTicketLines().getSelectedIndex();
                if (i < 0) {
                    Toolkit.getDefaultToolkit().beep();
                } else {
                    TicketLineInfo newline = new TicketLineInfo(panel.getTicket().getLine(i));
                    if (panel.getTicket().getTicketType() == TicketInfo.RECEIPT_REFUND) {
                        newline.setMultiply(newline.getMultiply() - 1.0);
                        panel.paintTicketLine(i, newline);
                    } else {
                        newline.setMultiply(newline.getMultiply() + 1.0);
                        panel.paintTicketLine(i, newline);
                    }
                }
            } else if (cTrans == '-' && panel.getNumberStatusInput() == NUMBERZERO && panel.getNumberStatusPor() == NUMBERZERO && app.getAppUserView().getUser().hasPermission("sales.EditLines")) {
                int i = panel.getTicketLines().getSelectedIndex();
                if (i < 0) {
                    Toolkit.getDefaultToolkit().beep();
                } else {
                    TicketLineInfo newline = new TicketLineInfo(panel.getTicket().getLine(i));
                    if (panel.getTicket().getTicketType() == TicketInfo.RECEIPT_REFUND) {
                        newline.setMultiply(newline.getMultiply() + 1.0);
                        if (newline.getMultiply() >= 0) {
                            panel.removeTicketLine(i);
                        } else {
                            panel.paintTicketLine(i, newline);
                        }
                    } else {
                        newline.setMultiply(newline.getMultiply() - 1.0);
                        if (newline.getMultiply() <= 0.0) {
                            panel.removeTicketLine(i);
                        } else {
                            panel.paintTicketLine(i, newline);
                        }
                    }
                }
            } else if (cTrans == '+' && panel.getNumberStatusInput() == NUMBERZERO && panel.getNumberStatusPor() == NUMBERVALID) {
                int i = panel.getTicketLines().getSelectedIndex();
                if (i < 0) {
                    Toolkit.getDefaultToolkit().beep();
                } else {
                    double dPor = panel.getPorValue();
                    TicketLineInfo newline = new TicketLineInfo(panel.getTicket().getLine(i));
                    if (panel.getTicket().getTicketType() == TicketInfo.RECEIPT_REFUND) {
                        newline.setMultiply(-dPor);
                        newline.setPrice(Math.abs(newline.getPrice()));
                        panel.paintTicketLine(i, newline);
                    } else {
                        newline.setMultiply(dPor);
                        newline.setPrice(Math.abs(newline.getPrice()));
                        panel.paintTicketLine(i, newline);
                    }
                }
            } else if (cTrans == '-' && panel.getNumberStatusInput() == NUMBERZERO && panel.getNumberStatusPor() == NUMBERVALID && app.getAppUserView().getUser().hasPermission("sales.EditLines")) {
                int i = panel.getTicketLines().getSelectedIndex();
                if (i < 0) {
                    Toolkit.getDefaultToolkit().beep();
                } else {
                    double dPor = panel.getPorValue();
                    TicketLineInfo newline = new TicketLineInfo(panel.getTicket().getLine(i));
                    if (panel.getTicket().getTicketType() == TicketInfo.RECEIPT_NORMAL) {
                        newline.setMultiply(dPor);
                        newline.setPrice(-Math.abs(newline.getPrice()));
                        panel.paintTicketLine(i, newline);
                    }
                }
            } else if (cTrans == '+' && panel.getNumberStatusInput() == NUMBERVALID && panel.getNumberStatusPor() == NUMBERZERO && app.getAppUserView().getUser().hasPermission("sales.EditLines")) {
                ProductInfoExt product = panel.getInputProduct();
                panel.addTicketLine(product, 1.0, product.getPriceSell());
                panel.getJEditLine().doClick();
            } else if (cTrans == '-' && panel.getNumberStatusInput() == NUMBERVALID && panel.getNumberStatusPor() == NUMBERZERO && app.getAppUserView().getUser().hasPermission("sales.EditLines")) {
                ProductInfoExt product = panel.getInputProduct();
                panel.addTicketLine(product, 1.0, -product.getPriceSell());
            } else if (cTrans == '+' && panel.getNumberStatusInput() == NUMBERVALID && panel.getNumberStatusPor() == NUMBERVALID && app.getAppUserView().getUser().hasPermission("sales.EditLines")) {
                ProductInfoExt product = panel.getInputProduct();
                panel.addTicketLine(product, panel.getPorValue(), product.getPriceSell());
            } else if (cTrans == '-' && panel.getNumberStatusInput() == NUMBERVALID && panel.getNumberStatusPor() == NUMBERVALID && app.getAppUserView().getUser().hasPermission("sales.EditLines")) {
                ProductInfoExt product = panel.getInputProduct();
                panel.addTicketLine(product, panel.getPorValue(), -product.getPriceSell());
            } else if (cTrans == ' ' || cTrans == '=') {
                if (panel.getTicket().getLinesCount() > 0) {
                    if (panel.closeTicket(panel.getTicket(), panel.getTicketExt())) {
                        panel.getTicketsBag().deleteTicket();
                        String autoLogoff = panel.getApp().getProperties().getProperty("till.autoLogoff");
                        if (autoLogoff != null) {
                            if (autoLogoff.equals("true")) {
                                if ("restaurant".equals(panel.getApp().getProperties().getProperty("machine.ticketsbag")) &&
                                        ("true".equals(panel.getApp().getProperties().getProperty("till.autoLogoffrestaurant")))) {
                                    panel.deactivate();
                                    panel.setActiveTicket(null, null);
                                } else {
                                    ((com.openbravo.pos.forms.JRootApp) panel.getApp()).closeAppView();
                                }
                            }
                        }
                    } else {
                        panel.refreshTicket();
                    }
                } else {
                    Toolkit.getDefaultToolkit().beep();
                }
            }
        }
    }

    private String setTempjPrice(String jPrice) {
        jPrice = jPrice.replace(".", "");
        long tempL = Long.parseLong(jPrice);
        jPrice = Long.toString(tempL);
        while (jPrice.length() < 3) {
            jPrice = "0" + jPrice;
        }
        return (jPrice.length() <= 2) ? jPrice : (new StringBuffer(jPrice).insert(jPrice.length() - 2, ".").toString());
    }
}
