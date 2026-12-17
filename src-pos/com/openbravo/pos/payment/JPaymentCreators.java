//    uniCenta oPOS  - Touch Friendly Point Of Sale
//    Copyright (c) 2009-2014 uniCenta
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

package com.openbravo.pos.payment;

import com.openbravo.pos.forms.AppView;

/**
 * Creators for payment types. Each creator knows how to build a specific
 * JPaymentInstance and identifies it by key, label and icon. The creator
 * interface lives in {@link JPaymentCreator}.
 */
class JPaymentCashCreator implements JPaymentCreator {

    private final JPaymentSelect paymentSelect;

    JPaymentCashCreator(JPaymentSelect paymentSelect) {
        this.paymentSelect = paymentSelect;
    }

    @Override
    public JPaymentInterface createJPayment() {
        return new JPaymentCashPos(paymentSelect, paymentSelect.getDlSystem());
    }

    @Override
    public String getKey() {
        return "payment.cash";
    }

    @Override
    public String getLabelKey() {
        return "tab.cash";
    }

    @Override
    public String getIconKey() {
        return "/com/openbravo/images/cash.png";
    }
}

class JPaymentChequeCreator implements JPaymentCreator {

    private final JPaymentSelect paymentSelect;

    JPaymentChequeCreator(JPaymentSelect paymentSelect) {
        this.paymentSelect = paymentSelect;
    }

    @Override
    public JPaymentInterface createJPayment() {
        return new JPaymentCheque(paymentSelect);
    }

    @Override
    public String getKey() {
        return "payment.cheque";
    }

    @Override
    public String getLabelKey() {
        return "tab.cheque";
    }

    @Override
    public String getIconKey() {
        return "/com/openbravo/images/cheque.png";
    }
}

class JPaymentPaperCreator implements JPaymentCreator {

    private final JPaymentSelect paymentSelect;

    JPaymentPaperCreator(JPaymentSelect paymentSelect) {
        this.paymentSelect = paymentSelect;
    }

    @Override
    public JPaymentInterface createJPayment() {
        return new JPaymentPaper(paymentSelect, "paperin");
    }

    @Override
    public String getKey() {
        return "payment.paper";
    }

    @Override
    public String getLabelKey() {
        return "tab.paper";
    }

    @Override
    public String getIconKey() {
        return "/com/openbravo/images/voucher.png";
    }
}

class JPaymentMagcardCreator implements JPaymentCreator {

    private final JPaymentSelect paymentSelect;

    JPaymentMagcardCreator(JPaymentSelect paymentSelect) {
        this.paymentSelect = paymentSelect;
    }

    @Override
    public JPaymentInterface createJPayment() {
        return new JPaymentMagcard(paymentSelect.getApp(), paymentSelect);
    }

    @Override
    public String getKey() {
        return "payment.magcard";
    }

    @Override
    public String getLabelKey() {
        return "tab.magcard";
    }

    @Override
    public String getIconKey() {
        return "/com/openbravo/images/ccard.png";
    }
}

class JPaymentFreeCreator implements JPaymentCreator {

    private final JPaymentSelect paymentSelect;

    JPaymentFreeCreator(JPaymentSelect paymentSelect) {
        this.paymentSelect = paymentSelect;
    }

    @Override
    public JPaymentInterface createJPayment() {
        return new JPaymentFree(paymentSelect);
    }

    @Override
    public String getKey() {
        return "payment.free";
    }

    @Override
    public String getLabelKey() {
        return "tab.free";
    }

    @Override
    public String getIconKey() {
        return "/com/openbravo/images/wallet.png";
    }
}

class JPaymentDebtCreator implements JPaymentCreator {

    private final JPaymentSelect paymentSelect;

    JPaymentDebtCreator(JPaymentSelect paymentSelect) {
        this.paymentSelect = paymentSelect;
    }

    @Override
    public JPaymentInterface createJPayment() {
        return new JPaymentDebt(paymentSelect);
    }

    @Override
    public String getKey() {
        return "payment.debt";
    }

    @Override
    public String getLabelKey() {
        return "tab.debt";
    }

    @Override
    public String getIconKey() {
        return "/com/openbravo/images/customer.png";
    }
}

class JPaymentCashRefundCreator implements JPaymentCreator {

    private final JPaymentSelect paymentSelect;

    JPaymentCashRefundCreator(JPaymentSelect paymentSelect) {
        this.paymentSelect = paymentSelect;
    }

    @Override
    public JPaymentInterface createJPayment() {
        return new JPaymentRefund(paymentSelect, "cashrefund");
    }

    @Override
    public String getKey() {
        return "refund.cash";
    }

    @Override
    public String getLabelKey() {
        return "tab.cashrefund";
    }

    @Override
    public String getIconKey() {
        return "/com/openbravo/images/cash.png";
    }
}

class JPaymentChequeRefundCreator implements JPaymentCreator {

    private final JPaymentSelect paymentSelect;

    JPaymentChequeRefundCreator(JPaymentSelect paymentSelect) {
        this.paymentSelect = paymentSelect;
    }

    @Override
    public JPaymentInterface createJPayment() {
        return new JPaymentRefund(paymentSelect, "chequerefund");
    }

    @Override
    public String getKey() {
        return "refund.cheque";
    }

    @Override
    public String getLabelKey() {
        return "tab.chequerefund";
    }

    @Override
    public String getIconKey() {
        return "/com/openbravo/images/cheque.png";
    }
}

class JPaymentPaperRefundCreator implements JPaymentCreator {

    private final JPaymentSelect paymentSelect;

    JPaymentPaperRefundCreator(JPaymentSelect paymentSelect) {
        this.paymentSelect = paymentSelect;
    }

    @Override
    public JPaymentInterface createJPayment() {
        return new JPaymentRefund(paymentSelect, "paperout");
    }

    @Override
    public String getKey() {
        return "refund.paper";
    }

    @Override
    public String getLabelKey() {
        return "tab.paper";
    }

    @Override
    public String getIconKey() {
        return "/com/openbravo/images/voucher.png";
    }
}

class JPaymentMagcardRefundCreator implements JPaymentCreator {

    private final JPaymentSelect paymentSelect;

    JPaymentMagcardRefundCreator(JPaymentSelect paymentSelect) {
        this.paymentSelect = paymentSelect;
    }

    @Override
    public JPaymentInterface createJPayment() {
        return new JPaymentMagcard(paymentSelect.getApp(), paymentSelect);
    }

    @Override
    public String getKey() {
        return "refund.magcard";
    }

    @Override
    public String getLabelKey() {
        return "tab.magcard";
    }

    @Override
    public String getIconKey() {
        return "/com/openbravo/images/ccard.png";
    }
}

class JPaymentBankCreator implements JPaymentCreator {

    private final JPaymentSelect paymentSelect;

    JPaymentBankCreator(JPaymentSelect paymentSelect) {
        this.paymentSelect = paymentSelect;
    }

    @Override
    public JPaymentInterface createJPayment() {
        return new JPaymentBank(paymentSelect);
    }

    @Override
    public String getKey() {
        return "payment.bank";
    }

    @Override
    public String getLabelKey() {
        return "tab.bank";
    }

    @Override
    public String getIconKey() {
        return "/com/openbravo/images/bank.png";
    }
}
