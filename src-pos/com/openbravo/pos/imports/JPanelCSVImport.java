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
//    CSV Import Panel added by JDL - February 2013
//    Additonal library required - javacsv
package com.openbravo.pos.imports;

import com.openbravo.basic.BasicException;
import com.openbravo.data.gui.ComboBoxValModel;
import com.openbravo.data.loader.IKeyed;
import com.openbravo.data.loader.Session;
import com.openbravo.pos.forms.*;
import com.openbravo.pos.sales.TaxesLogic;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.awt.event.FocusAdapter;
import java.awt.event.FocusEvent;
import java.awt.event.ItemEvent;
import java.awt.event.ItemListener;
import java.io.File;
import java.io.IOException;
import java.beans.PropertyChangeEvent;
import java.beans.PropertyChangeListener;
import java.util.ArrayList;
import java.util.logging.Level;
import java.util.logging.Logger;
import javax.swing.*;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.filechooser.FileNameExtensionFilter;

public class JPanelCSVImport extends JPanelCSVImportForm implements JPanelView {

    private CsvImportWorker currentWorker;

    public JPanelCSVImport(AppView oApp) {
        this(oApp.getProperties());
    }

    public JPanelCSVImport(AppProperties props) {
        initComponents();

        try {
            session = AppViewConnection.createSession(props);
        } catch (BasicException e) {
            Logger.getLogger(JPanelCSVImport.class.getName()).log(Level.SEVERE, null, e);
        }

        csvImportService = new CsvImportService(session);

        lastFolder = props.getProperty("CSV.last_folder");
        configFile = props.getConfigFile();

        documentListener = new DocumentListener() {
            @Override
            public void changedUpdate(DocumentEvent documentEvent) {
                updateHeaderReadButton();
            }

            @Override
            public void insertUpdate(DocumentEvent documentEvent) {
                updateHeaderReadButton();
            }

            @Override
            public void removeUpdate(DocumentEvent documentEvent) {
                updateHeaderReadButton();
            }
        };
        jFileName.getDocument().addDocumentListener(documentListener);
    }

    private void updateHeaderReadButton() {
        String fileName = jFileName.getText();
        jHeaderRead.setEnabled(fileName != null && !fileName.trim().isEmpty());
    }

    @Override
    public String getTitle() {
        return AppLocal.getIntString("Menu.CSVImport");
    }

    @Override
    public JComponent getComponent() {
        return this;
    }

    @Override
    public void activate() throws BasicException {
        csvImportService.initializeTaxesAndCategories();

        // Get tax details and logic
        taxCatModel = new ComboBoxValModel(csvImportService.getDlSales().getTaxCategoriesList().list());
        jComboTax.setModel(taxCatModel);

        // Get categories list
        categoryModel = new ComboBoxValModel(csvImportService.getDlSales().getCategoriesList().list());
        categoryModel.add("[ REJECT ITEMS WITH BAD CATEGORIES ]");
        jComboDefaultCategory.setModel(categoryModel);

        // Set the column delimiter
        jComboSeparator.removeAllItems();
        jComboSeparator.addItem(",");
        jComboSeparator.addItem(";");
        jComboSeparator.addItem("~");
        jComboSeparator.addItem("^");
    }

    private JComboBox[] importCombos() {
        return new JComboBox[] { jComboReference, jComboName, jComboBarcode, jComboBuy, jComboSell, jComboCategory };
    }

    public void resetFields() {
        for (JComboBox combo : importCombos()) {
            combo.removeAllItems();
            combo.setEnabled(false);
        }
        jComboDefaultCategory.setEnabled(false);
        jComboTax.setEnabled(false);
        jImport.setEnabled(false);
        jHeaderRead.setEnabled(false);
        jCheckInCatalogue.setSelected(false);
        jCheckInCatalogue.setEnabled(false);
        jCheckSellIncTax.setSelected(false);
        jCheckSellIncTax.setEnabled(false);
        jFileName.setText(null);
        csvFileName = "";
        jTextNew.setText("");
        jTextUpdate.setText("");
        jTextInvalid.setText("");
        jTextMissing.setText("");
        jTextNoChange.setText("");
        jTextRecords.setText("");
        jTextBadPrice.setText("");
        jTextBadCats.setText("");
        headers.clear();
        if (jProgress != null) {
            jProgress.setVisible(false);
            jProgress.setValue(0);
        }
        if (jCancel != null) {
            jCancel.setEnabled(false);
        }
        currentWorker = null;
    }

