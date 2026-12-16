//    vendese - Touch Friendly Point Of Sale
//
//    This file is part of vendese (GPLv3). See LICENSE.md.
package com.openbravo.pos.integration;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Open OmniGastro pre-account (OrderFlow {@code gastro/orders} contract):
 * one order with its lines. {@code billId} is only present when the receiver
 * resolves one; {@code orderId} alone is enough for the receiver to resolve
 * the open bill holding that order.
 */
public final class GastroOrder {

    private final String id;
    private final String billId;
    private final String status;
    private final String tableId;
    private final double total;
    private final List<Line> lines;

    public GastroOrder(String id, String billId, String status, String tableId,
            double total, List<Line> lines) {
        this.id = id;
        this.billId = billId;
        this.status = status;
        this.tableId = tableId;
        this.total = total;
        this.lines = lines == null
                ? Collections.<Line>emptyList()
                : Collections.unmodifiableList(new ArrayList<Line>(lines));
    }

    public String getId() {
        return id;
    }

    public String getBillId() {
        return billId;
    }

    public String getStatus() {
        return status;
    }

    public String getTableId() {
        return tableId;
    }

    public double getTotal() {
        return total;
    }

    public List<Line> getLines() {
        return lines;
    }

    @Override
    public String toString() {
        StringBuilder sb = new StringBuilder();
        sb.append("Table ").append(tableId == null || tableId.isEmpty() ? "-" : tableId);
        sb.append(" - ").append(status == null ? "?" : status);
        sb.append(" - ").append(total);
        sb.append(" (").append(lines.size()).append(" lines)");
        return sb.toString();
    }

    /** One pre-account line, priced in major units as sent by OrderFlow. */
    public static final class Line {

        private final String productId;
        private final double quantity;
        private final double priceAtSale;
        private final double taxAmount;

        public Line(String productId, double quantity, double priceAtSale, double taxAmount) {
            this.productId = productId;
            this.quantity = quantity;
            this.priceAtSale = priceAtSale;
            this.taxAmount = taxAmount;
        }

        public String getProductId() {
            return productId;
        }

        public double getQuantity() {
            return quantity;
        }

        public double getPriceAtSale() {
            return priceAtSale;
        }

        public double getTaxAmount() {
            return taxAmount;
        }
    }
}
