/*
 * To change this template, choose Tools | Templates
 * and open the template in the editor.
 */
package com.openbravo.pos.promotion;

import java.sql.Connection;
import java.sql.PreparedStatement;
import com.openbravo.basic.BasicException;
import com.openbravo.beans.JCalendarDialog;
import com.openbravo.data.gui.ComboBoxValModel;
import com.openbravo.data.loader.*;
import com.openbravo.data.user.DirtyManager;
import com.openbravo.data.user.EditorRecord;
import com.openbravo.format.Formats;
import com.openbravo.pos.forms.AppLocal;
import com.openbravo.pos.forms.AppView;
import com.openbravo.pos.forms.DataLogicSales;
import com.openbravo.pos.panels.JProductFinder;
import com.openbravo.pos.ticket.CategoryInfo;
import com.openbravo.pos.ticket.ProductInfoExt;
import com.openbravo.pos.util.PropertyUtils;
import java.awt.Component;
import java.math.BigInteger;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.text.DateFormat;
import java.text.MessageFormat;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.UUID;
import java.util.logging.Level;
import java.util.logging.Logger;
import javax.swing.JOptionPane;
import javax.swing.JPanel;

/**
 *
 * @author Escartin Aurélien aurelien.escartin@gmail.com
 */
public class PromoEditor extends PromoEditorForm implements EditorRecord {

    private final PromoEditorSupport support;

    private SentenceList m_sentPromo;
    private DirtyManager m_Dirty;
    private Object m_sID;
    private DataLogicSales m_dlSales;

    /** Creates new form PlacesEditor
     * @param app
     * @param dlSales
     * @param dirty */
    public PromoEditor(AppView app, DataLogicSales dlSales, DirtyManager dirty) {
        m_dlSales = (DataLogicSales) app.getBean("com.openbravo.pos.forms.DataLogicSales");
        initComponents();
        support = new PromoEditorSupport(this, this);
//        jLabel13.setText("%");
        jLabel1.setText("Name");
        jLabel2.setText("Date");
        m_jArticle.setVisible(false);
        m_jBonusArticle.setVisible(false);
        m_jCategory.setVisible(false);
        //btnValidTo.setVisible(false);

        m_sentPromo = dlSales.getPromoTypeList();
        m_jTypeModel = new ComboBoxValModel();

        m_jName.getDocument().addDocumentListener(dirty);
        m_jStartDate.getDocument().addDocumentListener(dirty);
        m_jEndDate.getDocument().addDocumentListener(dirty);
        m_jStartHour.getDocument().addDocumentListener(dirty);
        m_jEndHour.getDocument().addDocumentListener(dirty);
        m_jArticle.getDocument().addDocumentListener(dirty);
        m_jCategory.getDocument().addDocumentListener(dirty);
        m_jAmount.getDocument().addDocumentListener(dirty);
        m_jMin.getDocument().addDocumentListener(dirty);
        m_jMax.getDocument().addDocumentListener(dirty);
        m_jStepAmount.getDocument().addDocumentListener(dirty);
        m_jStepQty.getDocument().addDocumentListener(dirty);
        m_jBonusArticle.getDocument().addDocumentListener(dirty);

        m_jType.addActionListener(dirty);
        m_jType.addActionListener(new java.awt.event.ActionListener() {
 
            @Override
        public void actionPerformed(java.awt.event.ActionEvent evt) {
                support.onSelectPromoType(evt);
            }
        });
        
        /*btnValidTo.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnValidToActionPerformed(evt);
            }
        });
        
        btnValidFrom.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnValidToActionPerformed(evt);
            }
        });*/

        writeValueEOF();
    }

    /**
     *
     * @throws BasicException
     */
    public void activate() throws BasicException {
        m_jCatModel = new ComboBoxValModel(m_dlSales.getCategoriesList().list());
        m_jCatName.setModel(m_jCatModel);
        m_jTypeModel = new ComboBoxValModel(m_sentPromo.list());
        m_jType.setModel(m_jTypeModel);
        support.onSelectPromoType(null);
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


        m_sID = null;
/*        m_jName.setText(null);
        m_jTypeModel.setSelectedKey(null);
        m_jStartDate.setText(null);
        m_jEndDate.setText(null);
        m_jStartHour.setText(null);
        m_jEndHour.setText(null);
        m_jArticle.setText(null);
        m_jCategory.setText(null);
        m_jAmount.setText(null);
        m_jMin.setText(null);
        m_jMax.setText(null);
        m_jStepAmount.setText(null);
        m_jStepQty.setText(null);
        m_jBonusArticle.setText(null);

        m_jName.setEnabled(false);
        m_jStartDate.setEnabled(false);
        m_jEndDate.setEnabled(false);
        //m_jStartHour.setEnabled(false);
        //m_jEndHour.setEnabled(false);
        //m_jArticle.setEnabled(false);
        m_jCategory.setEnabled(false);
        m_jAmount.setEnabled(false);
        m_jMin.setEnabled(false);
        m_jMax.setEnabled(false);
        m_jStepAmount.setEnabled(false);
        //m_jStepQty.setEnabled(false);
        m_jBonusArticle.setEnabled(false);*/
        
    }

