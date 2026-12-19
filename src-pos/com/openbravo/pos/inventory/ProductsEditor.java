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

package com.openbravo.pos.inventory;

import com.openbravo.pos.ticket.TaxInfo;
import com.openbravo.basic.BasicException;
import com.openbravo.data.gui.ComboBoxValModel;
import com.openbravo.data.gui.JMessageDialog;
import com.openbravo.data.gui.MessageInf;
import com.openbravo.data.loader.SentenceList;
import com.openbravo.data.loader.Session;
import com.openbravo.data.user.DirtyManager;
import com.openbravo.data.user.EditorRecord;
import com.openbravo.format.Formats;
import com.openbravo.pos.config.PanelConfig;
import com.openbravo.pos.forms.AppConfig;
import com.openbravo.pos.forms.AppLocal;
import com.openbravo.pos.forms.AppProperties;
import com.openbravo.pos.forms.AppViewConnection;
import com.openbravo.pos.forms.DataLogicSales;
import com.openbravo.pos.sales.TaxesLogic;
import java.awt.Component;
import java.awt.event.ActionEvent;
import java.util.logging.Level;
import java.util.logging.Logger;
import java.awt.event.ActionListener;
import java.awt.image.BufferedImage;
import java.util.Date;
import java.util.UUID;
import javax.swing.JPanel;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import com.openbravo.pos.inventory.ProductPricingCalculator;
import com.openbravo.pos.inventory.ProductsWarehouseEditor;
import com.openbravo.pos.util.AltEncrypter;
import java.util.List;

/**
 *
 * @author adrianromero
 */
public final class ProductsEditor extends ProductsEditorForm implements EditorRecord {

    private static final Logger logger = Logger.getLogger("com.openbravo.pos.inventory.ProductsEditor");

    private final SentenceList m_sentcat;
    private ComboBoxValModel m_CategoryModel;

    private final SentenceList taxcatsent;
    private ComboBoxValModel taxcatmodel;

    private final SentenceList attsent;
    private ComboBoxValModel attmodel;

    private final SentenceList taxsent;

    private final ComboBoxValModel m_CodetypeModel;

    private Object m_id;

    private final DataLogicSales m_dlSales;
    private final JPanelPriceBreaks m_jPriceBreaks = new JPanelPriceBreaks();

    boolean reportlock = false;

    private final ProductPricingSupport pricing;

    /** Creates new form JEditProduct
     * @param dlSales
     * @param dirty */
    public ProductsEditor(DataLogicSales dlSales, DirtyManager dirty) {
        initComponents();
        m_dlSales = dlSales;
        jTabbedPane1.addTab("Precios por cantidad", m_jPriceBreaks);

        // Taxes sentence
        taxsent = dlSales.getTaxList();

        // Categories model
        m_sentcat = dlSales.getCategoriesList();
        m_CategoryModel = new ComboBoxValModel();

        // Taxes model
        taxcatsent = dlSales.getTaxCategoriesList();
        taxcatmodel = new ComboBoxValModel();

        // Attributes model
        attsent = dlSales.getAttributeSetList();
        attmodel = new ComboBoxValModel();

        m_CodetypeModel = new ComboBoxValModel();
        m_CodetypeModel.add(null);
        m_CodetypeModel.add(CodeType.EAN13);
        m_CodetypeModel.add(CodeType.CODE128);
        m_jCodetype.setModel(m_CodetypeModel);
        m_jCodetype.setVisible(false);

        m_jRef.getDocument().addDocumentListener(dirty);
        m_jCode.getDocument().addDocumentListener(dirty);
        m_jName.getDocument().addDocumentListener(dirty);
        m_jComment.addActionListener(dirty);
        m_jScale.addActionListener(dirty);
        m_jCategory.addActionListener(dirty);
        m_jTax.addActionListener(dirty);
        m_jAtt.addActionListener(dirty);
        m_jPriceBuy.getDocument().addDocumentListener(dirty);
        m_jPriceSell.getDocument().addDocumentListener(dirty);
        m_jImage.addPropertyChangeListener("image", dirty);
        m_jstockcost.getDocument().addDocumentListener(dirty);
        m_jstockvolume.getDocument().addDocumentListener(dirty);
        m_jInCatalog.addActionListener(dirty);
        m_jCatalogOrder.getDocument().addDocumentListener(dirty);
        txtAttributes.getDocument().addDocumentListener(dirty);
// Added JG 20.12.10 - Kitchen Print
        m_jKitchen.addActionListener(dirty);
// Added JG 25.06.11 - Is Service
        m_jService.addActionListener(dirty);
// Added JDL 19.12.12 - Variable price product
        m_jVprice.addActionListener(dirty);
        m_jVerpatrib.addActionListener(dirty); 
// Added JDL 09.02.13
        m_jTextTip.getDocument().addDocumentListener(dirty); 
        m_jDisplay.getDocument().addDocumentListener(dirty); 
// Added JG 7 June 2014 - Stock Units
        m_jStockUnits.getDocument().putProperty(dlSales,24);

        pricing = new ProductPricingSupport(this, this);
        pricing.setTaxCategoryModel(taxcatmodel);
        pricing.installListeners();

// Added JDL 26.05.13 warranty receipt   
        m_jCheckWarrantyReceipt.addActionListener(dirty);

        writeValueEOF();
    }

