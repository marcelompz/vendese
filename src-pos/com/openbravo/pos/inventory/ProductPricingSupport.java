package com.openbravo.pos.inventory;

import com.openbravo.basic.BasicException;
import com.openbravo.data.gui.ComboBoxValModel;
import com.openbravo.format.Formats;
import com.openbravo.pos.sales.TaxesLogic;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;

/**
 * Estado y calculos de precios/impuestos del editor de productos.
 */
class ProductPricingSupport {

    private final ProductsEditorForm form;
    private final ProductsEditor editor;
    private final ProductPricingCalculator pricingCalc = new ProductPricingCalculator();
    private TaxesLogic taxeslogic;
    private ComboBoxValModel taxcatmodel;
    private Object pricesell;
    private boolean priceselllock = false;

    ProductPricingSupport(ProductsEditorForm form, ProductsEditor editor) {
        this.form = form;
        this.editor = editor;
    }

    void setTaxesLogic(TaxesLogic taxeslogic) {
        this.taxeslogic = taxeslogic;
    }

    void setTaxCategoryModel(ComboBoxValModel taxcatmodel) {
        this.taxcatmodel = taxcatmodel;
    }

    Object getPriceSell() {
        return pricesell;
    }

    void installListeners() {
        FieldsManager fm = new FieldsManager();
        form.m_jPriceBuy.getDocument().addDocumentListener(fm);
        form.m_jPriceSell.getDocument().addDocumentListener(new PriceSellManager());
        form.m_jTax.addActionListener(fm);

        form.m_jPriceSellTax.getDocument().addDocumentListener(new PriceTaxManager());
        form.m_jmargin.getDocument().addDocumentListener(new MarginManager());
        form.m_jGrossProfit.getDocument().addDocumentListener(new MarginManager());
    }

    void recalculate() {
        calculateMargin();
        calculatePriceSellTax();
        calculateGP();
    }

    private void calculateMargin() {

        if (!editor.reportlock) {
            editor.reportlock = true;

            Double dPriceBuy = readCurrency(form.m_jPriceBuy.getText());
            Double dPriceSell = (Double) pricesell;
            Double margin = pricingCalc.calculateMargin(dPriceBuy, dPriceSell);
            form.m_jmargin.setText(margin == null ? null : Formats.PERCENT.formatValue(margin));
            editor.reportlock = false;
        }
    }

    private void calculatePriceSellTax() {

        if (!editor.reportlock) {
            editor.reportlock = true;

            Double dPriceSell = (Double) pricesell;
            if (dPriceSell == null) {
                form.m_jPriceSellTax.setText(null);
            } else {
                form.m_jPriceSellTax.setText(Formats.CURRENCY.formatValue(
                        pricingCalc.calculatePriceSellTax(dPriceSell, getSelectedTaxRate())));
            }
            editor.reportlock = false;
        }
    }

    private void calculateGP() {

        if (!editor.reportlock) {
            editor.reportlock = true;

            Double dPriceBuy = readCurrency(form.m_jPriceBuy.getText());
            Double dPriceSell = (Double) pricesell;
            Double grossProfit = pricingCalc.calculateGrossProfit(dPriceBuy, dPriceSell);
            form.m_jGrossProfit.setText(grossProfit == null
                    ? null : Formats.PERCENT.formatValue(grossProfit));
            editor.reportlock = false;
        }
    }

    private void calculatePriceSellfromMargin() {

        if (!editor.reportlock) {
            editor.reportlock = true;

            Double dPriceBuy = readCurrency(form.m_jPriceBuy.getText());
            Double dMargin = readPercent(form.m_jmargin.getText());

            setPriceSell(pricingCalc.calculatePriceSellFromMargin(dPriceBuy, dMargin));

            editor.reportlock = false;
        }
    }

    private void calculatePriceSellfromPST() {

        if (!editor.reportlock) {
            editor.reportlock = true;

            Double dPriceSellTax = readCurrency(form.m_jPriceSellTax.getText());

            setPriceSell(pricingCalc.calculatePriceSellFromPST(
                    dPriceSellTax,
                    getSelectedTaxRate()));

            editor.reportlock = false;
        }
    }