    /**
     *
     */
    @Override
    public void writeValueInsert() {

        m_sID = UUID.randomUUID().toString();
        m_jName.setText(null);
        m_jTypeModel.setSelectedKey(null);
        m_jStartDate.setText(null);
        m_jEndDate.setText(null);
        m_jStartHour.setText(null);
        m_jEndHour.setText(null);
        m_jArticle.setText(null);
        m_jCategory.setText(null);
        m_jAmount.setText(null);
        m_jMin.setText(null);
        m_jMax.setText(null);
        m_jStepAmount.setText(null);
        m_jStepQty.setText(null);
        m_jBonusArticle.setText(null);
        m_jProdName.setText(null);
        m_jBonusProd.setText(null);
        
/*        m_jName.setEnabled(false);
        m_jStartDate.setEnabled(false);
        m_jEndDate.setEnabled(false);
        m_jStartHour.setEnabled(false);
        m_jEndHour.setEnabled(false);
        m_jArticle.setEnabled(false);
        m_jCategory.setEnabled(false);
        m_jAmount.setEnabled(false);
        m_jMin.setEnabled(false);
        m_jMax.setEnabled(false);
        m_jStepAmount.setEnabled(false);
        m_jStepQty.setEnabled(false);
        m_jBonusArticle.setEnabled(false);
        m_jType.setEnabled(true);
        * 
        */

    }

    /**
     *
     * @param value
     */
    @Override
    public void writeValueDelete(Object value) {

        Object[] promo = (Object[]) value;
        m_sID = Formats.STRING.formatValue(promo[0]);
        m_jName.setText(Formats.STRING.formatValue(promo[1]));
        m_jStartDate.setText(MessageFormat.format("{0,number,#}", promo[2]));
        m_jEndDate.setText(MessageFormat.format("{0,number,#}", promo[3]));
        //m_jStartDate.setText(Formats.STRING.formatValue(promo[2]));
        //m_jEndDate.setText(Formats.STRING.formatValue(promo[3]));
        m_jStartHour.setText(Formats.INT.formatValue(promo[4]));
        m_jEndHour.setText(Formats.INT.formatValue(promo[5]));
        m_jArticle.setText(Formats.STRING.formatValue(promo[6]));
        m_jCategory.setText(Formats.STRING.formatValue(promo[7]));
        m_jTypeModel.setSelectedKey(Formats.INT.formatValue(promo[8]));
        m_jAmount.setText(Formats.INT.formatValue(promo[9]));
        m_jMin.setText(Formats.INT.formatValue(promo[10]));
        m_jMax.setText(Formats.INT.formatValue(promo[11]));
        m_jStepAmount.setText(Formats.INT.formatValue(promo[12]));
        m_jStepQty.setText(Formats.INT.formatValue(promo[13]));
        m_jBonusArticle.setText(Formats.STRING.formatValue(promo[14]));
        try {
            support.getProdName(m_jArticle.getText());
        } catch (BasicException ex) {
            Logger.getLogger(PromoEditor.class.getName()).log(Level.SEVERE, null, ex);
        }
        try {
            support.getBonusName(m_jBonusArticle.getText());
        } catch (BasicException ex) {
            Logger.getLogger(PromoEditor.class.getName()).log(Level.SEVERE, null, ex);
        }
        try {
            support.getCatName(m_jCategory.getText());
        } catch (BasicException ex) {
            Logger.getLogger(PromoEditor.class.getName()).log(Level.SEVERE, null, ex);
        }


/*        m_jName.setEnabled(true);
        m_jStartDate.setEnabled(false);
        m_jEndDate.setEnabled(false);
        //m_jStartHour.setEnabled(false);
        //m_jEndHour.setEnabled(false);
        //m_jArticle.setEnabled(false);
        m_jCategory.setEnabled(false);
        m_jAmount.setEnabled(false);
        m_jMin.setEnabled(false);
        m_jMax.setEnabled(false);
        m_jStepAmount.setEnabled(false);
        //m_jStepQty.setEnabled(false);
        m_jBonusArticle.setEnabled(false);
        m_jType.setEnabled(true);*/
        
    }

