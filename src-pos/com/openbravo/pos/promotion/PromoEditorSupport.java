package com.openbravo.pos.promotion;

import com.openbravo.basic.BasicException;
import com.openbravo.pos.util.PropertyUtils;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

/**
 * Seleccion de tipo de promocion y consultas de apoyo del editor.
 */
class PromoEditorSupport {

    private final PromoEditorForm form;

    PromoEditorSupport(PromoEditorForm form, PromoEditor editor) {
        this.form = form;
    }

    void onSelectPromoType(java.awt.event.ActionEvent evt) {                                   
    
        if (form.m_jTypeModel.getSelectedKey() != null) {
    
            Integer _type = new Integer(form.m_jTypeModel.getSelectedKey().toString());
            
            if(form.m_jCategory.getText().isEmpty()) {
                form.m_jCatName.setSelectedIndex(-1);
            }
    
            form.m_jAmount.setText("");
            form.m_jBonusArticle.setText("");
            //form.m_jCategory.setText("");
            form.m_jStepQty.setText("");
            form.m_jMin.setText("");
            form.m_jMax.setText("");
            form.m_jProdName.setText("");
            form.m_jBonusProd.setText("");
            form.m_jProdName.setText(null);
            form.m_jBonusProd.setText(null);
    
            switch (_type) {
    
                // discount in %
                case 1:
    //                form.jLabel13.setText("%");
                    
                    //form.m_jName.setText(null);
                    //form.m_jStartDate.setText(null);
                    //form.m_jEndDate.setText(null);
                    //form.m_jStartHour.setText(null);
                    //form.m_jEndHour.setText(null);
                    //form.m_jTypeModel.setSelectedKey(null);
                    //form.m_jArticle.setText(null);
                    form.m_jCategory.setText(null);
                    //form.m_jAmount.setText(null);
                    form.m_jMin.setText(null);
                    form.m_jMax.setText(null);
                    form.m_jStepAmount.setText(null);
                    form.m_jStepQty.setText(null);
                    form.m_jBonusArticle.setText(null);
                    form.m_jBonusProd.setText(null);
                    
                    break;
    
                // discount value
                case 2:
    //                form.jLabel13.setText("Value");
                    
                    //form.m_jName.setText(null);
                    //form.m_jStartDate.setText(null);
                    //form.m_jEndDate.setText(null);
                    //form.m_jStartHour.setText(null);
                    //form.m_jEndHour.setText(null);
                    //form.m_jTypeModel.setSelectedKey(null);
                    //form.m_jArticle.setText(null);
                    form.m_jCategory.setText(null);
                    //form.m_jAmount.setText(null);
                    form.m_jMin.setText(null);
                    form.m_jMax.setText(null);
                    form.m_jStepAmount.setText(null);
                    form.m_jStepQty.setText(null);
                    form.m_jBonusArticle.setText(null);
                    form.m_jBonusProd.setText(null);
                    
                    break;
    
                // Gift / Coupon
                case 3:
    //                form.jLabel13.setText("");
                    
                    //form.m_jName.setText(null);
                    //form.m_jStartDate.setText(null);
                    //form.m_jEndDate.setText(null);
                    //form.m_jStartHour.setText(null);
                    //form.m_jEndHour.setText(null);
                    //form.m_jTypeModel.setSelectedKey(null);
                    //form.m_jArticle.setText(null);
                    form.m_jCategory.setText(null);
                    form.m_jAmount.setText(null);
                    //form.m_jMin.setText(null);
                    //form.m_jMax.setText(null);
                    //form.m_jStepAmount.setText(null);
                    //form.m_jStepQty.setText(null);
                    //form.m_jBonusArticle.setText(null);
                    //form.m_jBonusProd.setText(null);
                    
                    break;
    
                //Get X% of discount on the cheapest article of a category
                case 4:
    //                form.jLabel13.setText("%");
    
                    //form.m_jName.setText(null);
                    //form.m_jStartDate.setText(null);
                    //form.m_jEndDate.setText(null);
                    //form.m_jStartHour.setText(null);
                    //form.m_jEndHour.setText(null);
                    //form.m_jTypeModel.setSelectedKey(null);
                    form.m_jArticle.setText(null);
                    //form.m_jCategory.setText(null);
                    //form.m_jAmount.setText(null);
                    //form.m_jMin.setText(null);
                    //form.m_jMax.setText(null);
                    form.m_jStepAmount.setText(null);
                    form.m_jStepQty.setText(null);
                    form.m_jBonusArticle.setText(null);
                    form.m_jBonusProd.setText(null);
                    
                    break;
    
                //Mix'n'Match (Buy 2 get 3)  
                case 5:
    //                form.jLabel13.setText("");
                    
                    //form.m_jName.setText(null);
                    //form.m_jStartDate.setText(null);
                    //form.m_jEndDate.setText(null);
                    //form.m_jStartHour.setText(null);
                    //form.m_jEndHour.setText(null);
                    //form.m_jTypeModel.setSelectedKey(null);
                    //form.m_jArticle.setText(null);
                    form.m_jCategory.setText(null);
                    form.m_jAmount.setText(null);
                    //form.m_jMin.setText(null);
                    //form.m_jMax.setText(null);
                    form.m_jStepAmount.setText(null);
                    //form.m_jStepQty.setText(null);
                    form.m_jBonusArticle.setText(null);
                    form.m_jBonusProd.setText(null);
                    
                    break;
                    
                // discount in % by category
                case 6:
    //                form.jLabel13.setText("%");
                    
                    //form.m_jName.setText(null);
                    //form.m_jStartDate.setText(null);
                    //form.m_jEndDate.setText(null);
                    //form.m_jStartHour.setText(null);
                    //form.m_jEndHour.setText(null);
                    //form.m_jTypeModel.setSelectedKey(null);
                    //form.m_jArticle.setText(null);
                    //form.m_jCategory.setText(null);
                    //form.m_jAmount.setText(null);
                    form.m_jMin.setText(null);
                    form.m_jMax.setText(null);
                    form.m_jStepAmount.setText(null);
                    form.m_jStepQty.setText(null);
                    //form.m_jBonusArticle.setText(null);
                    form.m_jBonusProd.setText(null);
                    
                    break;
    
            }
        }
    
    
    }                                  

