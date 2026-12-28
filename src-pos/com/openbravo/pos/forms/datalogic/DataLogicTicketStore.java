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

package com.openbravo.pos.forms.datalogic;

import com.openbravo.basic.BasicException;
import com.openbravo.data.loader.*;
import com.openbravo.data.model.Field;
import com.openbravo.data.model.Row;
import com.openbravo.format.Formats;
import com.openbravo.pos.forms.AppLocal;
import com.openbravo.pos.inventory.*;
import com.openbravo.pos.mant.FloorsInfo;
import com.openbravo.pos.payment.PaymentInfo;
import com.openbravo.pos.payment.PaymentInfoTicket;
import com.openbravo.pos.forms.Payments;
import com.openbravo.pos.customers.CustomerInfoExt;
import com.openbravo.pos.ticket.*;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.Date;
import java.util.List;
import java.util.UUID;
import java.util.logging.Level;
import java.util.logging.Logger;

public class DataLogicTicketStore {

    protected Session s;
    protected Datas[] stockdiaryDatas;
    protected Datas[] paymenttabledatas;
    protected Datas[] stockdatas;
    private static final Logger logger = Logger.getLogger("com.openbravo.pos.forms.datalogic.DataLogicTicketStore");

    public DataLogicTicketStore() {
        stockdiaryDatas = new Datas[] {
            Datas.STRING, 
            Datas.TIMESTAMP, 
            Datas.INT, 
            Datas.STRING, 
            Datas.STRING, 
            Datas.STRING, 
            Datas.DOUBLE, 
            Datas.DOUBLE, 
            Datas.STRING};
        paymenttabledatas = new Datas[] {
            Datas.STRING, 
            Datas.STRING, 
            Datas.TIMESTAMP, 
            Datas.STRING, 
            Datas.STRING, 
            Datas.DOUBLE, 
            Datas.STRING,
            Datas.STRING};
        stockdatas = new Datas[] {
            Datas.STRING, 
            Datas.STRING, 
            Datas.STRING, 
            Datas.DOUBLE, 
            Datas.DOUBLE, 
            Datas.DOUBLE};
    }

    public void init(Session s) {
        this.s = s;
    }