    /**
     *
     * @param value
     */
    @Override
    public void writeValueEdit(Object value) {
        
        Object[] promo = (Object[]) value;
        m_sID = Formats.STRING.formatValue(promo[0]);
        m_jName.setText(Formats.STRING.formatValue(promo[1]));
        m_jStartDate.setText(MessageFormat.format("{0,number,#}", promo[2]));
        m_jEndDate.setText(MessageFormat.format("{0,number,#}", promo[3]));
        //m_jStartDate.setText(Formats.STRING.formatValue(promo[2]));
        //m_jEndDate.setText(Formats.STRING.formatValue(promo[3]));
        m_jStartHour.setText(Formats.INT.formatValue(promo[4]));
        m_jEndHour.setText(Formats.INT.formatValue(promo[5]));
        m_jArticle.setText(Formats.STRING.formatValue(promo[6]));
        m_jCategory.setText(Formats.STRING.formatValue(promo[7]));
        m_jTypeModel.setSelectedKey(Formats.INT.formatValue(promo[8]));
        m_jAmount.setText(Formats.INT.formatValue(promo[9]));
        m_jMin.setText(Formats.INT.formatValue(promo[10]));
        m_jMax.setText(Formats.INT.formatValue(promo[11]));
        m_jStepAmount.setText(Formats.INT.formatValue(promo[12]));
        m_jStepQty.setText(Formats.INT.formatValue(promo[13]));
        m_jBonusArticle.setText(Formats.STRING.formatValue(promo[14]));
        try {
            support.getProdName(m_jArticle.getText());
        } catch (BasicException ex) {
            Logger.getLogger(PromoEditor.class.getName()).log(Level.SEVERE, null, ex);
        }
        try {
            support.getBonusName(m_jBonusArticle.getText());
        } catch (BasicException ex) {
            Logger.getLogger(PromoEditor.class.getName()).log(Level.SEVERE, null, ex);
        }
        try {
            support.getCatName(m_jCategory.getText());
        } catch (BasicException ex) {
            Logger.getLogger(PromoEditor.class.getName()).log(Level.SEVERE, null, ex);
        }
        
/*        m_jName.setEnabled(true);
        m_jStartDate.setEnabled(false);
        m_jEndDate.setEnabled(false);
        //m_jStartHour.setEnabled(false);
        //m_jEndHour.setEnabled(false);
        m_jMax.setEnabled(false);
        m_jMin.setEnabled(false);
        m_jName.setEnabled(false);
        m_jStartDate.setEnabled(false);
        //m_jStartHour.setEnabled(false);
        m_jStepAmount.setEnabled(false);
        //m_jStepQty.setEnabled(false);
        m_jType.setEnabled(true);*/

        Integer _type = new Integer(promo[8].toString());
        
        switch (_type) {

            // discount in %
            case 1:
//                jLabel13.setText("%");
                
                //m_jName.setText(null);
                //m_jStartDate.setText(null);
                //m_jEndDate.setText(null);
                //m_jStartHour.setText(null);
                //m_jEndHour.setText(null);
                //m_jTypeModel.setSelectedKey(null);
                //m_jArticle.setText(null);
                m_jCategory.setText(null);
                //m_jAmount.setText(null);
                m_jMin.setText(null);
                m_jMax.setText(null);
                m_jStepAmount.setText(null);
                m_jStepQty.setText(null);
                //m_jBonusArticle.setText(null);
                m_jBonusProd.setText(null);
                
                break;

            // discount in $
            case 2:
//                jLabel13.setText("$");
                
                //m_jName.setText(null);
                //m_jStartDate.setText(null);
                //m_jEndDate.setText(null);
                //m_jStartHour.setText(null);
                //m_jEndHour.setText(null);
                //m_jTypeModel.setSelectedKey(null);
                //m_jArticle.setText(null);
                m_jCategory.setText(null);
                //m_jAmount.setText(null);
                m_jMin.setText(null);
                m_jMax.setText(null);
                m_jStepAmount.setText(null);
                m_jStepQty.setText(null);
                m_jBonusArticle.setText(null);
                m_jBonusProd.setText(null);
                
                break;

            // Gift / Coupon
            case 3:
//                jLabel13.setText("");
                
                //m_jName.setText(null);
                //m_jStartDate.setText(null);
                //m_jEndDate.setText(null);
                //m_jStartHour.setText(null);
                //m_jEndHour.setText(null);
                //m_jTypeModel.setSelectedKey(null);
                //m_jArticle.setText(null);
                m_jCategory.setText(null);
                m_jAmount.setText(null);
                m_jMin.setText(null);
                m_jMax.setText(null);
                //m_jStepAmount.setText(null);
                //m_jStepQty.setText(null);
                //m_jBonusArticle.setText(null);
                //m_jBonusProd.setText(null);
                
                break;

            //Get X% of discount on the cheapest article of a category
            case 4:
//                jLabel13.setText("%");
                
                //m_jName.setText(null);
                //m_jStartDate.setText(null);
                //m_jEndDate.setText(null);
                //m_jStartHour.setText(null);
                //m_jEndHour.setText(null);
                //m_jTypeModel.setSelectedKey(null);
                m_jArticle.setText(null);
                //m_jCategory.setText(null);
                //m_jAmount.setText(null);
                m_jMin.setText(null);
                m_jMax.setText(null);
                m_jStepAmount.setText(null);
                m_jStepQty.setText(null);
                m_jBonusArticle.setText(null);
                m_jBonusProd.setText(null);
                
                break;

            //Mix'n'Match (Buy 2 get 3)  
            case 5:
//                jLabel13.setText("");
                
                //m_jName.setText(null);
                //m_jStartDate.setText(null);
                //m_jEndDate.setText(null);
                //m_jStartHour.setText(null);
                //m_jEndHour.setText(null);
                //m_jTypeModel.setSelectedKey(null);
                //m_jArticle.setText(null);
                m_jCategory.setText(null);
                m_jAmount.setText(null);
                //m_jMin.setText(null);
                //m_jMax.setText(null);
                m_jStepAmount.setText(null);
                //m_jStepQty.setText(null);
                m_jBonusArticle.setText(null);
                m_jBonusProd.setText(null);
                
                break;
                
            // discount in % by category
            case 6:
//                jLabel13.setText("%");
                
                //m_jName.setText(null);
                //m_jStartDate.setText(null);
                //m_jEndDate.setText(null);
                //m_jStartHour.setText(null);
                //m_jEndHour.setText(null);
                //m_jTypeModel.setSelectedKey(null);
                //m_jArticle.setText(null);
                //m_jCategory.setText(null);
                //m_jAmount.setText(null);
                m_jMin.setText(null);
                m_jMax.setText(null);
                m_jStepAmount.setText(null);
                m_jStepQty.setText(null);
                //m_jBonusArticle.setText(null);
                m_jBonusProd.setText(null);
                
                break;

        }

    }