        void getCatID(String name) throws BasicException {
            Connection connection;// = null;
            PreparedStatement preparedStatement = null;
            ResultSet resultSet;// = null;
            String prodname = null;
    
            PropertyUtils properties = new PropertyUtils();
    
            try {
    
                String driverName = properties.getDriverName();
                Class.forName(driverName);
    
                String url = properties.getUrl();
                String username = properties.getDBUser();
                String password = properties.getDBPassword();
                connection = (Connection) DriverManager.getConnection(url, username, password);
    
                preparedStatement = connection.prepareStatement("SELECT * FROM CATEGORIES WHERE NAME = ?");
                preparedStatement.setString(1, name);
                resultSet = preparedStatement.executeQuery();
                while (resultSet.next()) {
                    String id = resultSet.getString("ID");
                    
                        form.m_jCategory.setText(id);
                    
                }
    
                connection.close();
            } catch (ClassNotFoundException e) {
                // Could not find the database driver
            } catch (SQLException e) {
                // Could not connect to the database
    
    
            }
    }
        
        void getCatName(String Id) throws BasicException {
            Connection connection;// = null;
            PreparedStatement preparedStatement = null;
            ResultSet resultSet;// = null;
            String prodname = null;
    
            PropertyUtils properties = new PropertyUtils();
    
            try {
    
                String driverName = properties.getDriverName();
                Class.forName(driverName);
    
                String url = properties.getUrl();
                String username = properties.getDBUser();
                String password = properties.getDBPassword();
                connection = (Connection) DriverManager.getConnection(url, username, password);
    
                preparedStatement = connection.prepareStatement("SELECT * FROM CATEGORIES WHERE ID = ?");
                preparedStatement.setString(1, Id);
                resultSet = preparedStatement.executeQuery();
                while (resultSet.next()) {
                    String name = resultSet.getString("NAME");
                    
                    int ii=form.m_jCatName.getItemCount();
                    for(int i=1; i<ii; i++){
                        String a = form.m_jCatModel.getElementAt(i).toString();
                        String b = name;
                        if(a.equals(b)){
                            //form.m_jCatModel.setSelectedKey(i);
                            form.m_jCatModel.setSelectedItem(name);
                        }
                    }
                    
                }
    
                connection.close();
            } catch (ClassNotFoundException e) {
                // Could not find the database driver
            } catch (SQLException e) {
                // Could not connect to the database
    
    
            }
    }
        
        void getProdName(String Id) throws BasicException {
            Connection connection;// = null;
            PreparedStatement preparedStatement = null;
            ResultSet resultSet;// = null;
            String prodname = null;
    
            PropertyUtils properties = new PropertyUtils();
    
            try {
    
                String driverName = properties.getDriverName();
                Class.forName(driverName);
    
                String url = properties.getUrl();
                String username = properties.getDBUser();
                String password = properties.getDBPassword();
                connection = (Connection) DriverManager.getConnection(url, username, password);
    
                preparedStatement = connection.prepareStatement("SELECT * FROM PRODUCTS WHERE ID = ?");
                preparedStatement.setString(1, Id);
                resultSet = preparedStatement.executeQuery();
                while (resultSet.next()) {
                    String id = resultSet.getString("NAME");
                    form.m_jProdName.setText(id);
                }
    
                connection.close();
            } catch (ClassNotFoundException e) {
                // Could not find the database driver
            } catch (SQLException e) {
                // Could not connect to the database
    
    
            }
    }
        
        void getBonusName(String Id) throws BasicException {
            Connection connection;// = null;
            PreparedStatement preparedStatement = null;
            ResultSet resultSet;// = null;
            String prodname = null;
    
            PropertyUtils properties = new PropertyUtils();
    
            try {
    
                String driverName = properties.getDriverName();
                Class.forName(driverName);
    
                String url = properties.getUrl();
                String username = properties.getDBUser();
                String password = properties.getDBPassword();
                connection = (Connection) DriverManager.getConnection(url, username, password);
    
                preparedStatement = connection.prepareStatement("SELECT * FROM PRODUCTS WHERE ID = ?");
                preparedStatement.setString(1, Id);
                resultSet = preparedStatement.executeQuery();
                while (resultSet.next()) {
                    String id = resultSet.getString("NAME");
                    form.m_jBonusProd.setText(id);
                }
    
                connection.close();
            } catch (ClassNotFoundException e) {
                // Could not find the database driver
            } catch (SQLException e) {
                // Could not connect to the database
    
    
            }
    }
}
