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
import com.openbravo.pos.payment.PaymentInfo;
import com.openbravo.pos.ticket.*;
import java.util.Date;
import java.util.List;
import java.util.UUID;
import java.util.logging.Logger;

public class DataLogicCash {

    protected Session s;
    private static final Logger logger = Logger.getLogger("com.openbravo.pos.forms.datalogic.DataLogicCash");

    public DataLogicCash() {
    }

    public void init(Session s) {
        this.s = s;
    }

    public final boolean isCashActive(String id) throws BasicException {

        return new PreparedSentence(s,
                "SELECT MONEY FROM CLOSEDCASH WHERE DATEEND IS NULL AND MONEY = ?",
                SerializerWriteString.INSTANCE,
                SerializerReadString.INSTANCE).find(id)
            != null;
    }

    public final SentenceList getActiveCashIndex() {
        return new PreparedSentence(s
            , "SELECT MONEY FROM CLOSEDCASH WHERE DATEEND IS NULL ORDER BY DATESTART"
            , null
            , SerializerReadString.INSTANCE);
    }

    public final SentenceExec getCashInsert() {
        return new PreparedSentence(s
            , "INSERT INTO CLOSEDCASH (MONEY, HOST, HOSTSEQUENCE, DATESTART, DATEEND) VALUES (?, ?, ?, ?, ?)"
            , SerializerWriteParams.INSTANCE);
    }

    public final SentenceExec getCashUpdate() {
        return new PreparedSentence(s
            , "UPDATE CLOSEDCASH SET DATEEND = ? WHERE MONEY = ?"
            , SerializerWriteParams.INSTANCE);
    }

    public final SentenceList getCashList() {
        return new PreparedSentence(s
            , "SELECT MONEY, HOST, HOSTSEQUENCE, DATESTART, DATEEND FROM CLOSEDCASH ORDER BY DATESTART DESC"
            , null
            , new SerializerReadClass(ClosedCashInfo.class));
    }

    public final SentenceList getCashMovements(String cash) throws BasicException {
        return new PreparedSentence(s
            , "SELECT PAYMENT, SUM(TOTAL) FROM PAYMENTS "
            + "WHERE RECEIPT = ANY (SELECT ID FROM RECEIPTS WHERE MONEY = ?) "
            + "GROUP BY PAYMENT"
            , SerializerWriteString.INSTANCE
            , new SerializerRead() { @Override
public Object readValues(DataRead dr) throws BasicException {
                return new ClosedCashMovement(dr.getString(1), dr.getDouble(2));
            }});
    }

    public final SentenceList getCashPayments(String cash) throws BasicException {
        return new PreparedSentence(s
            , "SELECT PAYMENT, TOTAL, TRANSID, RETURNMSG, TENDERED, CARDNAME FROM PAYMENTS "
            + "WHERE RECEIPT = ANY (SELECT ID FROM RECEIPTS WHERE MONEY = ?)"
            , SerializerWriteString.INSTANCE
            , new SerializerReadClass(PaymentInfo.class));
    }

    public final SentenceList getClosedCashCount() {
        return new PreparedSentence(s
            , "SELECT COUNT(*) FROM CLOSEDCASH WHERE DATEEND IS NOT NULL"
            , null
            , SerializerReadInt.INSTANCE);
    }

    public final SentenceExec getClosedCashDelete() {
        return new PreparedSentence(s
            , "DELETE FROM CLOSEDCASH WHERE DATEEND IS NOT NULL AND DATEEND < ?"
            , SerializerWriteParams.INSTANCE);
    }

    public final SentenceList getPaymentsTypes() {
        return new PreparedSentence(s
            , "SELECT DISTINCT PAYMENT FROM PAYMENTS ORDER BY PAYMENT"
            , null
            , SerializerReadString.INSTANCE);
    }
}