    /**
     *
     * @throws BasicException
     */
    public void activate() throws BasicException {
        
        // Load the taxes logic
        pricing.setTaxesLogic(new TaxesLogic(taxsent.<TaxInfo>list()));

        m_CategoryModel = new ComboBoxValModel(m_sentcat.list());
        m_jCategory.setModel(m_CategoryModel);

        taxcatmodel = new ComboBoxValModel(taxcatsent.list());
        pricing.setTaxCategoryModel(taxcatmodel);
        m_jTax.setModel(taxcatmodel);

        attmodel = new ComboBoxValModel(attsent.list());
        attmodel.add(0, null);
        m_jAtt.setModel(attmodel);
    }

    /**
     *
     */
    @Override
    public void refresh() {
    }

    /**
     *
     */
    @Override
    public void writeValueEOF() {

        reportlock = true;

        m_jTitle.setText(AppLocal.getIntString("label.recordeof"));
        m_id = null;
        m_jPriceBreaks.clear();
        m_jRef.setText(null);
        m_jCode.setText(null);
        m_jName.setText(null);
        m_jComment.setSelected(false);
        m_jScale.setSelected(false);
        m_CategoryModel.setSelectedKey(null);
        taxcatmodel.setSelectedKey(null);
        attmodel.setSelectedKey(null);
        m_jPriceBuy.setText(null);
        pricing.setPriceSell(null);
        m_jImage.setImage(null);
        m_jstockcost.setText(null);
        m_jstockvolume.setText(null);
        m_jInCatalog.setSelected(false);
        m_jCatalogOrder.setText(null);
        txtAttributes.setText(null);
// Added JG 20.12.10 - Kitchen Print
	m_jKitchen.setSelected(false);
// **
// Added JG 25.06.11 - Is Service
	m_jService.setSelected(false);
// **
        m_jDisplay.setText(null);
        
// Addes JDL 19.12.12 - Var Price
        m_jVprice.setSelected(false);
//         
 
// Added JDL 09.02.13 for Chris
       m_jVerpatrib.setSelected(false); 
// Added JDL 09.04.13        
       m_jTextTip.setText(null); 
// ADDed JDL 26.05.13
       m_jCheckWarrantyReceipt.setSelected(false);   

// JG July 2014
	m_jStockUnits.setVisible(false);    
        
        reportlock = false;

        m_jRef.setEnabled(false);
        m_jCode.setEnabled(false);
        m_jName.setEnabled(false);
        m_jComment.setEnabled(false);
        m_jScale.setEnabled(false);
        m_jCategory.setEnabled(false);
        m_jTax.setEnabled(false);
        m_jAtt.setEnabled(false);
        m_jPriceBuy.setEnabled(false);
        m_jPriceSell.setEnabled(false);
        m_jPriceSellTax.setEnabled(false);
        m_jmargin.setEnabled(false);
        m_jImage.setEnabled(false);
        m_jstockcost.setEnabled(false);
        m_jstockvolume.setEnabled(false);
        m_jInCatalog.setEnabled(false);
        m_jCatalogOrder.setEnabled(false);
        txtAttributes.setEnabled(false);
// Added JG 20.12.10 - Kitchen Print
	m_jKitchen.setEnabled(false);
// **
// Added JG 25.06.11 - Is Service
	m_jService.setEnabled(false);
// **
        m_jDisplay.setEnabled(false);
        
// Added JDL 19.12.12 - Var Price
        m_jVprice.setEnabled(false);
// Added JDL 09.02.13
       m_jVerpatrib.setEnabled(false);  
// ADDED JDL 09.04.13       
       m_jTextTip.setEnabled(false); 
// ADDed JDL 26.05.13
       m_jCheckWarrantyReceipt.setEnabled(false);

// JG July 2014
	m_jStockUnits.setVisible(false);       
        pricing.recalculate();
}