    /**
     *
     * @return
     * @throws BasicException
     */
    @Override
    public Object createValue() throws BasicException {


        // Here we will do the integrity check of the promotion, depending on the selected discount value

        if (m_jTypeModel.getSelectedKey() != null) {

            Integer _type = new Integer(m_jTypeModel.getSelectedKey().toString());

            if (m_jName.getText().equals("")) {
                JOptionPane.showConfirmDialog(this, "Discount Name is mandatory", AppLocal.getIntString("Invalid Entry"), JOptionPane.WARNING_MESSAGE);
                return null;
            }
            if ((m_jStartDate.getText().equals("")) || (m_jEndDate.getText().equals(""))) {
                JOptionPane.showConfirmDialog(this, "A period is Mandatory", AppLocal.getIntString("Invalid Entry"), JOptionPane.WARNING_MESSAGE);
                return null;
            }

            if (!(m_jStartDate.getText().equals("")) && !(m_jEndDate.getText().equals(""))) {
                Integer _start = new Integer(m_jStartDate.getText());
                Integer _end = new Integer(m_jEndDate.getText());

                if (_start > _end) {
                    JOptionPane.showConfirmDialog(this, "End Date must greater than Start date", AppLocal.getIntString("Invalid Entry"), JOptionPane.WARNING_MESSAGE);
                    return null;
                }
            }

            if ((m_jArticle.getText().equals("")) && (m_jCategory.getText().equals(""))) {
                JOptionPane.showConfirmDialog(this, "Please fill in a Product or a Category ", AppLocal.getIntString("Invalid Entry"), JOptionPane.WARNING_MESSAGE);
                return null;
            }
            if ((!m_jArticle.getText().equals("")) && (!m_jCategory.getText().equals(""))) {
                JOptionPane.showConfirmDialog(this, "You have to fill in a Product or a Category, but not both", AppLocal.getIntString("Invalid Entry"), JOptionPane.WARNING_MESSAGE);
                return null;
            }

            switch (_type) {

                //1 --> Discount in %
                case 1:

                    if (m_jAmount.getText().equals("")) {
                        JOptionPane.showConfirmDialog(this, "Please add amount of Discount", AppLocal.getIntString("Invalid Entry"), JOptionPane.WARNING_MESSAGE);
                        return null;
                    }
                    break;

                // Discount in money
                case 2:
                    if (m_jAmount.getText().equals("")) {
                        JOptionPane.showConfirmDialog(this, "Please add amount of Discount", AppLocal.getIntString("Invalid Entry"), JOptionPane.WARNING_MESSAGE);
                        return null;
                    }

                    break;

                // Gift / Coupon
                case 3:
                    if (m_jBonusArticle.getText().equals("")) {
                        JOptionPane.showConfirmDialog(this, "Please add the Product for the Gift", AppLocal.getIntString("Invalid Entry"), JOptionPane.WARNING_MESSAGE);
                        return null;
                    }
                    if (m_jStepQty.getText().equals("")) {
                        JOptionPane.showConfirmDialog(this, "Please add the Quantity step", AppLocal.getIntString("Invalid Entry"), JOptionPane.WARNING_MESSAGE);
                        return null;
                    }

                    break;

                //Get X% of discount on the cheapest product of a category
                case 4:
                    if ((m_jCategory.getText().equals(""))) {
                        JOptionPane.showConfirmDialog(this, "Please add a category", AppLocal.getIntString("Invalid Entry"), JOptionPane.WARNING_MESSAGE);
                        return null;
                    }

                    break;

                //Mix'n'Match (Buy 2 get 3)  
                case 5:
                    if (m_jMin.getText().equals("")) {
                        JOptionPane.showConfirmDialog(this, "Please complete Minimum Threshold", AppLocal.getIntString("Invalid Entry"), JOptionPane.WARNING_MESSAGE);
                        return null;
                    }
                    if (m_jMax.getText().equals("")) {
                        JOptionPane.showConfirmDialog(this, "Please complete Minimum Threshold", AppLocal.getIntString("Invalid Entry"), JOptionPane.WARNING_MESSAGE);
                        return null;
                    }
                    if (m_jStepQty.getText().equals("")) {
                        JOptionPane.showConfirmDialog(this, "Please add a Quantity step", AppLocal.getIntString("Invalid Entry"), JOptionPane.WARNING_MESSAGE);
                        return null;
                    }
                    break;
                    
                //6 --> Discount in %
                case 6:

                    if (m_jAmount.getText().equals("")) {
                        JOptionPane.showConfirmDialog(this, "Please add the amount of Discount", AppLocal.getIntString("Invalid Entry"), JOptionPane.WARNING_MESSAGE);
                        return null;
                    }
                    break;


            }
        } else {
            JOptionPane.showConfirmDialog(this, "You Must select a Discount Type", AppLocal.getIntString("Invalid Entry"), JOptionPane.WARNING_MESSAGE);
            return null;
        }

        String _cle = m_jTypeModel.getSelectedKey().toString();

        Object[] promo = new Object[16];
        promo[0] = m_sID == null ? UUID.randomUUID().toString() : m_sID;
        promo[1] = Formats.STRING.parseValue(m_jName.getText());
        promo[2] = Formats.INT.parseValue(m_jStartDate.getText());
        promo[3] = Formats.INT.parseValue(m_jEndDate.getText());
        promo[4] = Formats.INT.parseValue(m_jStartHour.getText());
        promo[5] = Formats.INT.parseValue(m_jEndHour.getText());
        promo[6] = Formats.STRING.parseValue(m_jArticle.getText());
        promo[7] = Formats.STRING.parseValue(m_jCategory.getText());
        promo[8] = Formats.INT.parseValue(_cle);
        promo[9] = Formats.DOUBLE.parseValue(m_jAmount.getText());
        promo[10] = Formats.INT.parseValue(m_jMin.getText());
        promo[11] = Formats.INT.parseValue(m_jMax.getText());
        promo[12] = Formats.INT.parseValue(m_jStepAmount.getText());
        promo[13] = Formats.INT.parseValue(m_jStepQty.getText());
        promo[14] = Formats.STRING.parseValue(m_jBonusArticle.getText());
        promo[15] = Formats.STRING.parseValue(m_jBonusProd.getText());
        //promo[15] = Formats.STRING.parseValue(_DescBonusArticle);


        return promo;


    }

