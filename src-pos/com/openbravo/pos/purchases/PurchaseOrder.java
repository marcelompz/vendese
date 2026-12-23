package com.openbravo.pos.purchases;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

public class PurchaseOrder implements Serializable {
    private String id;
    private String supplierId;
    private java.util.Date date;
    private String status;
    private String locationId;
    private String notes;
    private String personId;
    private double total;
    private java.util.Date created;
    private java.util.Date updated;
    private List<PurchaseOrderLine> lines = new ArrayList<>();

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getSupplierId() { return supplierId; }
    public void setSupplierId(String supplierId) { this.supplierId = supplierId; }
    public java.util.Date getDate() { return date; }
    public void setDate(java.util.Date date) { this.date = date; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public String getLocationId() { return locationId; }
    public void setLocationId(String locationId) { this.locationId = locationId; }
    public String getNotes() { return notes; }
    public void setNotes(String notes) { this.notes = notes; }
    public String getPersonId() { return personId; }
    public void setPersonId(String personId) { this.personId = personId; }
    public double getTotal() { return total; }
    public void setTotal(double total) { this.total = total; }
    public java.util.Date getCreated() { return created; }
    public void setCreated(java.util.Date created) { this.created = created; }
    public java.util.Date getUpdated() { return updated; }
    public void setUpdated(java.util.Date updated) { this.updated = updated; }
    public List<PurchaseOrderLine> getLines() { return lines; }
    public void setLines(List<PurchaseOrderLine> lines) {
        this.lines = lines == null ? new ArrayList<PurchaseOrderLine>() : lines;
    }
}
