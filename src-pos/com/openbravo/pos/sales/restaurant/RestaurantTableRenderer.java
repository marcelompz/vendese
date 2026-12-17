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

package com.openbravo.pos.sales.restaurant;

import com.openbravo.pos.customers.CustomerInfo;
import com.openbravo.pos.forms.AppLocal;
import com.openbravo.pos.forms.AppView;
import com.openbravo.pos.ticket.TicketInfo;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.logging.Level;
import java.util.logging.Logger;
import javax.swing.Icon;
import javax.swing.JButton;
import javax.swing.JLabel;

/**
 * Renders the visual state of restaurant table buttons. Keeps table button
 * rendering logic out of the bag component class.
 */
public class RestaurantTableRenderer {

    private static final Logger logger = Logger.getLogger(RestaurantTableRenderer.class.getName());

    private final AppView m_App;
    private final RestaurantDBUtils restDB;
    private final JLabel m_jText;
    private final JButton m_jbtnReservations;
    private final Icon ICO_OCU_SM;
    private final Icon ICO_WAITER;
    private final Icon ICO_FRE;

    public RestaurantTableRenderer(AppView app, RestaurantDBUtils restDB,
            JLabel jText, JButton jbtnReservations,
            Icon icoOcuSm, Icon icoWaiter, Icon icoFre) {
        this.m_App = app;
        this.restDB = restDB;
        this.m_jText = jText;
        this.m_jbtnReservations = jbtnReservations;
        this.ICO_OCU_SM = icoOcuSm;
        this.ICO_WAITER = icoWaiter;
        this.ICO_FRE = icoFre;
    }

    public void render(List<Place> places, Place clipboard, CustomerInfo customer) {
        if (clipboard == null) {
            if (customer == null) {
                renderSelectTable(places);
            } else {
                renderReceivingCustomer(places, customer);
            }
        } else {
            renderMovingOrMerging(places, clipboard);
        }
    }

    private void renderSelectTable(List<Place> places) {
        m_jText.setText(null);
        boolean showWaiter = boolProp("table.showwaiterdetails");
        boolean showCustomer = boolProp("table.showcustomerdetails");
        String tableColour = m_App.getProperties().getProperty("table.tablecolour");
        String waiterColour = m_App.getProperties().getProperty("table.waitercolour");
        String customerColour = m_App.getProperties().getProperty("table.customercolour");

        Map<String, String> waiterByName = new HashMap<>();
        Map<String, String> waiterById = new HashMap<>();
        Map<String, String> customerByName = new HashMap<>();
        Map<String, String> customerById = new HashMap<>();
        loadPlaceDetails(waiterByName, waiterById, customerByName, customerById);

        for (Place place : places) {
            place.getButton().setEnabled(true);
            String tableName = tableName(tableColour, place.getName());
            String waiterDetails = "";
            String customerDetails = "";

            if (showWaiter) {
                String waiterName = waiterByName.get(place.getName());
                if (waiterName != null && !waiterName.isEmpty()) {
                    waiterDetails = waiterDetail(waiterColour, waiterById.get(place.getId()));
                    place.getButton().setIcon(ICO_OCU_SM);
                }
            }

            if (showCustomer) {
                String customerName = customerByName.get(place.getName());
                if (customerName != null && !customerName.isEmpty()) {
                    customerDetails = customerDetail(customerColour, customerById.get(place.getId()));
                    if (showWaiter && customerName != null && !customerName.isEmpty()) {
                        place.getButton().setIcon(ICO_WAITER);
                    }
                }
            }

            if (showWaiter || showCustomer) {
                place.getButton().setText("<html><center>" + customerDetails + waiterDetails + tableName + "</html>");
            } else {
                place.getButton().setText("<html><center>" + tableName + "</html>");
            }

            if (!place.hasPeople()) {
                place.getButton().setIcon(ICO_FRE);
            }
        }
        m_jbtnReservations.setEnabled(true);
    }

    private void loadPlaceDetails(Map<String, String> waiterByName, Map<String, String> waiterById,
            Map<String, String> customerByName, Map<String, String> customerById) {
        Connection con = null;
        PreparedStatement pstmt = null;
        ResultSet rs = null;
        try {
            con = m_App.getSession().getConnection();
            pstmt = con.prepareStatement("SELECT NAME, ID, WAITER, CUSTOMER FROM PLACES");
            rs = pstmt.executeQuery();
            while (rs.next()) {
                String name = rs.getString("NAME");
                String id = rs.getString("ID");
                String waiter = rs.getString("WAITER");
                String customer = rs.getString("CUSTOMER");
                if (name != null) {
                    waiterByName.put(name, waiter == null ? "" : waiter);
                    customerByName.put(name, customer == null ? "" : customer);
                }
                if (id != null) {
                    waiterById.put(id, waiter == null ? "" : waiter);
                    customerById.put(id, customer == null ? "" : customer);
                }
            }
        } catch (SQLException e) {
            logger.log(Level.SEVERE, "Failed to load place details", e);
        } finally {
            try {
                if (rs != null) {
                    rs.close();
                }
            } catch (SQLException e) {
                logger.log(Level.SEVERE, null, e);
            }
            try {
                if (pstmt != null) {
                    pstmt.close();
                }
            } catch (SQLException e) {
                logger.log(Level.SEVERE, null, e);
            }
        }
    }

    private void renderReceivingCustomer(List<Place> places, CustomerInfo customer) {
        m_jText.setText(AppLocal.getIntString("label.restaurantcustomer", new Object[]{customer.getName()}));
        for (Place place : places) {
            place.getButton().setEnabled(!place.hasPeople());
        }
        m_jbtnReservations.setEnabled(false);
    }

    private void renderMovingOrMerging(List<Place> places, Place clipboard) {
        m_jText.setText(AppLocal.getIntString("label.restaurantmove", new Object[]{clipboard.getName()}));
        for (Place place : places) {
            place.getButton().setEnabled(true);
        }
        m_jbtnReservations.setEnabled(false);
    }

    private boolean boolProp(String key) {
        return Boolean.valueOf(m_App.getProperties().getProperty(key));
    }

    private String tableName(String colour, String name) {
        if (colour == null) {
            return "<style=font-size:9px;font-weight:bold;><font color = black>" + name + "</font></style>";
        }
        return "<style=font-size:9px;font-weight:bold;><font color =" + colour + ">" + name + "</font></style>";
    }

    private String waiterDetail(String colour, String name) {
        if (colour == null) {
            return "<style=font-size:9px;font-weight:bold;><font color = red>" + name + "</font></style><br>";
        }
        return "<style=font-size:9px;font-weight:bold;><font color =" + colour + ">" + name + "</font></style><br>";
    }

    private String customerDetail(String colour, String name) {
        if (colour == null) {
            return "<style=font-size:9px;font-weight:bold;><font color = blue>" + name + "</font></style><br>";
        }
        return "<style=font-size:9px;font-weight:bold;><font color =" + colour + ">" + name + "</font></style><br>";
    }
}
