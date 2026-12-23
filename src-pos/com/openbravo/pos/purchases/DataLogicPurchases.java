package com.openbravo.pos.purchases;

import com.openbravo.basic.BasicException;
import com.openbravo.data.loader.*;
import com.openbravo.pos.forms.BeanFactoryDataSingle;
import java.util.List;
import java.util.UUID;

public class DataLogicPurchases extends BeanFactoryDataSingle {
    protected Session s;

    @Override
    public void init(Session s) {
        this.s = s;
    }

    public List<SupplierInfo> listSuppliers() throws BasicException {
        return new StaticSentence(s,
            "SELECT ID, TAXID, NAME, ADDRESS, CITY, POSTAL, PHONE, EMAIL, CONTACT, NOTES, VISIBLE FROM SUPPLIERS ORDER BY NAME",
            null,
            (SerializerRead) new SerializerReadBasic(new Datas[]{Datas.STRING,Datas.STRING,Datas.STRING,Datas.STRING,Datas.STRING,Datas.STRING,Datas.STRING,Datas.STRING,Datas.STRING,Datas.STRING,Datas.BOOLEAN}) {
                public Object readValues(DataRead dr) throws BasicException {
                    SupplierInfo si = new SupplierInfo();
                    si.setId(dr.getString(1));
                    si.setTaxId(dr.getString(2));
                    si.setName(dr.getString(3));
                    si.setAddress(dr.getString(4));
                    si.setCity(dr.getString(5));
                    si.setPostal(dr.getString(6));
                    si.setPhone(dr.getString(7));
                    si.setEmail(dr.getString(8));
                    si.setContact(dr.getString(9));
                    si.setNotes(dr.getString(10));
                    si.setVisible(dr.getBoolean(11));
                    return si;
                }
            }).list();
    }

    public int saveSupplier(SupplierInfo si) throws BasicException {
        if (si.getId() == null) si.setId(UUID.randomUUID().toString());
        return new StaticSentence(s,
            "INSERT INTO SUPPLIERS (ID, TAXID, NAME, ADDRESS, CITY, POSTAL, PHONE, EMAIL, CONTACT, NOTES, VISIBLE) VALUES (?,?,?,?,?,?,?,?,?,?,?)",
            new SerializerWrite<Object>() {
                public void writeValues(DataWrite dw, Object o) throws BasicException {
                    SupplierInfo x = (SupplierInfo) o;
                    try {
                        dw.setString(1, x.getId());
                        dw.setString(2, x.getTaxId());
                        dw.setString(3, x.getName());
                        dw.setString(4, x.getAddress());
                        dw.setString(5, x.getCity());
                        dw.setString(6, x.getPostal());
                        dw.setString(7, x.getPhone());
                        dw.setString(8, x.getEmail());
                        dw.setString(9, x.getContact());
                        dw.setString(10, x.getNotes());
                        dw.setBoolean(11, x.isVisible());
                    } catch (Exception e) { throw new BasicException(e); }
                }
            }).exec(si);
    }

    public int updateSupplier(SupplierInfo si) throws BasicException {
        return new StaticSentence(s,
            "UPDATE SUPPLIERS SET TAXID=?, NAME=?, ADDRESS=?, CITY=?, POSTAL=?, PHONE=?, EMAIL=?, CONTACT=?, NOTES=?, VISIBLE=? WHERE ID=?",
            new SerializerWrite<Object>() {
                public void writeValues(DataWrite dw, Object o) throws BasicException {
                    SupplierInfo x = (SupplierInfo) o;
                    try {
                        dw.setString(1, x.getTaxId());
                        dw.setString(2, x.getName());
                        dw.setString(3, x.getAddress());
                        dw.setString(4, x.getCity());
                        dw.setString(5, x.getPostal());
                        dw.setString(6, x.getPhone());
                        dw.setString(7, x.getEmail());
                        dw.setString(8, x.getContact());
                        dw.setString(9, x.getNotes());
                        dw.setBoolean(10, x.isVisible());
                        dw.setString(11, x.getId());
                    } catch (Exception e) { throw new BasicException(e); }
                }
            }).exec(si);
    }

    public int deleteSupplier(String id) throws BasicException {
        return new StaticSentence(s,
            "DELETE FROM SUPPLIERS WHERE ID=?",
            new SerializerWriteBasic(new Datas[]{Datas.STRING})).exec(id);
    }

    public SupplierInfo getSupplierById(String id) throws BasicException {
        List<SupplierInfo> list = new StaticSentence(s,
            "SELECT ID, TAXID, NAME, ADDRESS, CITY, POSTAL, PHONE, EMAIL, CONTACT, NOTES, VISIBLE FROM SUPPLIERS WHERE ID=?",
            new SerializerWriteBasic(new Datas[]{Datas.STRING}),
            (SerializerRead) new SerializerReadBasic(new Datas[]{Datas.STRING,Datas.STRING,Datas.STRING,Datas.STRING,Datas.STRING,Datas.STRING,Datas.STRING,Datas.STRING,Datas.STRING,Datas.STRING,Datas.BOOLEAN}) {
                public Object readValues(DataRead dr) throws BasicException {
                    SupplierInfo si = new SupplierInfo();
                    si.setId(dr.getString(1));
                    si.setTaxId(dr.getString(2));
                    si.setName(dr.getString(3));
                    si.setAddress(dr.getString(4));
                    si.setCity(dr.getString(5));
                    si.setPostal(dr.getString(6));
                    si.setPhone(dr.getString(7));
                    si.setEmail(dr.getString(8));
                    si.setContact(dr.getString(9));
                    si.setNotes(dr.getString(10));
                    si.setVisible(dr.getBoolean(11));
                    return si;
                }
            }).list(id);
        return list.isEmpty() ? null : (SupplierInfo) list.get(0);
    }
}
