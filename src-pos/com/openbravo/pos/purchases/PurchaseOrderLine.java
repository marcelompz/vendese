package com.openbravo.pos.purchases;

import java.io.Serializable;

public class PurchaseOrderLine implements Serializable {
    private String id;
    private String orderId;
    private String productId;
    private double units;
    private double price;
    private double taxRate;

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getOrderId() { return orderId; }
    public void setOrderId(String orderId) { this.orderId = orderId; }
    public String getProductId() { return productId; }
    public void setProductId(String productId) { this.productId = productId; }
    public double getUnits() { return units; }
    public void setUnits(double units) { this.units = units; }
    public double getPrice() { return price; }
    public void setPrice(double price) { this.price = price; }
    public double getTaxRate() { return taxRate; }
    public void setTaxRate(double taxRate) { this.taxRate = taxRate; }
}
