package com.openbravo.pos.purchases;

import com.openbravo.basic.BasicException;
import com.openbravo.data.loader.Session;
import com.openbravo.data.loader.SerializerRead;
import com.openbravo.data.loader.SerializerWrite;
import com.openbravo.data.loader.StaticSentence;
import java.util.List;
import java.util.UUID;

public class SupplierInfo {
    private String id;
    private String taxId;
    private String name;
    private String address;
    private String city;
    private String postal;
    private String phone;
    private String email;
    private String contact;
    private String notes;
    private boolean visible;
    private java.util.Date created;
    private java.util.Date updated;

    public SupplierInfo() { this.id = UUID.randomUUID().toString(); this.visible = true; }
    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getTaxId() { return taxId; }
    public void setTaxId(String taxId) { this.taxId = taxId; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getAddress() { return address; }
    public void setAddress(String address) { this.address = address; }
    public String getCity() { return city; }
    public void setCity(String city) { this.city = city; }
    public String getPostal() { return postal; }
    public void setPostal(String postal) { this.postal = postal; }
    public String getPhone() { return phone; }
    public void setPhone(String phone) { this.phone = phone; }
    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }
    public String getContact() { return contact; }
    public void setContact(String contact) { this.contact = contact; }
    public String getNotes() { return notes; }
    public void setNotes(String notes) { this.notes = notes; }
    public boolean isVisible() { return visible; }
    public void setVisible(boolean visible) { this.visible = visible; }
    public java.util.Date getCreated() { return created; }
    public void setCreated(java.util.Date created) { this.created = created; }
    public java.util.Date getUpdated() { return updated; }
    public void setUpdated(java.util.Date updated) { this.updated = updated; }
}
