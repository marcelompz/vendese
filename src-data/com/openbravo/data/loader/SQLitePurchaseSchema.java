//    uniCenta oPOS  - Touch Friendly Point Of Sale
//    Copyright (c) 2009-2027 @vendese
//    http://
//
//    This file is part of uniCenta oPOS.
//
//    uniCenta oPOS is free software: you can redistribute it and/or modify
//    it under the terms of the GNU General Public License as published by
//    the Free Software Foundation, either version 3 of the License, or
//    (at your option) any later version.
//
//    uniCenta oPOS is distributed in the hope that it will be useful,
//    but WITHOUT ANY WARRANTY; without even the implied warranty of
//    MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
//    GNU General Public License for more details.
//
//    You should have received a copy of the GNU General Public License
//    along with uniCenta oPOS.  If not, see <http://www.gnu.org/licenses/>.
package com.openbravo.data.loader;

import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;

/**
 * DDL idempotente de las tablas del modulo ligero de compras en SQLite.
 */
final class SQLitePurchaseSchema {

    private SQLitePurchaseSchema() {
    }

    static void ensure(Connection c) throws SQLException {
        try (Statement st = c.createStatement()) {
            st.executeUpdate("CREATE TABLE IF NOT EXISTS SUPPLIERS ("
                    + "ID TEXT NOT NULL, TAXID TEXT, NAME TEXT NOT NULL, ADDRESS TEXT, CITY TEXT, "
                    + "POSTAL TEXT, PHONE TEXT, EMAIL TEXT, CONTACT TEXT, NOTES TEXT, "
                    + "VISIBLE INTEGER DEFAULT 1 NOT NULL, CREATED TEXT, UPDATED TEXT, "
                    + "PRIMARY KEY (ID))");
            st.executeUpdate("CREATE TABLE IF NOT EXISTS PRODUCT_SUPPLIER ("
                    + "ID TEXT NOT NULL, PRODUCT TEXT NOT NULL, SUPPLIER TEXT NOT NULL, "
                    + "SUPPLIER_CODE TEXT, PRICEBUY REAL, MINORDER REAL, LEADDAYS INTEGER, "
                    + "PREFERRED INTEGER DEFAULT 0 NOT NULL, PRIMARY KEY (ID), "
                    + "CONSTRAINT PRODUCT_SUPPLIER_PRODUCT_FK FOREIGN KEY (PRODUCT) REFERENCES PRODUCTS(ID), "
                    + "CONSTRAINT PRODUCT_SUPPLIER_SUPPLIER_FK FOREIGN KEY (SUPPLIER) REFERENCES SUPPLIERS(ID))");
            st.executeUpdate("CREATE TABLE IF NOT EXISTS PURCHASE_ORDERS ("
                    + "ID TEXT NOT NULL, SUPPLIER TEXT NOT NULL, DATE TEXT NOT NULL, STATUS TEXT NOT NULL, "
                    + "LOCATION TEXT, NOTES TEXT, PERSON TEXT, TOTAL REAL DEFAULT 0 NOT NULL, "
                    + "CREATED TEXT, UPDATED TEXT, PRIMARY KEY (ID), "
                    + "CONSTRAINT PURCHASE_ORDERS_SUPPLIER_FK FOREIGN KEY (SUPPLIER) REFERENCES SUPPLIERS(ID), "
                    + "CONSTRAINT PURCHASE_ORDERS_LOCATION_FK FOREIGN KEY (LOCATION) REFERENCES LOCATIONS(ID), "
                    + "CONSTRAINT PURCHASE_ORDERS_PERSON_FK FOREIGN KEY (PERSON) REFERENCES PEOPLE(ID))");
            st.executeUpdate("CREATE TABLE IF NOT EXISTS PURCHASE_ORDERLINES ("
                    + "ID TEXT NOT NULL, ORDER_ID TEXT NOT NULL, LINE INTEGER NOT NULL, PRODUCT TEXT NOT NULL, "
                    + "ATTSETINSTANCE_ID TEXT, UNITS REAL NOT NULL, PRICE REAL NOT NULL, "
                    + "RECEIVED REAL DEFAULT 0 NOT NULL, NOTES TEXT, PRIMARY KEY (ID), "
                    + "CONSTRAINT PURCHASE_ORDERLINES_ORDER_FK FOREIGN KEY (ORDER_ID) REFERENCES PURCHASE_ORDERS(ID), "
                    + "CONSTRAINT PURCHASE_ORDERLINES_PRODUCT_FK FOREIGN KEY (PRODUCT) REFERENCES PRODUCTS(ID), "
                    + "CONSTRAINT PURCHASE_ORDERLINES_ATTSET_FK FOREIGN KEY (ATTSETINSTANCE_ID) REFERENCES ATTRIBUTESETINSTANCE(ID))");
            st.executeUpdate("CREATE INDEX IF NOT EXISTS SUPPLIERS_TAXID_IDX ON SUPPLIERS(TAXID);");
            st.executeUpdate("CREATE INDEX IF NOT EXISTS SUPPLIERS_NAME_IDX ON SUPPLIERS(NAME);");
            st.executeUpdate("CREATE INDEX IF NOT EXISTS PRODUCT_SUPPLIER_PRODUCT_IDX ON PRODUCT_SUPPLIER(PRODUCT);");
            st.executeUpdate("CREATE INDEX IF NOT EXISTS PRODUCT_SUPPLIER_SUPPLIER_IDX ON PRODUCT_SUPPLIER(SUPPLIER);");
            st.executeUpdate("CREATE INDEX IF NOT EXISTS PURCHASE_ORDERS_STATUS_IDX ON PURCHASE_ORDERS(STATUS);");
            st.executeUpdate("CREATE INDEX IF NOT EXISTS PURCHASE_ORDERS_DATE_IDX ON PURCHASE_ORDERS(DATE);");
            st.executeUpdate("CREATE INDEX IF NOT EXISTS PURCHASE_ORDERS_SUPPLIER_IDX ON PURCHASE_ORDERS(SUPPLIER);");
            st.executeUpdate("CREATE INDEX IF NOT EXISTS PURCHASE_ORDERLINES_ORDER_IDX ON PURCHASE_ORDERLINES(ORDER_ID);");
            st.executeUpdate("CREATE INDEX IF NOT EXISTS PURCHASE_ORDERLINES_PRODUCT_IDX ON PURCHASE_ORDERLINES(PRODUCT);");
        }
    }
}