    /**
     *
     */
    @Override
    public void writeValueInsert() {

        reportlock = true;

        m_jTitle.setText(AppLocal.getIntString("label.recordnew"));
        m_id = UUID.randomUUID().toString();
        m_jPriceBreaks.clear();
        m_jRef.setText(null);
        m_jCode.setText(null);
        m_jName.setText(null);
        m_jComment.setSelected(false);
        m_jScale.setSelected(false);
        m_CategoryModel.setSelectedKey(null);
        taxcatmodel.setSelectedKey(null);
        attmodel.setSelectedKey(null);
        m_jPriceBuy.setText(null);
        pricing.setPriceSell(null);
        m_jImage.setImage(null);
        m_jstockcost.setText(null);
        m_jstockvolume.setText(null);
        m_jInCatalog.setSelected(true);
        m_jCatalogOrder.setText(null);
        txtAttributes.setText(null);
// Added JG 20.12.10 - Kitchen Print
	m_jKitchen.setSelected(false);
// **
// Added JG 25.06.11 - Is Service
	m_jService.setSelected(false);
// **
        m_jDisplay.setText(null);        
     
// Added JDL 19.12.12 - Var Price
        m_jVprice.setSelected(false);
// Added JDL 09.02.13
       m_jVerpatrib.setSelected(false);        
// ADDED JDL 09.04.13
       m_jTextTip.setText(null);       
// ADDed JDL 26.05.13
       m_jCheckWarrantyReceipt.setSelected(false); 
// JG July 2014
	m_jStockUnits.setVisible(false);       
       
        reportlock = false;

        // Los habilitados
        m_jRef.setEnabled(true);
        m_jCode.setEnabled(true);
        m_jName.setEnabled(true);
        m_jComment.setEnabled(true);
        m_jScale.setEnabled(true);
        m_jCategory.setEnabled(true);
        m_jTax.setEnabled(true);
        m_jAtt.setEnabled(true);
        m_jPriceBuy.setEnabled(true);
        m_jPriceSell.setEnabled(true);
        m_jPriceSellTax.setEnabled(true);
        m_jmargin.setEnabled(true);
        m_jImage.setEnabled(true);
        m_jstockcost.setEnabled(true);
        m_jstockvolume.setEnabled(true);
        m_jInCatalog.setEnabled(true);
        m_jCatalogOrder.setEnabled(false);
        txtAttributes.setEnabled(true);
// Added JG 20.12.10 - Kitchen Print
	m_jKitchen.setEnabled(true);
// **
// Added JG 25.06.11 - Is Service
	m_jService.setEnabled(true);
// **
        m_jDisplay.setEnabled(true);
 
// Added JDL 19.12.12 - var Price
        m_jVprice.setEnabled(true);
// Added JDL 09.02.13 
       m_jVerpatrib.setEnabled(true);         
// ADDED JDL 08.04.13        
       m_jTextTip.setEnabled(true);
// ADDed JDL 26.05.13
       m_jCheckWarrantyReceipt.setEnabled(true);
// JG July 2014
	m_jStockUnits.setVisible(false);         
        pricing.recalculate();
}