    public final java.util.List<Object> getPaymentMovements(String money) throws com.openbravo.basic.BasicException {
        java.util.List<Object> result = new java.util.ArrayList<Object>();
        try (java.sql.PreparedStatement ps = s.getConnection().prepareStatement(
                "SELECT R.DATENEW, P.PAYMENT, P.TOTAL, P.NOTES, P.PERSON "
                + "FROM PAYMENTS P JOIN RECEIPTS R ON P.RECEIPT = R.ID "
                + "WHERE R.MONEY = ? ORDER BY R.DATENEW DESC")) {
            ps.setString(1, money);
            try (java.sql.ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    result.add(new Object[] {
                        rs.getTimestamp("DATENEW"),
                        rs.getString("PAYMENT"),
                        rs.getDouble("TOTAL"),
                        rs.getString("NOTES"),
                        rs.getString("PERSON")
                    });
                }
            }
        } catch (java.sql.SQLException e) {
            throw new com.openbravo.basic.BasicException(e);
        }
        return result;
    }

    public final SentenceList getTicketsList() {
         return new StaticSentence(s
            , new QBFBuilder(
            "SELECT "
                 + "T.TICKETID, "
                 + "T.TICKETTYPE, "
                 + "R.DATENEW, "
                 + "P.NAME, "
                 + "C.NAME, "
                 + "SUM(PM.TOTAL) "
                 + "FROM RECEIPTS "
                 + "R JOIN TICKETS T ON R.ID = T.ID LEFT OUTER JOIN PAYMENTS PM "
                 + "ON R.ID = PM.RECEIPT LEFT OUTER JOIN CUSTOMERS C "
                 + "ON C.ID = T.CUSTOMER LEFT OUTER JOIN PEOPLE P ON T.PERSON = P.ID "
                 + "WHERE ?(QBF_FILTER) "
                 + "GROUP BY "
                 + "T.ID, "
                 + "T.TICKETID, "
                 + "T.TICKETTYPE, "
                 + "R.DATENEW, "
                 + "P.NAME, "
                 + "C.NAME "
                 + "ORDER BY R.DATENEW DESC, T.TICKETID", 
                 new String[] {"T.TICKETID", "T.TICKETTYPE", "PM.TOTAL", "R.DATENEW", "R.DATENEW", "P.NAME", "C.NAME"})
            , new SerializerWriteBasic(new Datas[] {
                Datas.OBJECT, Datas.INT, 
                Datas.OBJECT, Datas.INT, 
                Datas.OBJECT, Datas.DOUBLE, 
                Datas.OBJECT, Datas.TIMESTAMP, 
                Datas.OBJECT, Datas.TIMESTAMP, 
                Datas.OBJECT, Datas.STRING, 
                Datas.OBJECT, Datas.STRING})
            , new SerializerReadClass(FindTicketsInfo.class));
    }

    public final Integer getNextPickupIndex() throws BasicException {
        return (Integer) s.DB.getSequenceSentence(s, "PICKUP_NUMBER").find();
    }

    public final Integer getNextTicketIndex() throws BasicException {
        return (Integer) s.DB.getSequenceSentence(s, "TICKETSNUM").find();
    }

    public final Integer getNextTicketRefundIndex() throws BasicException {
        return (Integer) s.DB.getSequenceSentence(s, "TICKETSNUM_REFUND").find();
    }

    public final Integer getNextTicketPaymentIndex() throws BasicException {
        return (Integer) s.DB.getSequenceSentence(s, "TICKETSNUM_PAYMENT").find();
    }

    public final TicketInfo loadTicket(final int tickettype, final int ticketid) throws BasicException {
        TicketInfo ticket = (TicketInfo) new PreparedSentence(s
                , "SELECT "
                + "T.ID, "
                + "T.TICKETTYPE, "
                + "T.TICKETID, "
                + "R.DATENEW, "
                + "R.MONEY, "
                + "R.ATTRIBUTES, "
                + "P.ID, "
                + "P.NAME, "
                + "T.CUSTOMER "
                + "FROM RECEIPTS R "
                + "JOIN TICKETS T ON R.ID = T.ID "
                + "LEFT OUTER JOIN PEOPLE P ON T.PERSON = P.ID "
                + "WHERE T.TICKETTYPE = ? AND T.TICKETID = ? "
                + "ORDER BY R.DATENEW DESC"
                , SerializerWriteParams.INSTANCE
                , new SerializerReadClass(TicketInfo.class))
                .find(new DataParams() {@Override
 public void writeValues() throws BasicException {
                    setInt(1, tickettype);
                    setInt(2, ticketid);
                }});
        if (ticket != null) {

            String customerid = ticket.getCustomerId();
            ticket.setCustomer(customerid == null
                    ? null
                    : loadCustomerExt(customerid));

            ticket.setLines(new PreparedSentence(s
                , "SELECT L.TICKET, L.LINE, L.PRODUCT, L.ATTRIBUTESETINSTANCE_ID, L.UNITS, L.PRICE, T.ID, T.NAME, T.CATEGORY, T.CUSTCATEGORY, T.PARENTID, T.RATE, T.RATECASCADE, T.RATEORDER, L.ATTRIBUTES " +
                  "FROM TICKETLINES L, TAXES T WHERE L.TAXID = T.ID AND L.TICKET = ? ORDER BY L.LINE"
                , SerializerWriteString.INSTANCE
                , new SerializerReadClass(TicketLineInfo.class)).<TicketLineInfo>list(ticket.getId()));
            ticket.setPayments(new PreparedSentence(s
                , "SELECT PAYMENT, TOTAL, TRANSID, TENDERED, CARDNAME FROM PAYMENTS WHERE RECEIPT = ?"
                , SerializerWriteString.INSTANCE
                , new SerializerReadClass(PaymentInfoTicket.class)).<PaymentInfo>list(ticket.getId()));
        }
        return ticket;
    }

    public final void saveTicket(final TicketInfo ticket, final String location) throws BasicException {
        Transaction t;
        t = new Transaction(s) {
@Override
public Object transact() throws BasicException {

    // Set Receipt Id
    if (ticket.getTicketId() == 0) {
        switch (ticket.getTicketType()) {
            case TicketInfo.RECEIPT_NORMAL:
                ticket.setTicketId(getNextTicketIndex());
                break;
            case TicketInfo.RECEIPT_REFUND:
                ticket.setTicketId(getNextTicketRefundIndex());
                break;
            case TicketInfo.RECEIPT_PAYMENT:
                ticket.setTicketId(getNextTicketPaymentIndex());
                break;
            case TicketInfo.RECEIPT_NOSALE:
                ticket.setTicketId(getNextTicketPaymentIndex());
                break;                
            default:
                throw new BasicException();
        }
    }

    // new receipt
    new PreparedSentence(s
       , "INSERT INTO RECEIPTS (ID, MONEY, DATENEW, ATTRIBUTES, PERSON) VALUES (?, ?, ?, ?, ?)"
        , SerializerWriteParams.INSTANCE
        ).exec(new DataParams() {
            @Override
    public void writeValues() throws BasicException {
            setString(1, ticket.getId());
            setString(2, ticket.getActiveCash());
            setTimestamp(3, ticket.getDate());
            try {
                ByteArrayOutputStream o = new ByteArrayOutputStream();
                ticket.getProperties().storeToXML(o, AppLocal.APP_NAME, "UTF-8");
                setBytes(4, o.toByteArray());
            } catch (IOException e) {
                setBytes(4, null);
            }
            setString(5, ticket.getProperty("person"));
        }
   }
           );
    // new ticket
    new PreparedSentence(s
        , "INSERT INTO TICKETS (ID, TICKETTYPE, TICKETID, PERSON, CUSTOMER) VALUES (?, ?, ?, ?, ?)"
        , SerializerWriteParams.INSTANCE
        ).exec(new DataParams() {
            @Override
    public void writeValues() throws BasicException {
            setString(1, ticket.getId());
            setInt(2, ticket.getTicketType());
            setInt(3, ticket.getTicketId());
            setString(4, ticket.getUser().getId());
            setString(5, ticket.getCustomerId());
        }
    }
            );

    SentenceExec ticketlineinsert = new PreparedSentence(s
        , "INSERT INTO TICKETLINES (TICKET, LINE, PRODUCT, ATTRIBUTESETINSTANCE_ID, UNITS, PRICE, TAXID, ATTRIBUTES) VALUES (?, ?, ?, ?, ?, ?, ?, ?)"
        , SerializerWriteBuilder.INSTANCE);
   
    for (TicketLineInfo l : ticket.getLines()) {

        ticketlineinsert.exec(l);
        
        if (l.getProductID() != null && l.isProductService() != true)  {
            // update the stock
            getStockDiaryInsert().exec(new Object[] {
                UUID.randomUUID().toString(),
                ticket.getDate(),
                l.getMultiply() < 0.0
                    ? MovementReason.IN_REFUND.getKey()
                    : MovementReason.OUT_SALE.getKey(),
                location,
                l.getProductID(),
                l.getProductAttSetInstId(), -l.getMultiply(), l.getPrice(),
                ticket.getUser().getName()                         
            });
        }
       
    }
    final Payments payments = new Payments();
    SentenceExec paymentinsert = new PreparedSentence(s
        , "INSERT INTO PAYMENTS (ID, RECEIPT, PAYMENT, TOTAL, TRANSID, RETURNMSG, TENDERED, CARDNAME) VALUES (?, ?, ?, ?, ?, ?, ?, ?)"
        , SerializerWriteParams.INSTANCE);
                
                for (final PaymentInfo p : ticket.getPayments()) {
                    payments.addPayment(p.getName(),p.getTotal(), p.getPaid(),ticket.getReturnMessage());  
                }

    //for (final PaymentInfo p : ticket.getPayments()) {
    while (payments.getSize()>=1){
        paymentinsert.exec(new DataParams() {@Override
        public void writeValues() throws BasicException {
            String pName = payments.getFirstElement();
            Double getTotal = payments.getPaidAmount(pName);
            Double getTendered = payments.getTendered(pName);
            String getRetMsg = payments.getRtnMessage(pName);
            payments.removeFirst(pName);                        
            
            setString(1, UUID.randomUUID().toString());
            setString(2, ticket.getId());
            setString(3, pName);
            setDouble(4, getTotal);
            setString(5, ticket.getTransactionID());
            setBytes(6, (byte[]) Formats.BYTEA.parseValue(getRetMsg));
            setDouble(7, getTendered);
            setString(8, "");
            payments.removeFirst(pName);
        }});
            
        
        if ("debt".equals(payments.getFirstElement()) || "debtpaid".equals(payments.getFirstElement())) {                                     
            // udate customer fields...
            ticket.getCustomer().updateCurDebt(payments.getPaidAmount(payments.getFirstElement()), ticket.getDate());                        
            // save customer fields...
            getDebtUpdate().exec(new DataParams() {
                @Override
                public void writeValues() throws BasicException {
                    setDouble(1, ticket.getCustomer().getCurdebt());
                    setTimestamp(2, ticket.getCustomer().getCurdate());
                    setString(3, ticket.getCustomer().getId());
            }});
        }
    }

    SentenceExec taxlinesinsert = new PreparedSentence(s
            , "INSERT INTO TAXLINES (ID, RECEIPT, TAXID, BASE, AMOUNT)  VALUES (?, ?, ?, ?, ?)"
            , SerializerWriteParams.INSTANCE);
    if (ticket.getTaxes() != null) {
        for (final TicketTaxInfo tickettax: ticket.getTaxes()) {
            taxlinesinsert.exec(new DataParams()
            {@Override
            public void writeValues() throws BasicException {
                setString(1, UUID.randomUUID().toString());
                setString(2, ticket.getId());
                setString(3, tickettax.getTaxInfo().getId());
                setDouble(4, tickettax.getSubTotal());
                setDouble(5, tickettax.getTax());
            }});
        }
    }
    if (ticket.getTicketType() == TicketInfo.RECEIPT_NORMAL) com.openbravo.pos.integration.OutboxWriter.enqueueSaleCompleted(s, ticket);
    if (ticket.getTicketType() == TicketInfo.RECEIPT_NORMAL) com.openbravo.pos.fiscal.facturasend.FiscalOutboxWriter.enqueueInvoice(s, ticket);
    return null;
}
};
        t.execute();
    }

    public final void deleteTicket(final TicketInfo ticket, final String location) throws BasicException {

        Transaction t = new Transaction(s) {
            @Override
            public Object transact() throws BasicException {

                // update the inventory
                Date d = new Date();
                for (int i = 0; i < ticket.getLinesCount(); i++) {
                    if (ticket.getLine(i).getProductID() != null)  {
                        // Hay que actualizar el stock si el hay producto
                        getStockDiaryInsert().exec( new Object[] {
                            UUID.randomUUID().toString(),
                            d,
                            ticket.getLine(i).getMultiply() >= 0.0
                                ? MovementReason.IN_REFUND.getKey()
                                : MovementReason.OUT_SALE.getKey(),
                            location,
                            ticket.getLine(i).getProductID(),
                            ticket.getLine(i).getProductAttSetInstId(), ticket.getLine(i).getMultiply(), ticket.getLine(i).getPrice(),
                            ticket.getUser().getName() 
                        });
                    }
                }

                // update customer debts
                for (PaymentInfo p : ticket.getPayments()) {
                    if ("debt".equals(p.getName()) || "debtpaid".equals(p.getName())) {

                        // udate customer fields...
                        ticket.getCustomer().updateCurDebt(-p.getTotal(), ticket.getDate());

                         // save customer fields...
                        getDebtUpdate().exec(new DataParams() {
                        @Override
                        public void writeValues() throws BasicException {
                            setDouble(1, ticket.getCustomer().getCurdebt());
                            setTimestamp(2, ticket.getCustomer().getCurdate());
                            setString(3, ticket.getCustomer().getId());
                        }});
                    }
                }

                // and delete the receipt
                new PreparedSentence(s
                    , "DELETE FROM TAXLINES WHERE RECEIPT = ?"
                    , SerializerWriteString.INSTANCE).exec(ticket.getId());
                new PreparedSentence(s
                    , "DELETE FROM PAYMENTS WHERE RECEIPT = ?"
                    , SerializerWriteString.INSTANCE).exec(ticket.getId());
                new PreparedSentence(s
                    , "DELETE FROM TICKETLINES WHERE TICKET = ?"
                    , SerializerWriteString.INSTANCE).exec(ticket.getId());
                new PreparedSentence(s
                    , "DELETE FROM TICKETS WHERE ID = ?"
                    , SerializerWriteString.INSTANCE).exec(ticket.getId());
                new PreparedSentence(s
                    , "DELETE FROM RECEIPTS WHERE ID = ?"
                    , SerializerWriteString.INSTANCE).exec(ticket.getId());
                com.openbravo.pos.integration.OutboxWriter.enqueueSaleVoided(s, ticket);
                return null;
            }
        };
        t.execute();
    }

    public final SentenceExec getDebtUpdate() {

        return new PreparedSentence(s
                , "UPDATE CUSTOMERS SET CURDEBT = ?, CURDATE = ? WHERE ID = ?"
                , SerializerWriteParams.INSTANCE);
    }

    public final SentenceExec getStockDiaryInsert() {
        return new SentenceExecTransaction(s) {
            @Override
            public int execInTransaction(Object params) throws BasicException {
                int updateresult = ((Object[]) params)[5] == null // si ATTRIBUTESETINSTANCE_ID is null
                    ? new PreparedSentence(s
                        , "UPDATE STOCKCURRENT SET UNITS = (UNITS + ?) WHERE LOCATION = ? AND PRODUCT = ? AND ATTRIBUTESETINSTANCE_ID IS NULL"
                        , new SerializerWriteBasicExt(stockdiaryDatas, new int[] {6, 3, 4})).exec(params)
                    : new PreparedSentence(s
                        , "UPDATE STOCKCURRENT SET UNITS = (UNITS + ?) WHERE LOCATION = ? AND PRODUCT = ? AND ATTRIBUTESETINSTANCE_ID = ?"
                        , new SerializerWriteBasicExt(stockdiaryDatas, new int[] {6, 3, 4, 5})).exec(params);

                if (updateresult == 0) {
                    new PreparedSentence(s
                        , "INSERT INTO STOCKCURRENT (LOCATION, PRODUCT, ATTRIBUTESETINSTANCE_ID, UNITS) VALUES (?, ?, ?, ?)"
                        , new SerializerWriteBasicExt(stockdiaryDatas, new int[] {3, 4, 5, 6})).exec(params);
                }
                return new PreparedSentence(s
                    , "INSERT INTO STOCKDIARY (ID, DATENEW, REASON, LOCATION, PRODUCT, ATTRIBUTESETINSTANCE_ID, UNITS, PRICE, AppUser) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)"
                    , new SerializerWriteBasicExt(stockdiaryDatas, new int[] {0, 1, 2, 3, 4, 5, 6, 7, 8})).exec(params);
            }
        };
    }

    public final SentenceExec getStockDiaryDelete() {
        return new SentenceExecTransaction(s) {
            @Override
            public int execInTransaction(Object params) throws BasicException {
                int updateresult = ((Object[]) params)[5] == null // if ATTRIBUTESETINSTANCE_ID is null
                        ? new PreparedSentence(s
                            , "UPDATE STOCKCURRENT SET UNITS = (UNITS - ?) WHERE LOCATION = ? AND PRODUCT = ? AND ATTRIBUTESETINSTANCE_ID IS NULL"
                            , new SerializerWriteBasicExt(stockdiaryDatas, new int[] {6, 3, 4})).exec(params)
                        : new PreparedSentence(s
                            , "UPDATE STOCKCURRENT SET UNITS = (UNITS - ?) WHERE LOCATION = ? AND PRODUCT = ? AND ATTRIBUTESETINSTANCE_ID = ?"
                            , new SerializerWriteBasicExt(stockdiaryDatas, new int[] {6, 3, 4, 5})).exec(params);

                if (updateresult == 0) {
                    new PreparedSentence(s
                        , "INSERT INTO STOCKCURRENT (LOCATION, PRODUCT, ATTRIBUTESETINSTANCE_ID, UNITS) VALUES (?, ?, ?, -(?))"
                        , new SerializerWriteBasicExt(stockdiaryDatas, new int[] {3, 4, 5, 6})).exec(params);
                }
                return new PreparedSentence(s
                    , "DELETE FROM STOCKDIARY WHERE ID = ?"
                    , new SerializerWriteBasicExt(stockdiaryDatas, new int[] {0})).exec(params);
            }
        };
    }

    public final SentenceExec getPaymentMovementInsert() {
        return new SentenceExecTransaction(s) {
            @Override
            public int execInTransaction(Object params) throws BasicException {
                new PreparedSentence(s
                    , "INSERT INTO RECEIPTS (ID, MONEY, DATENEW) VALUES (?, ?, ?)"
                    , new SerializerWriteBasicExt(paymenttabledatas, new int[] {0, 1, 2})).exec(params);
                return new PreparedSentence(s
                      // JG Modified: ? to Array
                    , "INSERT INTO PAYMENTS (ID, RECEIPT, PAYMENT, TOTAL, NOTES, PERSON) VALUES (?, ?, ?, ?, ?, ?)"
                    , new SerializerWriteBasicExt(paymenttabledatas, new int[] {3, 0, 4, 5, 6, 7})).exec(params);
            }
        };
    }

    public final SentenceExec getPaymentMovementDelete() {
        return new SentenceExecTransaction(s) {
            @Override
            public int execInTransaction(Object params) throws BasicException {
                new PreparedSentence(s
                    , "DELETE FROM PAYMENTS WHERE ID = ?"
                    , new SerializerWriteBasicExt(paymenttabledatas, new int[] {3})).exec(params);
                return new PreparedSentence(s
                    , "DELETE FROM RECEIPTS WHERE ID = ?"
                    , new SerializerWriteBasicExt(paymenttabledatas, new int[] {0})).exec(params);
            }
        };
    }

    public final double findProductStock(String warehouse, String id, String attsetinstid) throws BasicException {

        PreparedSentence p = attsetinstid == null
                ? new PreparedSentence(s, "SELECT UNITS FROM STOCKCURRENT WHERE LOCATION = ? AND PRODUCT = ? AND ATTRIBUTESETINSTANCE_ID IS NULL"
                    , new SerializerWriteBasic(Datas.STRING, Datas.STRING)
                    , SerializerReadDouble.INSTANCE)
                : new PreparedSentence(s, "SELECT UNITS FROM STOCKCURRENT WHERE LOCATION = ? AND PRODUCT = ? AND ATTRIBUTESETINSTANCE_ID = ?"
                    , new SerializerWriteBasic(Datas.STRING, Datas.STRING, Datas.STRING)
                    , SerializerReadDouble.INSTANCE);

        Double d = (Double) p.find(warehouse, id, attsetinstid);
        return d == null ? 0.0 : d;
    }

    public final SentenceList getUserList() {
        return new PreparedSentence(s
            , "SELECT "
                + "ID, "
                + "NAME "
                + "FROM PEOPLE "
                + "ORDER BY NAME"
            , null
            , new SerializerRead() { @Override
public Object readValues(DataRead dr) throws BasicException {
                return new TaxCategoryInfo(
                        dr.getString(1), 
                        dr.getString(2));
            }});
    }

    public final SentenceList getTaxList() {
        return new PreparedSentence(s
            , "SELECT "
                + "ID, "
                + "NAME, "
                + "CATEGORY, "
                + "CUSTCATEGORY, "
                + "PARENTID, "
                + "RATE, "
                + "RATECASCADE, "
                + "RATEORDER "
                + "FROM TAXES "
                + "ORDER BY NAME"
            , null
            , new SerializerRead() {@Override
public Object readValues(DataRead dr) throws BasicException {
                return new TaxInfo(
                        dr.getString(1), 
                        dr.getString(2),
                        dr.getString(3),
                        dr.getString(4),
                        dr.getString(5),
                        dr.getDouble(6),
                        dr.getBoolean(7),
                        dr.getInt(8));
            }});
    }

    public final SentenceList getCategoriesList() {
        return new PreparedSentence(s
            , "SELECT "
                + "ID, "
                + "NAME, "
                + "IMAGE, "
                + "TEXTTIP, "
                + "CATSHOWNAME "
                + "FROM CATEGORIES "
                + "ORDER BY NAME"
            , null
            , CategoryInfo.getSerializerRead());
    }

    public final SentenceList getTaxCustCategoriesList() {
        return new PreparedSentence(s
            , "SELECT "
                + "ID, "
                + "NAME "
                + "FROM TAXCUSTCATEGORIES "
                + "ORDER BY NAME"
            , null
            , new SerializerRead() {
        @Override
        public Object readValues(DataRead dr) throws BasicException {
                return new TaxCustCategoryInfo(dr.getString(1), dr.getString(2));
            }});
    }

    public final SentenceList getTaxCategoriesList() {
        return new PreparedSentence(s
            , "SELECT "
                + "ID, "
                + "NAME "
                + "FROM TAXCATEGORIES "
                + "ORDER BY NAME"
            , null
            , new SerializerRead() {@Override
public Object readValues(DataRead dr) throws BasicException {
                return new TaxCategoryInfo(dr.getString(1), dr.getString(2));
            }});
    }

    public final SentenceList getAttributeSetList() {
        return new PreparedSentence(s
            , "SELECT "
                + "ID, "
                + "NAME "
                + "FROM ATTRIBUTESET "
                + "ORDER BY NAME"
            , null
            , new SerializerRead() {@Override
public Object readValues(DataRead dr) throws BasicException {
                return new AttributeSetInfo(dr.getString(1), dr.getString(2));
            }});
    }

    public final SentenceList getLocationsList() {
        return new PreparedSentence(s
            , "SELECT "
                + "ID, "
                + "NAME, "
                + "ADDRESS FROM LOCATIONS "
                + "ORDER BY NAME"
            , null
            , new SerializerReadClass(LocationInfo.class));
    }

    public final SentenceList getFloorsList() {
        return new PreparedSentence(s
            , "SELECT ID, NAME FROM FLOORS ORDER BY NAME"
            , null
            , new SerializerReadClass(FloorsInfo.class));
    }

    public final TableDefinition getTableCategories() {
        return new TableDefinition(s,
            "CATEGORIES"
            , new String[] {"ID", "NAME", "PARENTID", "IMAGE", "TEXTTIP", "CATSHOWNAME"}
            , new String[] {"ID", AppLocal.getIntString("Label.Name"), "", AppLocal.getIntString("label.image")}
            , new Datas[] {Datas.STRING, Datas.STRING, Datas.STRING, Datas.IMAGE, Datas.STRING, Datas.BOOLEAN}
            , new Formats[] {Formats.STRING, Formats.STRING, Formats.STRING, Formats.NULL, Formats.STRING, Formats.BOOLEAN}
            , new int[] {0}
        );
    }

    public final TableDefinition getTableTaxes() {
        return new TableDefinition(s,
            "TAXES"
            , new String[] {"ID", "NAME", "CATEGORY", "CUSTCATEGORY", "PARENTID", "RATE", "RATECASCADE", "RATEORDER"}
            , new String[] {"ID", AppLocal.getIntString("Label.Name"), AppLocal.getIntString("label.taxcategory"), AppLocal.getIntString("label.custtaxcategory"), AppLocal.getIntString("label.taxparent"), AppLocal.getIntString("label.dutyrate"), AppLocal.getIntString("label.cascade"), AppLocal.getIntString("label.order")}
            , new Datas[] {Datas.STRING, Datas.STRING, Datas.STRING, Datas.STRING, Datas.STRING, Datas.DOUBLE, Datas.BOOLEAN, Datas.INT}
            , new Formats[] {Formats.STRING, Formats.STRING, Formats.STRING, Formats.STRING, Formats.STRING, Formats.PERCENT, Formats.BOOLEAN, Formats.INT}
            , new int[] {0}
        );
    }

    public final TableDefinition getTableTaxCustCategories() {
        return new TableDefinition(s,
            "TAXCUSTCATEGORIES"
            , new String[] {"ID", "NAME"}
            , new String[] {"ID", AppLocal.getIntString("Label.Name")}
            , new Datas[] {Datas.STRING, Datas.STRING}
            , new Formats[] {Formats.STRING, Formats.STRING}
            , new int[] {0}
        );
    }

    public final TableDefinition getTableTaxCategories() {
        return new TableDefinition(s,
            "TAXCATEGORIES"
            , new String[] {"ID", "NAME"}
            , new String[] {"ID", AppLocal.getIntString("Label.Name")}
            , new Datas[] {Datas.STRING, Datas.STRING}
            , new Formats[] {Formats.STRING, Formats.STRING}
            , new int[] {0}
        );
    }

    public final TableDefinition getTableLocations() {
        return new TableDefinition(s,
            "LOCATIONS"
            , new String[] {"ID", "NAME", "ADDRESS"}
            , new String[] {"ID", AppLocal.getIntString("label.locationname"), AppLocal.getIntString("label.locationaddress")}
            , new Datas[] {Datas.STRING, Datas.STRING, Datas.STRING}
            , new Formats[] {Formats.STRING, Formats.STRING, Formats.STRING}
            , new int[] {0}
        );
    }

    private CustomerInfoExt loadCustomerExt(String id) throws BasicException {
        return (CustomerInfoExt) new PreparedSentence(s
                , "SELECT "
                + "ID, "
                + "TAXID, " 
                + "SEARCHKEY, "
                + "NAME, "
                + "CARD, "
                + "TAXCATEGORY, "
                + "NOTES, "
                + "MAXDEBT, "
                + "VISIBLE, "
                + "CURDATE, "
                + "CURDEBT, "
                + "FIRSTNAME, "
                + "LASTNAME, "
                + "EMAIL, "
                + "PHONE, "
                + "PHONE2, "
                + "FAX, "
                + "ADDRESS, "
                + "ADDRESS2, "
                + "POSTAL, "
                + "CITY, "
                + "REGION, "
                + "COUNTRY, "
                + "IMAGE "
                + "FROM CUSTOMERS WHERE ID = ?"
                , SerializerWriteString.INSTANCE
                , new CustomerExtRead()).find(id);
    }

    protected static class CustomerExtRead implements SerializerRead {

        @Override
        public Object readValues(DataRead dr) throws BasicException {
            CustomerInfoExt c = new CustomerInfoExt(dr.getString(1));
            c.setTaxid(dr.getString(2));
            c.setSearchkey(dr.getString(3));
            c.setName(dr.getString(4));
            c.setCard(dr.getString(5));
            c.setTaxCustomerID(dr.getString(6));
            c.setNotes(dr.getString(7));
            c.setMaxdebt(dr.getDouble(8));
            c.setVisible(dr.getBoolean(9));
            c.setCurdate(dr.getTimestamp(10));
            c.setCurdebt(dr.getDouble(11));
            c.setFirstname(dr.getString(12));
            c.setLastname(dr.getString(13));
            c.setEmail(dr.getString(14));
            c.setPhone(dr.getString(15));
            c.setPhone2(dr.getString(16));
            c.setFax(dr.getString(17));
            c.setAddress(dr.getString(18));
            c.setAddress2(dr.getString(19));
            c.setPostal(dr.getString(20));
            c.setCity(dr.getString(21));
            c.setRegion(dr.getString(22));
            c.setCountry(dr.getString(23));
            c.setImage(dr.getString(24));

            return c;
        }
    }
}