    public void checkFieldMapping() {
        boolean ready = hasSelection(jComboReference) && hasSelection(jComboName)
                && hasSelection(jComboBarcode) && hasSelection(jComboBuy)
                && hasSelection(jComboSell) && hasSelection(jComboCategory)
                && categoryModel != null && categoryModel.getSelectedItem() != null;
        jImport.setEnabled(ready);
    }

    private static boolean hasSelection(JComboBox combo) {
        Object selected = combo.getSelectedItem();
        return selected != null && !selected.toString().trim().isEmpty();
    }

    private static String selectedId(ComboBoxValModel model) {
        if (model == null) {
            return "";
        }
        Object selected = model.getSelectedItem();
        if (selected == null) {
            return "";
        }
        if (selected instanceof IKeyed) {
            Object key = ((IKeyed) selected).getKey();
            return key == null ? "" : key.toString();
        }
        return selected.toString();
    }

    @Override
    public boolean deactivate() {
        resetFields();
        return true;
    }

    protected void jHeaderReadActionPerformed(ActionEvent evt) {
        try {
            char delimiter = ((String) jComboSeparator.getSelectedItem()).charAt(0);
            CsvImportService.CsvImportResult result = csvImportService.readHeaders(jFileName.getText(), delimiter);
            if (result.success) {
                headerInfo = (CsvImportService.HeaderInfo) result.data;
                populateHeaderCombos(headerInfo.headers);
                jTextRecords.setText(Integer.toString(headerInfo.rowCount));
            } else {
                JOptionPane.showMessageDialog(this, result.errorMessage, "Error", JOptionPane.WARNING_MESSAGE);
            }
        } catch (IOException ex) {
            Logger.getLogger(JPanelCSVImport.class.getName()).log(Level.SEVERE, null, ex);
            JOptionPane.showMessageDialog(this,
                    "No se pudo leer el archivo CSV: " + ex.getMessage(),
                    "Importar CSV", JOptionPane.WARNING_MESSAGE);
        }
    }

    private void populateHeaderCombos(String[] headerArray) {
        headers.clear();
        headers.add("");
        for (JComboBox combo : importCombos()) {
            combo.removeAllItems();
            combo.addItem("");
        }
        for (String header : headerArray) {
            for (JComboBox combo : importCombos()) {
                combo.addItem(header);
            }
            headers.add(header);
        }

        enableCheckBoxes();
    }

    private void enableCheckBoxes() {
        jHeaderRead.setEnabled(false);
        jImport.setEnabled(false);
        for (JComboBox combo : importCombos()) {
            combo.setEnabled(true);
        }
        jComboDefaultCategory.setEnabled(true);
        jComboTax.setEnabled(true);
        jCheckInCatalogue.setEnabled(true);
        jCheckSellIncTax.setEnabled(true);
    }

    protected void jImportActionPerformed(ActionEvent evt) {
        jImport.setEnabled(false);

        try {
            char delimiter = ((String) jComboSeparator.getSelectedItem()).charAt(0);
            String defaultCategoryId = selectedId(categoryModel);
            String taxCategoryId = selectedId(taxCatModel);

            final CsvImportWorker worker = CsvImportWorker.create(
                csvImportService, jFileName.getText(), delimiter,
                (String) jComboReference.getSelectedItem(),
                (String) jComboName.getSelectedItem(),
                (String) jComboBarcode.getSelectedItem(),
                (String) jComboBuy.getSelectedItem(),
                (String) jComboSell.getSelectedItem(),
                (String) jComboCategory.getSelectedItem(),
                defaultCategoryId,
                jCheckInCatalogue.isSelected(),
                jCheckSellIncTax.isSelected(),
                taxCategoryId
            );
            currentWorker = worker;
            jProgress.setValue(0);
            jProgress.setStringPainted(true);
            jProgress.setVisible(true);
            jCancel.setEnabled(true);
            jCancel.setText("Cancelar");

            worker.addPropertyChangeListener(new PropertyChangeListener() {
                @Override
                public void propertyChange(PropertyChangeEvent e) {
                    if ("progress".equals(e.getPropertyName())) {
                        Object value = e.getNewValue();
                        if (value instanceof Integer) {
                            jProgress.setValue(((Integer) value).intValue());
                        }
                    } else if ("state".equals(e.getPropertyName())
                            && e.getNewValue() == SwingWorker.StateValue.DONE) {
                        try {
                            CsvImportService.CsvImportResult result = worker.get();
                            procesarResultado(result);
                        } catch (Exception ex) {
                            Logger.getLogger(JPanelCSVImport.class.getName()).log(Level.SEVERE, null, ex);
                            JOptionPane.showMessageDialog(JPanelCSVImport.this,
                                    "Error durante la importacion: " + ex.getMessage(),
                                    "Importar CSV", JOptionPane.WARNING_MESSAGE);
                            checkFieldMapping();
                        } finally {
                            currentWorker = null;
                            jProgress.setVisible(false);
                            jCancel.setEnabled(false);
                        }
                    }
                }
            });
            worker.execute();
        } catch (Exception ex) {
            Logger.getLogger(JPanelCSVImport.class.getName()).log(Level.SEVERE, null, ex);
            checkFieldMapping();
            jProgress.setVisible(false);
            jCancel.setEnabled(false);
            currentWorker = null;
        }
    }

