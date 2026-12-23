//    vendese - Touch Friendly Point Of Sale
//    Copyright (c) 2009-2027 @vendese
//    http://
//
//    This file is part of vendese (fork of uniCenta oPOS).
//
//    vendese is free software: you can redistribute it and/or modify
//    it under the terms of the GNU General Public License as published by
//    the Free Software Foundation, either version 3 of the License, or
//    (at your option) any later version.
//
//    vendese is distributed in the hope that it will be useful,
//    but WITHOUT ANY WARRANTY; without even the implied warranty of
//    MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
//    GNU General Public License for more details.
//
//    You should have received a copy of the GNU General Public License
//    along with vendese.  If not, see <http://www.gnu.org/licenses/>.

package com.openbravo.pos.purchases;

/**
 * Estados de un pedido de compra (PURCHASE_ORDERS.STATUS).
 */
public final class PurchaseOrderStatus {

    public static final String DRAFT = "DRAFT";
    public static final String ORDERED = "ORDERED";
    public static final String PARTIAL = "PARTIAL";
    public static final String RECEIVED = "RECEIVED";
    public static final String CANCELLED = "CANCELLED";

    private PurchaseOrderStatus() {
    }

    public static boolean isEditable(String status) {
        return DRAFT.equals(status);
    }

    public static boolean isReceivable(String status) {
        return ORDERED.equals(status) || PARTIAL.equals(status);
    }

    public static String labelKey(String status) {
        if (DRAFT.equals(status)) {
            return "purchases.status.draft";
        } else if (ORDERED.equals(status)) {
            return "purchases.status.ordered";
        } else if (PARTIAL.equals(status)) {
            return "purchases.status.partial";
        } else if (RECEIVED.equals(status)) {
            return "purchases.status.received";
        } else if (CANCELLED.equals(status)) {
            return "purchases.status.cancelled";
        }
        return status == null ? "" : status;
    }
}
