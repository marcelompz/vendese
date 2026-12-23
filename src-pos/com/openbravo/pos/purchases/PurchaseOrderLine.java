package com.openbravo.pos.purchases;

import java.io.Serializable;

public class PurchaseOrderLine implements Serializable {
    private String id;
    private String orderId;
    private int line;
    private String productId;
    private String attributeSetInstanceId;
    private double units;
    private double price;
    private double received;
    private String notes;
    private double taxRate;

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getOrderId() { return orderId; }
    public void setOrderId(String orderId) { this.orderId = orderId; }
    public int getLine() { return line; }
    public void setLine(int line) { this.line = line; }
    public String getProductId() { return productId; }
    public void setProductId(String productId) { this.productId = productId; }
    public String getAttributeSetInstanceId() { return attributeSetInstanceId; }
    public void setAttributeSetInstanceId(String attributeSetInstanceId) {
        this.attributeSetInstanceId = attributeSetInstanceId;
    }
    public double getUnits() { return units; }
    public void setUnits(double units) { this.units = units; }
    public double getPrice() { return price; }
    public void setPrice(double price) { this.price = price; }
    public double getReceived() { return received; }
    public void setReceived(double received) { this.received = received; }
    public String getNotes() { return notes; }
    public void setNotes(String notes) { this.notes = notes; }
    public double getTaxRate() { return taxRate; }
    public void setTaxRate(double taxRate) { this.taxRate = taxRate; }

    /**
     * Unidades pendientes de recepcion.
     */
    public double getPending() {
        return units - received;
    }
}