    protected void jCancelActionPerformed(ActionEvent evt) {
        if (currentWorker != null) {
            currentWorker.requestCancel();
            jCancel.setEnabled(false);
            jCancel.setText("Cancelando...");
        }
    }

    private void procesarResultado(CsvImportService.CsvImportResult result) {
        if (result.success) {
            CsvImportService.ImportStats stats = (CsvImportService.ImportStats) result.data;
            jTextNew.setText(Integer.toString(stats.newRecords));
            jTextUpdate.setText(Integer.toString(stats.priceUpdates));
            jTextInvalid.setText(Integer.toString(stats.invalidRecords));
            jTextMissing.setText(Integer.toString(stats.missingData));
            jTextNoChange.setText(Integer.toString(stats.noChanges));
            jTextBadPrice.setText(Integer.toString(stats.badPrice));
            jTextBadCats.setText(Integer.toString(stats.badCategories));
            if (stats.imageWarnings > 0) {
                JOptionPane.showMessageDialog(this,
                    stats.imageWarnings + " imagen(es) no se pudieron cargar (ruta no encontrada o archivo invalido).",
                    "Imagenes de productos", JOptionPane.WARNING_MESSAGE);
            }
        } else {
            JOptionPane.showMessageDialog(this, result.errorMessage, "Importar CSV", JOptionPane.WARNING_MESSAGE);
        }
        checkFieldMapping();
    }

    protected void jFileNameActionPerformed(ActionEvent evt) {
        jImport.setEnabled(false);
        jHeaderRead.setEnabled(true);
    }

    protected void jbtnDbDriverLibActionPerformed(ActionEvent evt) {
        resetFields();

        JFileChooser chooser = new JFileChooser(lastFolder == null ? "C:\\" : lastFolder);
        FileNameExtensionFilter filter = new FileNameExtensionFilter("csv files", "csv");
        chooser.setFileFilter(filter);
        chooser.showOpenDialog(null);
        File csvFile = chooser.getSelectedFile();
        if (csvFile == null) {
            return;
        }

        File currentFolder = chooser.getCurrentDirectory();
        if (lastFolder == null || !lastFolder.equals(currentFolder.getAbsolutePath())) {
            AppConfig csvConfig = new AppConfig(configFile);
            csvConfig.load();
            csvConfig.setProperty("CSV.last_folder", currentFolder.getAbsolutePath());
            lastFolder = currentFolder.getAbsolutePath();
            try {
                csvConfig.save();
            } catch (IOException ex) {
                Logger.getLogger(JPanelCSVImport.class.getName()).log(Level.SEVERE, null, ex);
            }
        }

        String csv = csvFile.getName();
        if (!(csv.trim().equals(""))) {
            csvFileName = csvFile.getAbsolutePath();
            jFileName.setText(csvFileName);
        }
    }

    protected void jComboDefaultCategoryActionPerformed(ActionEvent evt) {
        checkFieldMapping();
    }

    private void updateComboItems(JComboBox<Object> combo, String exclude1, String exclude2, String exclude3, String exclude4, String exclude5) {
        combo.removeAllItems();
        combo.addItem("");
        for (int i = 1; i < headers.size(); i++) {
            String h = headers.get(i);
            if (!h.equals(exclude1) && !h.equals(exclude2) && !h.equals(exclude3) && !h.equals(exclude4) && !h.equals(exclude5)) {
                combo.addItem(h);
            }
        }
    }