    /**
     * Devuelve la tasa del impuesto seleccionado. Antes de activate() el
     * editor aun no tiene TaxesLogic ni el modelo de categorias de impuesto,
     * y writeValueEOF() puede recalcular sin fallar.
     */
    private double getSelectedTaxRate() {
        if (taxeslogic == null || taxcatmodel == null) {
            return 0.0;
        }
        Object selected = taxcatmodel.getSelectedItem();
        if (!(selected instanceof TaxCategoryInfo)) {
            return 0.0;
        }
        return taxeslogic.getTaxRate((TaxCategoryInfo) selected);
    }

    void setPriceSell(Object value) {

        if (!priceselllock) {
            priceselllock = true;
            pricesell = value;
            form.m_jPriceSell.setText(Formats.CURRENCY.formatValue(pricesell));
            priceselllock = false;
        }
    }

    private class PriceSellManager implements DocumentListener {
        @Override
        public void changedUpdate(DocumentEvent e) {
            if (!priceselllock) {
                priceselllock = true;
                pricesell = readCurrency(form.m_jPriceSell.getText());
                priceselllock = false;
            }
            calculateMargin();
            calculatePriceSellTax();
            calculateGP();
        }
        @Override
        public void insertUpdate(DocumentEvent e) {
            if (!priceselllock) {
                priceselllock = true;
                pricesell = readCurrency(form.m_jPriceSell.getText());
                priceselllock = false;
            }
            calculateMargin();
            calculatePriceSellTax();
            calculateGP();
        }
        @Override
        public void removeUpdate(DocumentEvent e) {
            if (!priceselllock) {
                priceselllock = true;
                pricesell = readCurrency(form.m_jPriceSell.getText());
                priceselllock = false;
            }
            calculateMargin();
            calculatePriceSellTax();
            calculateGP();
        }
    }

    private class FieldsManager implements DocumentListener, ActionListener {
        @Override
        public void changedUpdate(DocumentEvent e) {
            calculateMargin();
            calculatePriceSellTax();
            calculateGP();
        }
        @Override
        public void insertUpdate(DocumentEvent e) {
            calculateMargin();
            calculatePriceSellTax();
            calculateGP();
        }
        @Override
        public void removeUpdate(DocumentEvent e) {
            calculateMargin();
            calculatePriceSellTax();
            calculateGP();
        }
        @Override
        public void actionPerformed(ActionEvent e) {
            calculateMargin();
            calculatePriceSellTax();
            calculateGP();
        }
    }

    private class PriceTaxManager implements DocumentListener {
        @Override
        public void changedUpdate(DocumentEvent e) {
            calculatePriceSellfromPST();
            calculateMargin();
            calculateGP();
        }
        @Override
        public void insertUpdate(DocumentEvent e) {
            calculatePriceSellfromPST();
            calculateMargin();
            calculateGP();
        }
        @Override
        public void removeUpdate(DocumentEvent e) {
            calculatePriceSellfromPST();
            calculateMargin();
            calculateGP();
        }
    }

    private class MarginManager implements DocumentListener {
        @Override
        public void changedUpdate(DocumentEvent e) {
            calculatePriceSellfromMargin();
            calculatePriceSellTax();
            calculateGP();
        }
        @Override
        public void insertUpdate(DocumentEvent e) {
            calculatePriceSellfromMargin();
            calculatePriceSellTax();
            calculateGP();
        }
        @Override
        public void removeUpdate(DocumentEvent e) {
            calculatePriceSellfromMargin();
            calculatePriceSellTax();
            calculateGP();
        }
    }

    private static Double readCurrency(String sValue) {
        try {
            return (Double) Formats.CURRENCY.parseValue(sValue);
        } catch (BasicException e) {
            return null;
        }
    }

    private static Double readPercent(String sValue) {
        try {
            return (Double) Formats.PERCENT.parseValue(sValue);
        } catch (BasicException e) {
            return null;
        }
    }
}
