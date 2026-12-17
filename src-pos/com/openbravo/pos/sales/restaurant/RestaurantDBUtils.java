/*
 * To change this template, choose Tools | Templates
 * and open the template in the editor.
 */
package com.openbravo.pos.sales.restaurant;

import com.openbravo.data.loader.Session;
import com.openbravo.pos.forms.AppView;
import com.openbravo.pos.forms.BeanFactoryException;
import com.openbravo.pos.forms.DataLogicSystem;
import com.openbravo.pos.ticket.TicketInfo;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.logging.Level;
import java.util.logging.Logger;




/**
 *
 * @author JDL
 */


public class RestaurantDBUtils {
    private Session s;
    private Connection con;  
    private PreparedStatement pstmt;
    private String SQL;
    private AppView m_App;
    private static final Logger logger = Logger.getLogger(RestaurantDBUtils.class.getName());

    /**
     *
     */
    protected DataLogicSystem dlSystem;

    /**
     *
     * @param oApp
     */
    public RestaurantDBUtils(AppView oApp) {
        m_App=oApp;
        
                              
//get database connection details        
       try{
            s=m_App.getSession();
            con=s.getConnection();                      
        }
        catch (SQLException e){logger.log(Level.SEVERE, "No session or connection", e);
        }
        

    }

    /**
     *
     * @param newTable
     * @param ticketID
     */
    public void moveCustomer(String newTable, String ticketID){
      String oldTable=getTableDetails(ticketID); 
        if (countTicketIdInTable(ticketID)>1){
            setCustomerNameInTable(getCustomerNameInTable(oldTable),newTable);
            setWaiterNameInTable(getWaiterNameInTable(oldTable),newTable);  
            setTicketIdInTable(ticketID,newTable);
// remove the data for the old table 
            oldTable = getTableMovedName(ticketID);  
                if ((oldTable != null) && (oldTable != newTable)){
                    clearCustomerNameInTable(oldTable);
                    clearWaiterNameInTable(oldTable); 
                    clearTicketIdInTable(oldTable);
                    clearTableMovedFlag(oldTable);
                }
                else{
                    oldTable = getTableMovedName(ticketID);
                    clearTableMovedFlag(oldTable);                    
                }      
        }
  }

    /**
     *
     * @param custName
     * @param tableName
     */
    public void setCustomerNameInTable(String custName, String tableName){
        try{
            SQL = "UPDATE PLACES SET CUSTOMER=? WHERE NAME=?";
            pstmt=con.prepareStatement(SQL);
            pstmt.setString(1,custName); 
            pstmt.setString(2,tableName);    
            pstmt.executeUpdate();
        }catch(Exception e){
            }
    }

    /**
     *
     * @param custName
     * @param tableID
     */
    public void setCustomerNameInTableById(String custName, String tableID){
        try{
            SQL = "UPDATE PLACES SET CUSTOMER=? WHERE ID=?";
            pstmt=con.prepareStatement(SQL);
            pstmt.setString(1,custName); 
            pstmt.setString(2,tableID);    
            pstmt.executeUpdate();
        }catch(Exception e){
            }
    }

    /**
     *
     * @param custName
     * @param ticketID
     */
    public void setCustomerNameInTableByTicketId(String custName, String ticketID){
        try{
            SQL = "UPDATE PLACES SET CUSTOMER=? WHERE TICKETID=?";
            pstmt=con.prepareStatement(SQL);
            pstmt.setString(1,custName); 
            pstmt.setString(2,ticketID);    
            pstmt.executeUpdate();
        }catch(Exception e){
            }
}

    /**
     *
     * @param tableName
     * @return
     */
    public String getCustomerNameInTable(String tableName){
        return queryString("SELECT CUSTOMER FROM PLACES WHERE NAME=?", tableName, "");
  }

    /**
     *
     * @param tableId
     * @return
     */
    public String getCustomerNameInTableById(String tableId){
        return queryString("SELECT CUSTOMER FROM PLACES WHERE ID=?", tableId, "");
  }

    /**
     *
     * @param tableName
     */
    public void clearCustomerNameInTable(String tableName){
        try{
            SQL = "UPDATE PLACES SET CUSTOMER=null WHERE NAME=?";
            pstmt=con.prepareStatement(SQL);
            pstmt.setString(1,tableName);     
            pstmt.executeUpdate();
        }catch(Exception e){
            }
    }

    /**
     *
     * @param tableID
     */
    public void clearCustomerNameInTableById(String tableID){
        try{
            SQL = "UPDATE PLACES SET CUSTOMER=null WHERE ID=?";
            pstmt=con.prepareStatement(SQL);
            pstmt.setString(1,tableID);     
            pstmt.executeUpdate();
        }catch(Exception e){
            }
    }

    /**
     *
     * @param waiterName
     * @param tableName
     */
    public void setWaiterNameInTable(String waiterName, String tableName){
        try{
            SQL = "UPDATE PLACES SET WAITER=? WHERE NAME=?";
            pstmt=con.prepareStatement(SQL);
            pstmt.setString(1,waiterName); 
            pstmt.setString(2,tableName);    
            pstmt.executeUpdate();
        }catch(Exception e){
            }
    }
  
    /**
     *
     * @param waiterName
     * @param tableID
     */
    public void setWaiterNameInTableById(String waiterName, String tableID){
        try{
            SQL = "UPDATE PLACES SET WAITER=? WHERE ID=?";
            pstmt=con.prepareStatement(SQL);
            pstmt.setString(1,waiterName); 
            pstmt.setString(2,tableID);    
            pstmt.executeUpdate();
        }catch(Exception e){
            }
    }