    protected void jComboSellFocusGained(FocusEvent evt) {
        updateComboItems(jComboSell,
            (String) jComboCategory.getSelectedItem(),
            (String) jComboReference.getSelectedItem(),
            (String) jComboName.getSelectedItem(),
            (String) jComboBuy.getSelectedItem(),
            (String) jComboBarcode.getSelectedItem());
    }

    protected void jComboSellItemStateChanged(ItemEvent evt) {
        checkFieldMapping();
    }

    protected void jComboBuyFocusGained(FocusEvent evt) {
        updateComboItems(jComboBuy,
            (String) jComboCategory.getSelectedItem(),
            (String) jComboReference.getSelectedItem(),
            (String) jComboName.getSelectedItem(),
            (String) jComboBarcode.getSelectedItem(),
            (String) jComboSell.getSelectedItem());
    }

    protected void jComboBuyItemStateChanged(ItemEvent evt) {
        checkFieldMapping();
    }

    protected void jComboNameFocusGained(FocusEvent evt) {
        updateComboItems(jComboName,
            (String) jComboCategory.getSelectedItem(),
            (String) jComboReference.getSelectedItem(),
            (String) jComboBarcode.getSelectedItem(),
            (String) jComboBuy.getSelectedItem(),
            (String) jComboSell.getSelectedItem());
    }

    protected void jComboNameItemStateChanged(ItemEvent evt) {
        checkFieldMapping();
    }

    protected void jComboBarcodeFocusGained(FocusEvent evt) {
        updateComboItems(jComboBarcode,
            (String) jComboCategory.getSelectedItem(),
            (String) jComboReference.getSelectedItem(),
            (String) jComboName.getSelectedItem(),
            (String) jComboBuy.getSelectedItem(),
            (String) jComboSell.getSelectedItem());
    }

    protected void jComboBarcodeItemStateChanged(ItemEvent evt) {
        checkFieldMapping();
    }

    protected void jComboReferenceFocusGained(FocusEvent evt) {
        updateComboItems(jComboReference,
            (String) jComboCategory.getSelectedItem(),
            (String) jComboBarcode.getSelectedItem(),
            (String) jComboName.getSelectedItem(),
            (String) jComboBuy.getSelectedItem(),
            (String) jComboSell.getSelectedItem());
    }

    protected void jComboReferenceItemStateChanged(ItemEvent evt) {
        checkFieldMapping();
    }

    protected void jComboCategoryItemStateChanged(ItemEvent evt) {
        try {
            if (evt.getStateChange() != ItemEvent.SELECTED) {
                return;
            }
            if ("[ USE DEFAULT CATEGORY ]".equals(jComboCategory.getSelectedItem())) {
                categoryModel = new ComboBoxValModel(csvImportService.getDlSales().getCategoriesList().list());
                jComboDefaultCategory.setModel(categoryModel);
            } else {
                categoryModel = new ComboBoxValModel(csvImportService.getDlSales().getCategoriesList().list());
                categoryModel.add("[ REJECT ITEMS WITH BAD CATEGORIES ]");
                jComboDefaultCategory.setModel(categoryModel);
            }
        } catch (BasicException ex) {
            Logger.getLogger(JPanelCSVImport.class.getName()).log(Level.SEVERE, null, ex);
        }
        checkFieldMapping();
    }

    protected void jComboCategoryFocusGained(FocusEvent evt) {
        jComboCategory.removeAllItems();
        jComboCategory.addItem("");
        for (int i = 1; i < headers.size(); i++) {
            String h = headers.get(i);
            if (!h.equals((String) jComboBarcode.getSelectedItem())
                    && !h.equals((String) jComboReference.getSelectedItem())
                    && !h.equals((String) jComboName.getSelectedItem())
                    && !h.equals((String) jComboBuy.getSelectedItem())
                    && !h.equals((String) jComboSell.getSelectedItem())) {
                jComboCategory.addItem(h);
            }
        }
        jComboCategory.addItem("[ USE DEFAULT CATEGORY ]");
    }

    protected void jComboDefaulrCategoryItemStateChanged(ItemEvent evt) {
    }

}
