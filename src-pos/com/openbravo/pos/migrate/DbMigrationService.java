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

package com.openbravo.pos.migrate;

import com.openbravo.data.loader.SequenceNameValidator;
import com.openbravo.data.loader.SequenceValueValidator;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;

/**
 * Copia las tablas y secuencias durante la migracion de base de datos.
 */
class DbMigrationService {

    private String lastSql;

    String getLastSql() {
        return lastSql;
    }

    String[] copyTables(Connection con, Connection con2, String sdbmanager) throws SQLException {
        String ticketsnum = null;
        String ticketsnumRefund = null;
        String ticketsnumPayment = null;
        Statement stmt = (Statement) con.createStatement();
        ResultSet rs;
        PreparedStatement pstmt;

        // copy attribute table       
                            lastSql = "SELECT * FROM ATTRIBUTE";
                            rs = stmt.executeQuery(lastSql);
                            while (rs.next()) {
                                lastSql = "INSERT INTO ATTRIBUTE (ID, NAME) VALUES (?, ?)";
                                pstmt = con2.prepareStatement(lastSql);
                                pstmt.setString(1, rs.getString("ID"));
                                pstmt.setString(2, rs.getString("NAME"));
                                pstmt.executeUpdate();
                            }

        //  copy attributeinstance table        
                            lastSql = "SELECT * FROM ATTRIBUTEINSTANCE";
                            while (rs.next()) {
                                lastSql = "INSERT INTO ATTRIBUTEINSTANCE (ID, ATTRIBUTEINSTANCE_ID, ATTRIBUTE_ID, VALUE) VALUES (?, ?, ?, ?)";
                                pstmt = con2.prepareStatement(lastSql);
                                pstmt.setString(1, rs.getString("ID"));
                                pstmt.setString(2, rs.getString("ATTRIBUTEINSTANCE_ID"));
                                pstmt.setString(3, rs.getString("ATTRIBUTE_ID"));
                                pstmt.setString(4, rs.getString("VALUE"));
                                pstmt.executeUpdate();
                            }

        // copy attributeset table       
                            lastSql = "SELECT * FROM ATTRIBUTESET";
                            rs = stmt.executeQuery(lastSql);
                            while (rs.next()) {
                                lastSql = "INSERT INTO ATTRIBUTESET (ID, NAME) VALUES (?, ?)";
                                pstmt = con2.prepareStatement(lastSql);
                                pstmt.setString(1, rs.getString("ID"));
                                pstmt.setString(2, rs.getString("NAME"));
                                pstmt.executeUpdate();
                            }

        // copy attributesetinstance table       
                            lastSql = "SELECT * FROM ATTRIBUTESETINSTANCE";
                            rs = stmt.executeQuery(lastSql);
                            while (rs.next()) {
                                lastSql = "INSERT INTO ATTRIBUTESETINSTANCE (ID, ATTRIBUTESET_ID, DESCRIPTION) VALUES (?, ?, ?)";
                                pstmt = con2.prepareStatement(lastSql);
                                pstmt.setString(1, rs.getString("ID"));
                                pstmt.setString(2, rs.getString("ATTRIBUTESET_ID"));
                                pstmt.setString(3, rs.getString("DESCRIPTION"));
                                pstmt.executeUpdate();
                            }

        // copy attributeuse table       
                            lastSql = "SELECT * FROM ATTRIBUTEUSE";
                            rs = stmt.executeQuery(lastSql);
                            while (rs.next()) {
                                lastSql = "INSERT INTO ATTRIBUTEUSE(ID, ATTRIBUTESET_ID, ATTRIBUTE_ID, LINENO) VALUES (?, ?, ?, ?)";
                                pstmt = con2.prepareStatement(lastSql);
                                pstmt.setString(1, rs.getString("ID"));
                                pstmt.setString(2, rs.getString("ATTRIBUTESET_ID"));
                                pstmt.setString(3, rs.getString("ATTRIBUTE_ID"));
                                pstmt.setInt(4, rs.getInt("LINENO"));
                                pstmt.executeUpdate();
                            }

        // copy attributevalue table       
                            lastSql = "SELECT * FROM ATTRIBUTEVALUE";
                            rs = stmt.executeQuery(lastSql);
                            while (rs.next()) {
                                lastSql = "INSERT INTO ATTRIBUTEVALUE (ID, ATTRIBUTE_ID, VALUE) VALUES (?, ?, ?)";
                                pstmt = con2.prepareStatement(lastSql);
                                pstmt.setString(1, rs.getString("ID"));
                                pstmt.setString(2, rs.getString("ATTRIBUTE_ID"));
                                pstmt.setString(3, rs.getString("VALUE"));
                                pstmt.executeUpdate();
                            }

        // copy breaks table       
                            lastSql = "SELECT * FROM BREAKS";
                            rs = stmt.executeQuery(lastSql);
                            while (rs.next()) {
                                lastSql = "INSERT INTO BREAKS(ID, NAME, NOTES, VISIBLE) VALUES (?, ?, ?, ?)";
                                pstmt = con2.prepareStatement(lastSql);
                                pstmt.setString(1, rs.getString("ID"));
                                pstmt.setString(2, rs.getString("NAME"));
                                pstmt.setString(3, rs.getString("NOTES"));
                                pstmt.setBoolean(4, rs.getBoolean("VISIBLE"));
                                pstmt.executeUpdate();
                            }

        // copy categories table       
                            lastSql = "SELECT * FROM CATEGORIES";
                            rs = stmt.executeQuery(lastSql);
                            while (rs.next()) {
                                lastSql = "INSERT INTO CATEGORIES(ID, NAME, PARENTID, IMAGE, TEXTTIP, CATSHOWNAME ) VALUES (?, ?, ?, ?, ?, ?)";
                                pstmt = con2.prepareStatement(lastSql);
                                pstmt.setString(1, rs.getString("ID"));
                                pstmt.setString(2, rs.getString("NAME"));
                                pstmt.setString(3, rs.getString("PARENTID"));
                                pstmt.setBytes(4, rs.getBytes("IMAGE"));
                                pstmt.setString(5, rs.getString("TEXTTIP"));
                                pstmt.setBoolean(6, rs.getBoolean("CATSHOWNAME"));

                                pstmt.executeUpdate();                        
                            }

        // copy closedcash  table       
                            lastSql = "SELECT * FROM CLOSEDCASH";
                            rs = stmt.executeQuery(lastSql);
                            while (rs.next()) {
                                lastSql = "INSERT INTO CLOSEDCASH(MONEY, HOST, HOSTSEQUENCE, DATESTART, DATEEND ) VALUES (?, ?, ?, ?, ?)";
                                pstmt = con2.prepareStatement(lastSql);
                                pstmt.setString(1, rs.getString("MONEY"));
                                pstmt.setString(2, rs.getString("HOST"));
                                pstmt.setInt(3, rs.getInt("HOSTSEQUENCE"));
                                pstmt.setTimestamp(4, rs.getTimestamp("DATESTART"));
                                pstmt.setTimestamp(5, rs.getTimestamp("DATEEND"));
                                pstmt.executeUpdate();
                            }



        // copy csvimport  table       
                            lastSql = "SELECT * FROM CSVIMPORT";
                            rs = stmt.executeQuery(lastSql);
                            while (rs.next()) {
                                lastSql = "INSERT INTO CSVIMPORT (ID, ROWNUMBER, CSVERROR, REFERENCE, CODE, NAME, PRICEBUY, PRICESELL, PREVIOUSBUY, PREVIOUSSELL, CATEGORY  ) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";
                                pstmt = con2.prepareStatement(lastSql);
                                pstmt.setString(1, rs.getString("ID"));
                                pstmt.setString(2, rs.getString("ROWNUMBER"));
                                pstmt.setString(3, rs.getString("CSVERROR"));
                                pstmt.setString(4, rs.getString("REFERENCE"));
                                pstmt.setString(5, rs.getString("CODE"));
                                pstmt.setString(6, rs.getString("NAME"));
                                pstmt.setDouble(7, rs.getDouble("PRICEBUY"));
                                pstmt.setDouble(8, rs.getDouble("PRICESELL"));
                                pstmt.setDouble(9, rs.getDouble("PREVIOUSBUY"));
                                pstmt.setDouble(10, rs.getDouble("PREVIOUSSELL"));
                                pstmt.setString(11, rs.getString("CATEGORY"));
                                pstmt.executeUpdate();
                            }



        // copy CUSTOMERS  table       
                            lastSql = "SELECT * FROM CUSTOMERS";
                            rs = stmt.executeQuery(lastSql);
                            while (rs.next()) {
                                lastSql = "INSERT INTO CUSTOMERS (ID, SEARCHKEY, TAXID, NAME, TAXCATEGORY, CARD, MAXDEBT, ADDRESS, ADDRESS2, POSTAL, CITY,  REGION, COUNTRY, FIRSTNAME, LASTNAME, EMAIL, PHONE, PHONE2, FAX, NOTES, VISIBLE, CURDATE, CURDEBT )"
                                        + " VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";
                                pstmt = con2.prepareStatement(lastSql);
                                pstmt.setString(1, rs.getString("ID"));
                                pstmt.setString(2, rs.getString("SEARCHKEY"));
                                pstmt.setString(3, rs.getString("TAXID"));
                                pstmt.setString(4, rs.getString("NAME"));
                                pstmt.setString(5, rs.getString("TAXCATEGORY"));
                                pstmt.setString(6, rs.getString("CARD"));
                                pstmt.setDouble(7, rs.getDouble("MAXDEBT"));
                                pstmt.setString(8, rs.getString("ADDRESS"));
                                pstmt.setString(9, rs.getString("ADDRESS2"));
                                pstmt.setString(10, rs.getString("POSTAL"));
                                pstmt.setString(11, rs.getString("CITY"));
                                pstmt.setString(12, rs.getString("REGION"));
                                pstmt.setString(13, rs.getString("COUNTRY"));
                                pstmt.setString(14, rs.getString("FIRSTNAME"));
                                pstmt.setString(15, rs.getString("LASTNAME"));
                                pstmt.setString(16, rs.getString("EMAIL"));
                                pstmt.setString(17, rs.getString("PHONE"));
                                pstmt.setString(18, rs.getString("PHONE2"));
                                pstmt.setString(19, rs.getString("FAX"));
                                pstmt.setString(20, rs.getString("NOTES"));
                                pstmt.setBoolean(21, rs.getBoolean("VISIBLE"));
                                pstmt.setTimestamp(22, rs.getTimestamp("CURDATE"));
                                pstmt.setDouble(23, rs.getDouble("CURDEBT"));
                                pstmt.executeUpdate();
                            }


        // copy FLOORS table       
                            lastSql = "SELECT * FROM FLOORS";
                            rs = stmt.executeQuery(lastSql);
                            while (rs.next()) {
                                lastSql = "INSERT INTO FLOORS (ID, NAME, IMAGE) VALUES (?, ?, ?)";
                                pstmt = con2.prepareStatement(lastSql);
                                pstmt.setString(1, rs.getString("ID"));
                                pstmt.setString(2, rs.getString("NAME"));
                                pstmt.setBytes(3, rs.getBytes("IMAGE"));
                                pstmt.executeUpdate();
                            }



        // copy LEAVES table       
                            lastSql = "SELECT * FROM LEAVES";
                            rs = stmt.executeQuery(lastSql);
                            while (rs.next()) {
                                lastSql = "INSERT INTO LEAVES (ID, PPLID, NAME, STARTDATE, ENDDATE, NOTES) VALUES (?, ?, ?, ?, ?, ?)";
                                pstmt = con2.prepareStatement(lastSql);
                                pstmt.setString(1, rs.getString("ID"));
                                pstmt.setString(2, rs.getString("PPLID"));
                                pstmt.setString(3, rs.getString("NAME"));
                                pstmt.setTimestamp(4, rs.getTimestamp("STARTDATE"));
                                pstmt.setTimestamp(5, rs.getTimestamp("ENDDATE"));
                                pstmt.setString(6, rs.getString("NOTES"));
                                pstmt.executeUpdate();
                            }



        // copy LOCATIONS table       
                            lastSql = "SELECT * FROM LOCATIONS";
                            rs = stmt.executeQuery(lastSql);
                            while (rs.next()) {
                                lastSql = "INSERT INTO LOCATIONS (ID, NAME, ADDRESS) VALUES (?, ?, ?)";
                                pstmt = con2.prepareStatement(lastSql);
                                pstmt.setString(1, rs.getString("ID"));
                                pstmt.setString(2, rs.getString("NAME"));
                                pstmt.setString(3, rs.getString("ADDRESS"));
                                pstmt.executeUpdate();
                            }


        // copy MOORERS TABLE     
                            lastSql = "SELECT * FROM MOORERS";
                            rs = stmt.executeQuery(lastSql);
                            while (rs.next()) {
                                lastSql = "INSERT INTO MOORERS (VESSELNAME, SIZE, DAYS, POWER) VALUES (?, ?, ?, ?)";
                                pstmt = con2.prepareStatement(lastSql);
                                pstmt.setString(1, rs.getString("VESSELNAME"));
                                pstmt.setInt(2, rs.getInt("SIZE"));
                                pstmt.setInt(3, rs.getInt("DAYS"));
                                pstmt.setBoolean(4, rs.getBoolean("POWER"));
                                pstmt.executeUpdate();
                            }



        // copy payments table       
                            lastSql = "SELECT * FROM PAYMENTS";
                            rs = stmt.executeQuery(lastSql);
                            while (rs.next()) {
                                lastSql = "INSERT INTO PAYMENTS (ID, RECEIPT, PAYMENT, TOTAL, TRANSID, NOTES, RETURNMSG) VALUES (?, ?, ?, ?, ?, ?, ?)";
                                pstmt = con2.prepareStatement(lastSql);
                                pstmt.setString(1, rs.getString("ID"));
                                pstmt.setString(2, rs.getString("RECEIPT"));
                                pstmt.setString(3, rs.getString("PAYMENT"));
                                pstmt.setDouble(4, rs.getDouble("TOTAL"));
                                pstmt.setString(5, rs.getString("TRANSID"));
                                pstmt.setString(6, rs.getString("NOTES"));
                                pstmt.setBytes(7, rs.getBytes("RETURNMSG"));
                                pstmt.executeUpdate();
                            }


        // copy PEOPLE table       
                            lastSql = "SELECT * FROM PEOPLE";
                            rs = stmt.executeQuery(lastSql);
                            while (rs.next()) {
                                lastSql = "INSERT INTO PEOPLE (ID, NAME, APPPASSWORD, CARD, ROLE, VISIBLE, IMAGE) VALUES (?, ?, ?, ?, ?, ?, ?)";
                                pstmt = con2.prepareStatement(lastSql);
                                pstmt.setString(1, rs.getString("ID"));
                                pstmt.setString(2, rs.getString("NAME"));
                                pstmt.setString(3, rs.getString("APPPASSWORD"));
                                pstmt.setString(4, rs.getString("CARD"));
                                pstmt.setString(5, rs.getString("ROLE"));
                                pstmt.setBoolean(6, rs.getBoolean("VISIBLE"));
                                pstmt.setBytes(7, rs.getBytes("IMAGE"));
                                pstmt.executeUpdate();
                            }

        // copy Places table         
                            lastSql = "SELECT * FROM PLACES";
                            rs = stmt.executeQuery(lastSql);
                            while (rs.next()) {
                                lastSql = "INSERT INTO PLACES (ID, NAME, X, Y, FLOOR, CUSTOMER, WAITER, TICKETID, TABLEMOVED) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)";
                                pstmt = con2.prepareStatement(lastSql);
                                pstmt.setString(1, rs.getString("ID"));
                                pstmt.setString(2, rs.getString("NAME"));
                                pstmt.setInt(3, rs.getInt("X"));
                                pstmt.setInt(4, rs.getInt("Y"));
                                pstmt.setString(5, rs.getString("FLOOR"));
                                pstmt.setString(6, rs.getString("CUSTOMER"));
                                pstmt.setString(7, rs.getString("WAITER"));
                                pstmt.setString(8, rs.getString("TICKETID"));
                                pstmt.setBoolean(9, rs.getBoolean("TABLEMOVED"));
                                pstmt.executeUpdate();
                            }


        // copy Products  table 
        // JG Aug 2014 - INSERT STOCKUNITS                    
                            lastSql = "SELECT * FROM PRODUCTS";
                            rs = stmt.executeQuery(lastSql);
                            while (rs.next()) {
                                lastSql = "INSERT INTO PRODUCTS (ID, REFERENCE, CODE, CODETYPE, NAME, PRICEBUY, PRICESELL, CATEGORY, TAXCAT, ATTRIBUTESET_ID, STOCKCOST, STOCKVOLUME, IMAGE, ISCOM, ISSCALE, ISKITCHEN, PRINTKB, SENDSTATUS, ISSERVICE, DISPLAY, ATTRIBUTES, ISVPRICE, ISVERPATRIB, TEXTTIP, WARRANTY, STOCKUNITS)"
                                        + " VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";
                                pstmt = con2.prepareStatement(lastSql);
                                pstmt.setString(1, rs.getString("ID"));
                                pstmt.setString(2, rs.getString("REFERENCE"));
                                pstmt.setString(3, rs.getString("CODE"));
                                pstmt.setString(4, rs.getString("CODETYPE"));
                                pstmt.setString(5, rs.getString("NAME"));
                                pstmt.setDouble(6, rs.getDouble("PRICEBUY"));
                                pstmt.setDouble(7, rs.getDouble("PRICESELL"));
                                pstmt.setString(8, rs.getString("CATEGORY"));
                                pstmt.setString(9, rs.getString("TAXCAT"));
                                pstmt.setString(10, rs.getString("ATTRIBUTESET_ID"));
                                pstmt.setDouble(11, rs.getDouble("STOCKCOST"));
                                pstmt.setDouble(12, rs.getDouble("STOCKVOLUME"));
                                pstmt.setBytes(13, rs.getBytes("IMAGE"));
                                pstmt.setBoolean(14, rs.getBoolean("ISCOM"));
                                pstmt.setBoolean(15, rs.getBoolean("ISSCALE"));
                                pstmt.setBoolean(16, rs.getBoolean("ISKITCHEN"));
                                pstmt.setBoolean(17, rs.getBoolean("PRINTKB"));
                                pstmt.setBoolean(18, rs.getBoolean("SENDSTATUS"));
                                pstmt.setBoolean(19, rs.getBoolean("ISSERVICE"));
                                pstmt.setString(20, rs.getString("DISPLAY"));
                                pstmt.setBytes(21, rs.getBytes("ATTRIBUTES"));
                                pstmt.setBoolean(22, rs.getBoolean("ISVPRICE"));
                                pstmt.setBoolean(23, rs.getBoolean("ISVERPATRIB"));
                                pstmt.setString(24, rs.getString("TEXTTIP"));
                                pstmt.setBoolean(25, rs.getBoolean("WARRANTY"));
        // JG Aug 2014 for 3.80 from 3.70
                                pstmt.setDouble(26, rs.getDouble("STOCKUNITS"));                        
        // Dis-Allow Product Control account
                            if (!"xxx999_999xxx_x9x9x9".equals(rs.getString(1))) {
                                pstmt.executeUpdate();
                            }
                        }


        // copy PRODUCTS_CAT table       
                            lastSql = "SELECT * FROM PRODUCTS_CAT";
                            rs = stmt.executeQuery(lastSql);
                            while (rs.next()) {
                                lastSql = "INSERT INTO PRODUCTS_CAT(PRODUCT, CATORDER) VALUES (?, ?)";
                                pstmt = con2.prepareStatement(lastSql);
                                pstmt.setString(1, rs.getString("PRODUCT"));
                                pstmt.setInt(2, rs.getInt("CATORDER"));
        // JG Aug 2014 for 3.80
        // Dis-Allow Product Control account
        if (!"xxx999_999xxx_x9x9x9".equals(rs.getString(1))) {
                                pstmt.executeUpdate();
                            }
                        }


                            // copy PRODUCTS_COM table       
                            lastSql = "SELECT * FROM PRODUCTS_COM";
                            rs = stmt.executeQuery(lastSql);
                            while (rs.next()) {
                                lastSql = "INSERT INTO PRODUCTS_COM(ID, PRODUCT, PRODUCT2 ) VALUES (?, ?, ?)";
                                pstmt = con2.prepareStatement(lastSql);
                                pstmt.setString(1, rs.getString("ID"));
                                pstmt.setString(2, rs.getString("PRODUCT"));
                                pstmt.setString(3, rs.getString("PRODUCT2"));
                                pstmt.executeUpdate();
                            }

                            // copy RECEIPTS table       
                            lastSql = "SELECT * FROM RECEIPTS";
                            rs = stmt.executeQuery(lastSql);
                            while (rs.next()) {
                                lastSql = "INSERT INTO RECEIPTS(ID, MONEY, DATENEW, ATTRIBUTES, PERSON ) VALUES (?, ?, ?, ?, ?)";
                                pstmt = con2.prepareStatement(lastSql);
                                pstmt.setString(1, rs.getString("ID"));
                                pstmt.setString(2, rs.getString("MONEY"));
                                pstmt.setTimestamp(3, rs.getTimestamp("DATENEW"));
                                pstmt.setBytes(4, rs.getBytes("ATTRIBUTES"));
                                pstmt.setString(5, rs.getString("PERSON"));
                                pstmt.executeUpdate();
                            }

        // copy reservation_customers table       
                            lastSql = "SELECT * FROM RESERVATION_CUSTOMERS";
                            rs = stmt.executeQuery(lastSql);
                            while (rs.next()) {
                                lastSql = "INSERT INTO RESERVATION_CUSTOMERS(ID, CUSTOMER) VALUES (?, ?)";
                                pstmt = con2.prepareStatement(lastSql);
                                pstmt.setString(1, rs.getString("ID"));
                                pstmt.setString(2, rs.getString("CUSTOMER"));
                                pstmt.executeUpdate();
                            }

                            // copy reservationS table       
                            lastSql = "SELECT * FROM RESERVATIONS";
                            rs = stmt.executeQuery(lastSql);
                            while (rs.next()) {
                                lastSql = "INSERT INTO RESERVATIONS(ID, CREATED, DATENEW, TITLE, CHAIRS, ISDONE, DESCRIPTION ) VALUES (?, ?, ?, ?, ?, ?, ?)";
                                pstmt = con2.prepareStatement(lastSql);
                                pstmt.setString(1, rs.getString("ID"));
                                pstmt.setTimestamp(2, rs.getTimestamp("CREATED"));
                                pstmt.setTimestamp(3, rs.getTimestamp("DATENEW"));
                                pstmt.setString(4, rs.getString("TITLE"));
                                pstmt.setInt(5, rs.getInt("CHAIRS"));
                                pstmt.setBoolean(6, rs.getBoolean("ISDONE"));
                                pstmt.setString(7, rs.getString("DESCRIPTION"));
                                pstmt.executeUpdate();
                            }


        // copy resources table       
                            lastSql = "SELECT * FROM RESOURCES";
                            rs = stmt.executeQuery(lastSql);
                            while (rs.next()) {
                                lastSql = "INSERT INTO RESOURCES(ID, NAME, RESTYPE, CONTENT) VALUES (?, ?, ?, ?)";
                                pstmt = con2.prepareStatement(lastSql);
                                pstmt.setString(1, rs.getString("ID"));
                                pstmt.setString(2, rs.getString("NAME"));
                                pstmt.setInt(3, rs.getInt("RESTYPE"));
                                pstmt.setBytes(4, rs.getBytes("CONTENT"));
                                pstmt.executeUpdate();
                            }


                            // copy ROLES table       
                            lastSql = "SELECT * FROM ROLES";
                            rs = stmt.executeQuery(lastSql);
                            while (rs.next()) {
                                lastSql = "INSERT INTO ROLES(ID, NAME, PERMISSIONS ) VALUES (?, ?, ?)";
                                pstmt = con2.prepareStatement(lastSql);
                                pstmt.setString(1, rs.getString("ID"));
                                pstmt.setString(2, rs.getString("NAME"));
                                pstmt.setBytes(3, rs.getBytes("PERMISSIONS"));
                                pstmt.executeUpdate();
                            }


                            // copy SHAREDTICKETS table       
                            lastSql = "SELECT * FROM SHAREDTICKETS";
                            rs = stmt.executeQuery(lastSql);
                            while (rs.next()) {
                                lastSql = "INSERT INTO SHAREDTICKETS(ID, NAME, CONTENT, APPUSER, PICKUPID ) VALUES (?, ?, ?, ?, ?)";
                                pstmt = con2.prepareStatement(lastSql);
                                pstmt.setString(1, rs.getString("ID"));
                                pstmt.setString(2, rs.getString("NAME"));
                                pstmt.setBytes(3, rs.getBytes("CONTENT"));
                                pstmt.setBytes(4, rs.getBytes("APPUSER"));
                                pstmt.setInt(5, rs.getInt("PICKUPID"));
                                pstmt.executeUpdate();
                            }


                            // copy SHIFT_BREAKS table       
                            lastSql = "SELECT * FROM SHIFT_BREAKS";
                            rs = stmt.executeQuery(lastSql);
                            while (rs.next()) {
                                lastSql = "INSERT INTO SHIFT_BREAKS(ID, SHIFTID, BREAKID, STARTTIME, ENDTIME ) VALUES (?, ?, ?, ?, ?)";
                                pstmt = con2.prepareStatement(lastSql);
                                pstmt.setString(1, rs.getString("ID"));
                                pstmt.setString(2, rs.getString("SHIFTID"));
                                pstmt.setString(3, rs.getString("BREAKID"));
                                pstmt.setTimestamp(4, rs.getTimestamp("STARTTIME"));
                                pstmt.setTimestamp(5, rs.getTimestamp("ENDTIME"));
                                pstmt.executeUpdate();
                            }


                            // copy SHIFTS table       
                            lastSql = "SELECT * FROM SHIFTS";
                            rs = stmt.executeQuery(lastSql);
                            while (rs.next()) {
                                lastSql = "INSERT INTO SHIFTS(ID, STARTSHIFT, ENDSHIFT, PPLID ) VALUES (?, ?, ?, ?)";
                                pstmt = con2.prepareStatement(lastSql);
                                pstmt.setString(1, rs.getString("ID"));
                                pstmt.setTimestamp(2, rs.getTimestamp("STARTSHIFT"));
                                pstmt.setTimestamp(3, rs.getTimestamp("ENDSHIFT"));
                                pstmt.setString(4, rs.getString("PPLID"));
                                pstmt.executeUpdate();
                            }


                            // copy STOCKCURRENT table       
                            lastSql = "SELECT * FROM STOCKCURRENT";
                            rs = stmt.executeQuery(lastSql);
                            while (rs.next()) {
                                lastSql = "INSERT INTO STOCKCURRENT(LOCATION, PRODUCT, ATTRIBUTESETINSTANCE_ID, UNITS ) VALUES (?, ?, ?, ?)";
                                pstmt = con2.prepareStatement(lastSql);
                                pstmt.setString(1, rs.getString("LOCATION"));
                                pstmt.setString(2, rs.getString("PRODUCT"));
                                pstmt.setString(3, rs.getString("ATTRIBUTESETINSTANCE_ID"));
                                pstmt.setDouble(4, rs.getDouble("UNITS"));
                                pstmt.executeUpdate();
                            }


                            // copy STOCKDIARY table       
                            lastSql = "SELECT * FROM STOCKDIARY";
                            rs = stmt.executeQuery(lastSql);
                            while (rs.next()) {
                                lastSql = "INSERT INTO STOCKDIARY(ID, DATENEW, REASON, LOCATION, PRODUCT, ATTRIBUTESETINSTANCE_ID, UNITS, PRICE, APPUSER ) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)";
                                pstmt = con2.prepareStatement(lastSql);
                                pstmt.setString(1, rs.getString("ID"));
                                pstmt.setTimestamp(2, rs.getTimestamp("DATENEW"));
                                pstmt.setInt(3, rs.getInt("REASON"));
                                pstmt.setString(4, rs.getString("LOCATION"));
                                pstmt.setString(5, rs.getString("PRODUCT"));
                                pstmt.setString(6, rs.getString("ATTRIBUTESETINSTANCE_ID"));
                                pstmt.setDouble(7, rs.getDouble("UNITS"));
                                pstmt.setDouble(8, rs.getDouble("PRICE"));
                                pstmt.setString(9, rs.getString("APPUSER"));
                                pstmt.executeUpdate();
                            }


                            // copy STOCKLEVEL table       
                            lastSql = "SELECT * FROM STOCKLEVEL";
                            rs = stmt.executeQuery(lastSql);
                            while (rs.next()) {
                                lastSql = "INSERT INTO STOCKLEVEL(ID, LOCATION, PRODUCT, STOCKSECURITY, STOCKMAXIMUM ) VALUES (?, ?, ?, ?, ?)";
                                pstmt = con2.prepareStatement(lastSql);
                                pstmt.setString(1, rs.getString("ID"));
                                pstmt.setString(2, rs.getString("LOCATION"));
                                pstmt.setString(3, rs.getString("PRODUCT"));
                                pstmt.setDouble(4, rs.getDouble("STOCKSECURITY"));
                                pstmt.setDouble(5, rs.getDouble("STOCKMAXIMUM"));
                                pstmt.executeUpdate();
                            }

        // copy TAXCATEGORIES table       
                            lastSql = "SELECT * FROM TAXCATEGORIES";
                            rs = stmt.executeQuery(lastSql);
                            while (rs.next()) {
                                lastSql = "INSERT INTO TAXCATEGORIES (ID, NAME) VALUES (?, ?)";
                                pstmt = con2.prepareStatement(lastSql);
                                pstmt.setString(1, rs.getString("ID"));
                                pstmt.setString(2, rs.getString("NAME"));
                                pstmt.executeUpdate();
                            }


        // copy TAXCUSTCATEGORIES table       
                            lastSql = "SELECT * FROM TAXCUSTCATEGORIES";
                            rs = stmt.executeQuery(lastSql);
                            while (rs.next()) {
                                lastSql = "INSERT INTO TAXCUSTCATEGORIES (ID, NAME) VALUES (?, ?)";
                                pstmt = con2.prepareStatement(lastSql);
                                pstmt.setString(1, rs.getString("ID"));
                                pstmt.setString(2, rs.getString("NAME"));
                                pstmt.executeUpdate();
                            }



        // copy TAXES table       
                            lastSql = "SELECT * FROM TAXES";
                            rs = stmt.executeQuery(lastSql);
                            while (rs.next()) {
                                lastSql = "INSERT INTO TAXES (ID, NAME, CATEGORY, CUSTCATEGORY, PARENTID, RATE, RATECASCADE, RATEORDER ) VALUES (?, ?, ?, ?, ?, ?, ?, ?)";
                                pstmt = con2.prepareStatement(lastSql);
                                pstmt.setString(1, rs.getString("ID"));
                                pstmt.setString(2, rs.getString("NAME"));
                                pstmt.setString(3, rs.getString("CATEGORY"));
                                pstmt.setString(4, rs.getString("CUSTCATEGORY"));
                                pstmt.setString(5, rs.getString("PARENTID"));
                                pstmt.setDouble(6, rs.getDouble("RATE"));
                                pstmt.setBoolean(7, rs.getBoolean("RATECASCADE"));
                                pstmt.setInt(8, rs.getInt("RATEORDER"));
                                pstmt.executeUpdate();
                            }


        // copy TAXLINES table       
                            lastSql = "SELECT * FROM TAXLINES";
                            rs = stmt.executeQuery(lastSql);
                            while (rs.next()) {
                                lastSql = "INSERT INTO TAXLINES (ID, RECEIPT, TAXID, BASE, AMOUNT ) VALUES (?, ?, ?, ?, ?)";
                                pstmt = con2.prepareStatement(lastSql);
                                pstmt.setString(1, rs.getString("ID"));
                                pstmt.setString(2, rs.getString("RECEIPT"));
                                pstmt.setString(3, rs.getString("TAXID"));
                                pstmt.setDouble(4, rs.getDouble("BASE"));
                                pstmt.setDouble(5, rs.getDouble("AMOUNT"));
                                pstmt.executeUpdate();
                            }


        // copy THIRDPARTIES table       
                            lastSql = "SELECT * FROM THIRDPARTIES";
                            rs = stmt.executeQuery(lastSql);
                            while (rs.next()) {
                                lastSql = "INSERT INTO THIRDPARTIES (ID, CIF, NAME, ADDRESS, CONTACTCOMM, CONTACTFACT, PAYRULE, FAXNUMBER, PHONENUMBER, MOBILENUMBER, EMAIL, WEBPAGE, NOTES  ) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";
                                pstmt = con2.prepareStatement(lastSql);
                                pstmt.setString(1, rs.getString("ID"));
                                pstmt.setString(2, rs.getString("CIF"));
                                pstmt.setString(3, rs.getString("NAME"));
                                pstmt.setString(4, rs.getString("ADDRESS"));
                                pstmt.setString(5, rs.getString("CONTACTCOMM"));
                                pstmt.setString(6, rs.getString("CONTACTFACT"));
                                pstmt.setString(7, rs.getString("PAYRULE"));
                                pstmt.setString(8, rs.getString("FAXNUMBER"));
                                pstmt.setString(9, rs.getString("PHONENUMBER"));
                                pstmt.setString(10, rs.getString("MOBILENUMBER"));
                                pstmt.setString(11, rs.getString("EMAIL"));
                                pstmt.setString(12, rs.getString("WEBPAGE"));
                                pstmt.setString(13, rs.getString("NOTES"));
                                pstmt.executeUpdate();
                            }

        // copy TICKETLINES table       
                            lastSql = "SELECT * FROM TICKETLINES";
                            rs = stmt.executeQuery(lastSql);
                            while (rs.next()) {
                                lastSql = "INSERT INTO TICKETLINES (TICKET, LINE, PRODUCT, ATTRIBUTESETINSTANCE_ID, UNITS, PRICE, TAXID, ATTRIBUTES ) VALUES (?, ?, ?, ?, ?, ?, ?, ?)";
                                pstmt = con2.prepareStatement(lastSql);
                                pstmt.setString(1, rs.getString("TICKET"));
                                pstmt.setInt(2, rs.getInt("LINE"));
                                pstmt.setString(3, rs.getString("PRODUCT"));
                                pstmt.setString(4, rs.getString("ATTRIBUTESETINSTANCE_ID"));
                                pstmt.setDouble(5, rs.getDouble("UNITS"));
                                pstmt.setDouble(6, rs.getDouble("PRICE"));
                                pstmt.setString(7, rs.getString("TAXID"));
                                pstmt.setBytes(8, rs.getBytes("ATTRIBUTES"));
                                pstmt.executeUpdate();
                            }


        // copy TICKETS table       
                            lastSql = "SELECT * FROM TICKETS";
                            rs = stmt.executeQuery(lastSql);
                            while (rs.next()) {
                                lastSql = "INSERT INTO TICKETS (ID, TICKETTYPE, TICKETID, PERSON, CUSTOMER, STATUS ) VALUES (?, ?, ?, ?, ?, ?)";
                                pstmt = con2.prepareStatement(lastSql);
                                pstmt.setString(1, rs.getString("ID"));
                                pstmt.setInt(2, rs.getInt("TICKETTYPE"));
                                pstmt.setInt(3, rs.getInt("TICKETID"));
                                pstmt.setString(4, rs.getString("PERSON"));
                                pstmt.setString(5, rs.getString("CUSTOMER"));
                                pstmt.setInt(6, rs.getInt("STATUS"));
                                pstmt.executeUpdate();
                            }


        // GET THE SEQUENCE NUMBERS
                            if (("Apache Derby".equals(sdbmanager)) || ("MySQL".equals(sdbmanager))) {
                                lastSql = "SELECT * FROM TICKETSNUM";
                                rs = stmt.executeQuery(lastSql);
                                while (rs.next()) {
                                    ticketsnum = rs.getString("ID");
                                }
                                lastSql = "SELECT * FROM TICKETSNUM_PAYMENT";
                                rs = stmt.executeQuery(lastSql);
                                while (rs.next()) {
                                    ticketsnumPayment = rs.getString("ID");
                                }
                                lastSql = "SELECT * FROM TICKETSNUM_REFUND";
                                rs = stmt.executeQuery(lastSql);
                                while (rs.next()) {
                                    ticketsnumRefund = rs.getString("ID");
                                }
                            } else {
                                lastSql = "SELECT * FROM TICKETSNUM";
                                rs = stmt.executeQuery(lastSql);
                                while (rs.next()) {
                                    ticketsnum = rs.getString("LAST_VALUE");
                                }
                                lastSql = "SELECT * FROM TICKETSNUM_PAYMENT";
                                rs = stmt.executeQuery(lastSql);
                                while (rs.next()) {
                                    ticketsnumPayment = rs.getString("LAST_VALUE");
                                }
                                lastSql = "SELECT * FROM TICKETSNUM_REFUND";
                                rs = stmt.executeQuery(lastSql);
                                while (rs.next()) {
                                    ticketsnumRefund = rs.getString("LAST_VALUE");
                                }
                            }

        return new String[] {ticketsnum, ticketsnumPayment, ticketsnumRefund};
    }

    void writeSequences(Connection con2, String sdbmanager2, String[] seqValues) throws SQLException {
        Statement stmt2 = con2.createStatement();
        try {
            String[] seqNames = {"TICKETSNUM", "TICKETSNUM_PAYMENT", "TICKETSNUM_REFUND"};
            boolean seqTable = "Apache Derby".equals(sdbmanager2) || "MySQL".equals(sdbmanager2);
            for (int i = 0; i < seqNames.length; i++) {
                SequenceNameValidator.validate(seqNames[i]);
                long value = SequenceValueValidator.parse(seqValues[i]);
                if (seqTable) {
                    try (PreparedStatement ps = con2.prepareStatement("UPDATE " + seqNames[i] + " SET ID=?")) {
                        ps.setLong(1, value); ps.executeUpdate();
                    }
                } else {
                    stmt2.executeUpdate("ALTER SEQUENCE " + seqNames[i] + " RESTART WITH " + value);
                }
            }
        } finally {
            stmt2.close();
        }
    }
}