    /**
     *
     * @param tableName
     * @return
     */
    public String getWaiterNameInTable(String tableName){
        return queryString("SELECT WAITER FROM PLACES WHERE NAME=?", tableName, "");
  }

    /**
     *
     * @param tableID
     * @return
     */
    public String getWaiterNameInTableById(String tableID){
        return queryString("SELECT WAITER FROM PLACES WHERE ID=?", tableID, "");
  }

    /**
     *
     * @param tableName
     */
    public void clearWaiterNameInTable(String tableName){
        try{
            SQL = "UPDATE PLACES SET WAITER=null WHERE NAME=?";
            pstmt=con.prepareStatement(SQL);
            pstmt.setString(1,tableName);     
            pstmt.executeUpdate();
        }catch(Exception e){
            }
       }

    /**
     *
     * @param tableID
     */
    public void clearWaiterNameInTableById(String tableID){
        try{
            SQL = "UPDATE PLACES SET WAITER=null WHERE ID=?";
            pstmt=con.prepareStatement(SQL);
            pstmt.setString(1,tableID);     
            pstmt.executeUpdate();
        }catch(Exception e){
            }
       }

    /**
     *
     * @param ID
     * @return
     */
    public String getTicketIdInTable(String ID){
        return queryString("SELECT TICKETID FROM PLACES WHERE ID=?", ID, "");
  }  

    /**
     *
     * @param TicketID
     * @param tableName
     */
    public void setTicketIdInTable(String TicketID, String tableName){
        try{
            SQL = "UPDATE PLACES SET TICKETID=? WHERE NAME=?";
            pstmt=con.prepareStatement(SQL);
            pstmt.setString(1,TicketID); 
            pstmt.setString(2,tableName);    
            pstmt.executeUpdate();
        }catch(Exception e){
            }
    }

    /**
     *
     * @param tableName
     */
    public void clearTicketIdInTable(String tableName){
        try{
            SQL = "UPDATE PLACES SET TICKETID=null WHERE NAME=?";
            pstmt=con.prepareStatement(SQL);
            pstmt.setString(1,tableName);     
            pstmt.executeUpdate();
        }catch(Exception e){
            }
       }

    /**
     *
     * @param tableID
     */
    public void clearTicketIdInTableById(String tableID){
        try{
            SQL = "UPDATE PLACES SET TICKETID=null WHERE ID=?";
            pstmt=con.prepareStatement(SQL);
            pstmt.setString(1,tableID);     
            pstmt.executeUpdate();
        }catch(Exception e){
            }
       }

    /**
     *
     * @param ticketID
     * @return
     */
    public Integer countTicketIdInTable(String ticketID){
        try (PreparedStatement statement = con.prepareStatement(
                "SELECT COUNT(*) AS RECORDCOUNT FROM PLACES WHERE TICKETID=?")) {
            statement.setString(1, ticketID);
            try (ResultSet resultSet = statement.executeQuery()) {
                if (resultSet.next()) {
                    return resultSet.getInt("RECORDCOUNT");
                }
            }
        } catch (Exception e) {
        }
        return 0;
 }

    /**
     *
     * @param ticketID
     * @return
     */
    public String getTableDetails (String ticketID){
        return queryString("SELECT NAME FROM PLACES WHERE TICKETID=?", ticketID, "");
   }

    /**
     *
     * @param tableID
     */
    public void setTableMovedFlag (String tableID){
        try{
            SQL = "UPDATE PLACES SET TABLEMOVED='true' WHERE ID=?";
            pstmt=con.prepareStatement(SQL);
            pstmt.setString(1,tableID);     
            pstmt.executeUpdate();
        }catch(Exception e){
            }
       }

    /**
     *
     * @param ticketID
     * @return
     */
    public String getTableMovedName (String ticketID){
        return queryString("SELECT NAME FROM PLACES WHERE TICKETID=? AND TABLEMOVED='true'", ticketID, null);
       }  

    /**
     *
     * @param ticketID
     * @return
     */
    public Boolean getTableMovedFlag (String ticketID){
        try (PreparedStatement statement = con.prepareStatement(
                "SELECT TABLEMOVED FROM PLACES WHERE TICKETID=?")) {
            statement.setString(1, ticketID);
            try (ResultSet resultSet = statement.executeQuery()) {
                if (resultSet.next()) {
                    return resultSet.getBoolean("TABLEMOVED");
                }
            }
        } catch (Exception e) {
        }
        return false;
       }

    /**
     *
     * @param tableID
     */
    public void clearTableMovedFlag (String tableID){
        try{
            SQL = "UPDATE PLACES SET TABLEMOVED='false' WHERE NAME=?";
            pstmt=con.prepareStatement(SQL);
            pstmt.setString(1,tableID);     
            pstmt.executeUpdate();
        }catch(Exception e){
            }
       }  

    private String queryString(String sql, String param, String defaultValue) {
        try (PreparedStatement statement = con.prepareStatement(sql)) {
            statement.setString(1, param);
            try (ResultSet resultSet = statement.executeQuery()) {
                if (resultSet.next()) {
                    return resultSet.getString(1);
                }
            }
        } catch (Exception e) {
        }
        return defaultValue;
    }
 
}