    /**
     *
     * @param value
     */
    @Override
    public void writeValueDelete(Object value) {

        reportlock = true;
        Object[] myprod = (Object[]) value;
        m_jTitle.setText(Formats.STRING.formatValue(myprod[1]) + " - " + Formats.STRING.formatValue(myprod[3]) + " " + AppLocal.getIntString("label.recorddeleted"));
        m_id = myprod[0];
        m_jPriceBreaks.clear();
        m_jRef.setText(Formats.STRING.formatValue(myprod[1]));
        m_jCode.setText(Formats.STRING.formatValue(myprod[2]));
        m_jName.setText(Formats.STRING.formatValue(myprod[3]));
        m_jComment.setSelected(((Boolean)myprod[4]));
        m_jScale.setSelected(((Boolean)myprod[5]));
        m_jPriceBuy.setText(Formats.CURRENCY.formatValue(myprod[6]));
        pricing.setPriceSell(myprod[7]);
        m_CategoryModel.setSelectedKey(myprod[8]);
        taxcatmodel.setSelectedKey(myprod[9]);
        attmodel.setSelectedKey(myprod[10]);
        m_jImage.setImage((BufferedImage) myprod[11]);
        m_jstockcost.setText(Formats.CURRENCY.formatValue(myprod[12]));
        m_jstockvolume.setText(Formats.DOUBLE.formatValue(myprod[13]));
        m_jInCatalog.setSelected(((Boolean)myprod[14]));
        m_jCatalogOrder.setText(Formats.INT.formatValue(myprod[15]));
        txtAttributes.setText(Formats.BYTEA.formatValue(myprod[16]));
	m_jKitchen.setSelected(((Boolean)myprod[17]));
// Added JG 25.06.11 - Is Service
        m_jService.setSelected(((Boolean)myprod[18]));
        
        m_jDisplay.setText(Formats.STRING.formatValue(myprod[19]));        

// Added JDL 19.12.12 - Var Price
	m_jVprice.setSelected(((Boolean)myprod[20]));
// Added JDL 09.02.13
       m_jVerpatrib.setSelected(((Boolean)myprod[21])); 
// Added JDL 09.04.13       
       m_jTextTip.setText(Formats.STRING.formatValue(myprod[22])); 
// ADDed JDL 26.05.13
       m_jCheckWarrantyReceipt.setSelected(((Boolean)myprod[23]));

// JG July 2014 for StockUnits
       m_jStockUnits.setText(Formats.DOUBLE.formatValue(myprod[24]));
              
        txtAttributes.setCaretPosition(0);
        
        reportlock = false;

        // Los habilitados
        m_jRef.setEnabled(false);
        m_jCode.setEnabled(false);
        m_jName.setEnabled(false);
        m_jComment.setEnabled(false);
        m_jScale.setEnabled(false);
        m_jCategory.setEnabled(false);
        m_jTax.setEnabled(false);
        m_jAtt.setEnabled(false);
        m_jPriceBuy.setEnabled(false);
        m_jPriceSell.setEnabled(false);
        m_jPriceSellTax.setEnabled(false);
        m_jmargin.setEnabled(false);
        m_jImage.setEnabled(false);
        m_jstockcost.setEnabled(false);
        m_jstockvolume.setEnabled(false);
        m_jInCatalog.setEnabled(false);
        m_jCatalogOrder.setEnabled(false);
        txtAttributes.setEnabled(false);
// Added JG 20.12.10 - Ktichen Print
        m_jKitchen.setEnabled(false);
// Added JG 25.06.11 - Is Service
	m_jService.setEnabled(true);
// **
        m_jDisplay.setEnabled(false);        

// Added JDL 19.12.12 - Var Price
        m_jVprice.setEnabled(false);
// Added JDL 09.02.13 for Chris
       m_jVerpatrib.setEnabled(false);
// Added JDL 09.04.13
       m_jTextTip.setEnabled(false);
// ADDed JDL 26.05.13
       m_jCheckWarrantyReceipt.setEnabled(false);          
// JG July 2014
	m_jStockUnits.setVisible(false);         
        pricing.recalculate();
}