    /**
     *
     * @return
     */
    @Override
    public Component getComponent() {
        return this;
    }
    



    /**
     * This method is called from within the constructor to initialize the form.
     * WARNING: Do NOT modify this code. The content of this method is always
     * regenerated by the Form Editor.
     */
    @SuppressWarnings("unchecked")
    // <editor-fold defaultstate="collapsed" desc="Generated Code">//GEN-BEGIN:initComponents

    protected void btnValidFromActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnValidFromActionPerformed

    Date date;
    try {
        date = (Date) Formats.TIMESTAMP.parseValue(m_jStartDate.getText());
    } catch (BasicException e) {
        date = null;
    }
    date = JCalendarDialog.showCalendarTimeHours(this, date);
    if (date != null) {


        DateFormat formatter_date;
        formatter_date = new SimpleDateFormat("yyyyMMdd");

        DateFormat formatter_heure;
        formatter_heure = new SimpleDateFormat("HH");

        String _date = formatter_date.format(date);
        String _heure = formatter_heure.format(date);
        m_jStartDate.setText(Formats.STRING.formatValue(_date));
        m_jStartHour.setText(Formats.STRING.formatValue(_heure));
    }

    }//GEN-LAST:event_btnValidFromActionPerformed

    protected void btnValidToActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnValidToActionPerformed

    Date date;
    try {
        date = (Date) Formats.TIMESTAMP.parseValue(m_jEndDate.getText());
    } catch (BasicException e) {
        date = null;
    }
    date = JCalendarDialog.showCalendarTimeHours(this, date);
    if (date != null) {


        DateFormat formatter_date;
        formatter_date = new SimpleDateFormat("yyyyMMdd");

        DateFormat formatter_heure;
        formatter_heure = new SimpleDateFormat("HH");

        String _date = formatter_date.format(date);
        String _heure = formatter_heure.format(date);

        m_jEndDate.setText(Formats.STRING.formatValue(_date));
        m_jEndHour.setText(Formats.STRING.formatValue(_heure));
    }
    }//GEN-LAST:event_btnValidToActionPerformed

    protected void m_jSearchActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_m_jSearchActionPerformed
        ProductInfoExt prod = JProductFinder.showMessage(PromoEditor.this, m_dlSales);
        if (prod != null) {
            //buttonTransition(prod);
            assignProduct(prod);
            try {
                support.getProdName(prod.getID());
            } catch (BasicException ex) {
                Logger.getLogger(PromoEditor.class.getName()).log(Level.SEVERE, null, ex);
            }
        }
    }//GEN-LAST:event_m_jSearchActionPerformed

    protected void m_jSearch1ActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_m_jSearch1ActionPerformed
        ProductInfoExt prod = JProductFinder.showMessage(PromoEditor.this, m_dlSales);
        if (prod != null) {
            //buttonTransition(prod);
            assignProduct1(prod);
            try {
                support.getBonusName(prod.getID());
            } catch (BasicException ex) {
                Logger.getLogger(PromoEditor.class.getName()).log(Level.SEVERE, null, ex);
            }
        }
    }//GEN-LAST:event_m_jSearch1ActionPerformed

    protected void m_jCatNameActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_m_jCatNameActionPerformed
        try {
            support.getCatID(m_jCatModel.getSelectedText());
        } catch (BasicException ex) {
            Logger.getLogger(PromoEditor.class.getName()).log(Level.SEVERE, null, ex);
        }
    }//GEN-LAST:event_m_jCatNameActionPerformed

    protected void m_jCategoryPropertyChange(java.beans.PropertyChangeEvent evt) {//GEN-FIRST:event_m_jCategoryPropertyChange
        if(m_jCategory.getText().isEmpty()) {
            m_jCatName.setSelectedIndex(-1);
        }
    }//GEN-LAST:event_m_jCategoryPropertyChange
   
    private void assignProduct(ProductInfoExt prod) {

            if (prod == null) {
                //m_jArticle.setText(null);
                //Jt_articleid.setText(null);
            } else {
                m_jArticle.setText(prod.getID());
            }

    }
    
    private void assignProduct1(ProductInfoExt prod) {

            if (prod == null) {
                //m_jBonusArticle.setText(null);
                //jt_bonusid.setText(null);
            } else {
                m_jBonusArticle.setText(prod.getID());
            }

    }
    
    
}
