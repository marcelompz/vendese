package com.openbravo.pos.purchases;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

public class PurchaseOrder implements Serializable {
    private String id;
    private String supplierId;
    private java.util.Date date;
    private String status;
    private double total;
    private List<PurchaseOrderLine> lines = new ArrayList<>();

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getSupplierId() { return supplierId; }
    public void setSupplierId(String supplierId) { this.supplierId = supplierId; }
    public java.util.Date getDate() { return date; }
    public void setDate(java.util.Date date) { this.date = date; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public double getTotal() { return total; }
    public void setTotal(double total) { this.total = total; }
    public List<PurchaseOrderLine> getLines() { return lines; }
    public void setLines(List<PurchaseOrderLine> lines) { this.lines = lines; }
}