    /**
     *
     * @param value
     */
    @Override
    public void writeValueEdit(Object value) {

        reportlock = true;
        Object[] myprod = (Object[]) value;
        m_jTitle.setText(Formats.STRING.formatValue(myprod[1]) + " - " + Formats.STRING.formatValue(myprod[3]));
        m_id = myprod[0];
        try {
            m_jPriceBreaks.setBreaks(m_dlSales.getPriceBreaks((String) m_id));
        } catch (BasicException e) {
            m_jPriceBreaks.clear();
            logger.log(Level.WARNING, "Cannot load quantity price tiers for product " + m_id, e);
        }
        m_jRef.setText(Formats.STRING.formatValue(myprod[1]));
        m_jCode.setText(Formats.STRING.formatValue(myprod[2]));
        m_jName.setText(Formats.STRING.formatValue(myprod[3]));
        m_jComment.setSelected(((Boolean)myprod[4]));
        m_jScale.setSelected(((Boolean)myprod[5]));
        m_jPriceBuy.setText(Formats.CURRENCY.formatValue(myprod[6]));
        pricing.setPriceSell(myprod[7]);
        m_CategoryModel.setSelectedKey(myprod[8]);
        taxcatmodel.setSelectedKey(myprod[9]);
        attmodel.setSelectedKey(myprod[10]);
        m_jImage.setImage((BufferedImage) myprod[11]);
        m_jstockcost.setText(Formats.CURRENCY.formatValue(myprod[12]));
        m_jstockvolume.setText(Formats.DOUBLE.formatValue(myprod[13]));
        m_jInCatalog.setSelected(((Boolean)myprod[14]));
        m_jCatalogOrder.setText(Formats.INT.formatValue(myprod[15]));
        txtAttributes.setText(Formats.BYTEA.formatValue(myprod[16]));
// Added JG 20.12.10 - Kitchen Print
	m_jKitchen.setSelected(((Boolean)myprod[17]));
// **
// Added JG 25.06.11 - Is Service
	m_jService.setSelected(((Boolean)myprod[18]));

        m_jDisplay.setText(Formats.STRING.formatValue(myprod[19]));
        
// Added JDL 19.12.12 - Var Price
	m_jVprice.setSelected(((Boolean)myprod[20]));
//    
 
// Added JDL 09.02.13 for Chris
       m_jVerpatrib.setSelected(((Boolean)myprod[21]));
// Added JDL 09.04.13
       m_jTextTip.setText(Formats.STRING.formatValue(myprod[22]));
// ADDed JDL 26.05.13
       m_jCheckWarrantyReceipt.setSelected(((Boolean)myprod[23]));

// JG July 2014 for StockUnits
       m_jStockUnits.setText(Formats.DOUBLE.formatValue(myprod[24]));       
        
        txtAttributes.setCaretPosition(0);
        reportlock = false;

        // Los habilitados
        m_jRef.setEnabled(true);
        m_jCode.setEnabled(true);
        m_jName.setEnabled(true);
        m_jComment.setEnabled(true);
        m_jScale.setEnabled(true);
        m_jCategory.setEnabled(true);
        m_jTax.setEnabled(true);
        m_jAtt.setEnabled(true);
        m_jPriceBuy.setEnabled(true);
        m_jPriceSell.setEnabled(true);
        m_jPriceSellTax.setEnabled(true);
        m_jmargin.setEnabled(true);
        m_jImage.setEnabled(true);
        m_jstockcost.setEnabled(true);
        m_jstockvolume.setEnabled(true);
        m_jInCatalog.setEnabled(true);
        m_jCatalogOrder.setEnabled(m_jInCatalog.isSelected());
        txtAttributes.setEnabled(true);
// Added JG 20.12.10 - Kitchen Print
	m_jKitchen.setEnabled(true);
// **
// Added JG 25.06.11 - Is Service
	m_jService.setEnabled(true);
// **
        m_jDisplay.setEnabled(true);
// Added JG 20 Jul 13 - HTML Button     
        setButtonHTML();
        
// Added JDL 19.12.112 - Var Price
        m_jVprice.setEnabled(true);
// Added JDL 09.02.13 for Chris
       m_jVerpatrib.setEnabled(true);
// Added JDL 09.04.13
       m_jTextTip.setEnabled(true);
// ADDed JDL 26.05.13
       m_jCheckWarrantyReceipt.setEnabled(true);       
// JG July 2014
	m_jStockUnits.setVisible(false);        
        pricing.recalculate();
}

    /**
     *
     * @return myprod
     * @throws BasicException
     */
    @Override
    public Object createValue() throws BasicException {

        // Index 25 is extra data consumed by DataLogicSales when it saves the
        // product: the quantity price tiers. The 25 first positions remain the
        // PRODUCTS row expected by productsRow / the SQL serializers.
        Object[] myprod = new Object[26];
        myprod[0] = m_id;
        myprod[1] = m_jRef.getText();
        myprod[2] = m_jCode.getText();
        myprod[3] = m_jName.getText();
        myprod[4] = m_jComment.isSelected();
        myprod[5] = m_jScale.isSelected();
        myprod[6] = Formats.CURRENCY.parseValue(m_jPriceBuy.getText());
        myprod[7] = pricing.getPriceSell();
        myprod[8] = m_CategoryModel.getSelectedKey();
        myprod[9] = taxcatmodel.getSelectedKey();
        myprod[10] = attmodel.getSelectedKey();
        myprod[11] = m_jImage.getImage();
        myprod[12] = Formats.CURRENCY.parseValue(m_jstockcost.getText());
        myprod[13] = Formats.DOUBLE.parseValue(m_jstockvolume.getText());
        myprod[14] = m_jInCatalog.isSelected();
        myprod[15] = Formats.INT.parseValue(m_jCatalogOrder.getText());
        myprod[16] = Formats.BYTEA.parseValue(txtAttributes.getText());
// Added JG 20.12.10 - Kitchen Print
	myprod[17] = m_jKitchen.isSelected();
// **
// Added JG 25.06.11 - Is Service
	myprod[18] = m_jService.isSelected();
// **
        myprod[19] = m_jDisplay.getText();        

// Added JDL 19.12.12 - Var Price
	myprod[20] = m_jVprice.isSelected();  
// Added JDL 09.02.13 for Chris
       myprod[21] = m_jVerpatrib.isSelected();
// Added JDL 09.04.13
       myprod[22] = m_jTextTip.getText();
// ADDed JDL 26.05.13        
       myprod[23] = m_jCheckWarrantyReceipt.isSelected();   

// JG July 2014
        myprod[24] = Formats.DOUBLE.parseValue(m_jStockUnits.getText());
        myprod[25] = m_jPriceBreaks.isActive() ? m_jPriceBreaks.getBreaks() : null;

        return myprod;        
    
    }

    /**
     *
     * @return this
     */
    @Override
    public Component getComponent() {
        return this;
    }

/**
* JG  Aug 2014 - temporary only!
* ADD Product now requires a CurrentStock entry record
* This is experimental whilst developing connex to external hosted DB as need to
* get online product from its DB. 
* So for now just consume a new DB session. Expensive... (I know!)
*/
    @Override
    protected void setCode() {
        
        Long lDateTime= new Date().getTime(); // USED FOR RANDOM CODE DETAILS
        
        if (!reportlock) {
            reportlock = true;
            
            if (m_jRef == null) {
                //m_jCode.setText("0123456789012");
                m_jCode.setText(Long.toString(lDateTime));
            } else {
                if (m_jCode.getText()==null || "".equals(m_jCode.getText())){
                m_jCode.setText(m_jRef.getText());}
            }
            reportlock = false;
        }
    }

// ADDED JG 19 NOV 12 - AUTOFILL BUTTON 
// AMENDED JDL 11 MAY 12 - STOP AUTOFILL IF FIELD ALREADY EXSISTS   
    
    @Override
    protected void setDisplay() {
    
        String str = (m_jName.getText());
        int length = str.length();

        if (!reportlock) {
            reportlock = true;

            if (length == 0) {
//                m_jDisplay.setText("<html>" + "Need Button Text");
                m_jDisplay.setText(m_jName.getText());                
            } else {
                if (m_jDisplay.getText()==null || "".equals(m_jDisplay.getText())){
                m_jDisplay.setText("<html>" + m_jName.getText());}    
            }
            reportlock = false;
        }
        }
// ADDED JG 20 Jul 13 - AUTOFILL HTML BUTTON 
    @Override
    protected void setButtonHTML() {
    
        String str = (m_jDisplay.getText());
        int length = str.length();

        if (!reportlock) {
            reportlock = true;

            if (length == 0) {
                jButtonHTML.setText("Click Me");
            } else {
                jButtonHTML.setText(m_jDisplay.getText());
            }
            reportlock = false;
        }
    }  
    private void setTextHTML() {
// TODO - expand m_jDisplay HTML functionality        
    }
    

    /** This method is called from within the constructor to
     * initialize the form.
     * WARNING: Do NOT modify this code. The content of this method is
     * always regenerated by the Form Editor.
     */
    // <editor-fold defaultstate="collapsed" desc="Generated Code">//GEN-BEGIN:initComponents

    
}
