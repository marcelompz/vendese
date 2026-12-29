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

import com.openbravo.basic.BasicException;
import com.openbravo.data.loader.*;
import com.openbravo.pos.forms.BeanFactoryDataSingle;
import com.openbravo.pos.inventory.LocationInfo;
import com.openbravo.pos.inventory.MovementReason;
import com.openbravo.pos.ticket.ProductInfoExt;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.UUID;

/**
 * Acceso a datos del modulo ligero de compras: proveedores, relacion
 * producto-proveedor, pedidos y recepcion de mercancia.
 */
public class DataLogicPurchases extends BeanFactoryDataSingle {

    protected Session s;

    private static final double EPSILON = 0.0000001;

    @Override
    public void init(Session s) {
        this.s = s;
    }

    public List<SupplierInfo> listSuppliers() throws BasicException {
        return readSuppliers("SELECT ID, TAXID, NAME, ADDRESS, CITY, POSTAL, PHONE, EMAIL, CONTACT, NOTES, VISIBLE, CREATED, UPDATED FROM SUPPLIERS ORDER BY NAME");
    }

    public List<SupplierInfo> listActiveSuppliers() throws BasicException {
        List<SupplierInfo> result = new ArrayList<SupplierInfo>();
        for (SupplierInfo si : listSuppliers()) {
            if (si.isVisible()) {
                result.add(si);
            }
        }
        return result;
    }

    public SupplierInfo getSupplierById(String id) throws BasicException {
        List<SupplierInfo> list = readSuppliers("SELECT ID, TAXID, NAME, ADDRESS, CITY, POSTAL, PHONE, EMAIL, CONTACT, NOTES, VISIBLE, CREATED, UPDATED FROM SUPPLIERS WHERE ID = ?", id);
        return list.isEmpty() ? null : list.get(0);
    }

    public int saveSupplier(SupplierInfo si) throws BasicException {
        validateSupplier(si);
        if (si.getId() == null || si.getId().trim().length() == 0) {
            si.setId(UUID.randomUUID().toString());
        }
        Date now = new Date();
        if (si.getCreated() == null) {
            si.setCreated(now);
        }
        si.setUpdated(now);
        return new PreparedSentence(s,
            "INSERT INTO SUPPLIERS (ID, TAXID, NAME, ADDRESS, CITY, POSTAL, PHONE, EMAIL, CONTACT, NOTES, VISIBLE, CREATED, UPDATED) VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?)",
            new SerializerWriteBasic(new Datas[] {
                Datas.STRING, Datas.STRING, Datas.STRING, Datas.STRING, Datas.STRING,
                Datas.STRING, Datas.STRING, Datas.STRING, Datas.STRING, Datas.STRING,
                Datas.BOOLEAN, Datas.TIMESTAMP, Datas.TIMESTAMP
            })).exec(supplierParams(si));
    }

    public int updateSupplier(SupplierInfo si) throws BasicException {
        validateSupplier(si);
        if (si.getId() == null || si.getId().trim().length() == 0) {
            throw new BasicException("Proveedor sin identificador");
        }
        si.setUpdated(new Date());
        if (si.getCreated() == null) {
            SupplierInfo old = getSupplierById(si.getId());
            si.setCreated(old == null ? null : old.getCreated());
        }
        return new PreparedSentence(s,
            "UPDATE SUPPLIERS SET TAXID=?, NAME=?, ADDRESS=?, CITY=?, POSTAL=?, PHONE=?, EMAIL=?, CONTACT=?, NOTES=?, VISIBLE=?, CREATED=?, UPDATED=? WHERE ID=?",
            new SerializerWriteBasic(new Datas[] {
                Datas.STRING, Datas.STRING, Datas.STRING, Datas.STRING, Datas.STRING,
                Datas.STRING, Datas.STRING, Datas.STRING, Datas.STRING, Datas.BOOLEAN,
                Datas.TIMESTAMP, Datas.TIMESTAMP, Datas.STRING
            })).exec(new Object[] {
                si.getTaxId(), si.getName(), si.getAddress(), si.getCity(), si.getPostal(),
                si.getPhone(), si.getEmail(), si.getContact(), si.getNotes(), si.isVisible(),
                si.getCreated(), si.getUpdated(), si.getId()
            });
    }

    public int deleteSupplier(String id) throws BasicException {
        return new PreparedSentence(s, "DELETE FROM SUPPLIERS WHERE ID=?",
            SerializerWriteString.INSTANCE).exec(id);
    }

    private void validateSupplier(SupplierInfo si) throws BasicException {
        if (si == null) {
            throw new BasicException("Proveedor vacio");
        }
        if (si.getName() == null || si.getName().trim().length() == 0) {
            throw new BasicException("El nombre del proveedor es obligatorio");
        }
    }

    private Object[] supplierParams(SupplierInfo si) {
        return new Object[] {
            si.getId(), si.getTaxId(), si.getName(), si.getAddress(), si.getCity(),
            si.getPostal(), si.getPhone(), si.getEmail(), si.getContact(), si.getNotes(),
            si.isVisible(), si.getCreated(), si.getUpdated()
        };
    }

    private List<SupplierInfo> readSuppliers(String sql, String... params) throws BasicException {
        PreparedSentence sentence = new PreparedSentence(s, sql,
            params.length == 0 ? null : SerializerWriteString.INSTANCE,
            new SerializerRead() {
                @Override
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
                    Boolean visible = dr.getBoolean(11);
                    si.setVisible(visible != null && visible.booleanValue());
                    si.setCreated(dr.getTimestamp(12));
                    si.setUpdated(dr.getTimestamp(13));
                    return si;
                }
            });
        if (params.length == 0) {
            List<SupplierInfo> result = sentence.list();
            return result;
        }
        List<SupplierInfo> result = sentence.list(params[0]);
        return result;
    }

    public List<ProductSupplierInfo> listProductSuppliers() throws BasicException {
        return readProductSuppliers("SELECT ID, PRODUCT, SUPPLIER, SUPPLIER_CODE, PRICEBUY, MINORDER, LEADDAYS, PREFERRED FROM PRODUCT_SUPPLIER ORDER BY PRODUCT, SUPPLIER");
    }

    public List<ProductSupplierInfo> listProductSuppliersByProduct(String productId) throws BasicException {
        return readProductSuppliers("SELECT ID, PRODUCT, SUPPLIER, SUPPLIER_CODE, PRICEBUY, MINORDER, LEADDAYS, PREFERRED FROM PRODUCT_SUPPLIER WHERE PRODUCT = ? ORDER BY PREFERRED DESC, SUPPLIER", productId);
    }

    public List<ProductSupplierInfo> listProductSuppliersBySupplier(String supplierId) throws BasicException {
        return readProductSuppliers("SELECT ID, PRODUCT, SUPPLIER, SUPPLIER_CODE, PRICEBUY, MINORDER, LEADDAYS, PREFERRED FROM PRODUCT_SUPPLIER WHERE SUPPLIER = ? ORDER BY PRODUCT", supplierId);
    }

    public ProductSupplierInfo getProductSupplierById(String id) throws BasicException {
        List<ProductSupplierInfo> list = readProductSuppliers("SELECT ID, PRODUCT, SUPPLIER, SUPPLIER_CODE, PRICEBUY, MINORDER, LEADDAYS, PREFERRED FROM PRODUCT_SUPPLIER WHERE ID = ?", id);
        return list.isEmpty() ? null : list.get(0);
    }

    public int saveProductSupplier(final ProductSupplierInfo psi) throws BasicException {
        validateProductSupplier(psi);
        if (psi.getId() == null || psi.getId().trim().length() == 0) {
            psi.setId(UUID.randomUUID().toString());
        }
        return new Transaction<Integer>(s) {
            @Override
            protected Integer transact() throws BasicException {
                if (psi.isPreferred()) {
                    clearPreferred(psi.getProductId(), psi.getId());
                }
                return insertProductSupplier(psi);
            }
        }.execute();
    }

    public int updateProductSupplier(final ProductSupplierInfo psi) throws BasicException {
        validateProductSupplier(psi);
        if (psi.getId() == null || psi.getId().trim().length() == 0) {
            throw new BasicException("Relacion producto-proveedor sin identificador");
        }
        return new Transaction<Integer>(s) {
            @Override
            protected Integer transact() throws BasicException {
                if (psi.isPreferred()) {
                    clearPreferred(psi.getProductId(), psi.getId());
                }
                return new PreparedSentence(s,
                    "UPDATE PRODUCT_SUPPLIER SET PRODUCT=?, SUPPLIER=?, SUPPLIER_CODE=?, PRICEBUY=?, MINORDER=?, LEADDAYS=?, PREFERRED=? WHERE ID=?",
                    new SerializerWriteBasic(new Datas[] {
                        Datas.STRING, Datas.STRING, Datas.STRING, Datas.DOUBLE,
                        Datas.DOUBLE, Datas.INT, Datas.BOOLEAN, Datas.STRING
                    })).exec(new Object[] {
                        psi.getProductId(), psi.getSupplierId(), psi.getSupplierCode(),
                        psi.getPriceBuy(), psi.getMinOrder(), psi.getLeadDays(),
                        psi.isPreferred(), psi.getId()
                    });
            }
        }.execute();
    }

    public int deleteProductSupplier(String id) throws BasicException {
        return new PreparedSentence(s, "DELETE FROM PRODUCT_SUPPLIER WHERE ID=?",
            SerializerWriteString.INSTANCE).exec(id);
    }

    public boolean isPreferredSupplier(String productId, String supplierId) throws BasicException {
        List<ProductSupplierInfo> rows = readProductSuppliers(
            "SELECT ID, PRODUCT, SUPPLIER, SUPPLIER_CODE, PRICEBUY, MINORDER, LEADDAYS, PREFERRED FROM PRODUCT_SUPPLIER WHERE PRODUCT = ? AND SUPPLIER = ?",
            productId, supplierId);
        for (ProductSupplierInfo row : rows) {
            if (row.isPreferred()) {
                return true;
            }
        }
        return false;
    }

    private void validateProductSupplier(ProductSupplierInfo psi) throws BasicException {
        if (psi == null) {
            throw new BasicException("Relacion producto-proveedor vacia");
        }
        if (psi.getProductId() == null || psi.getProductId().trim().length() == 0) {
            throw new BasicException("Producto obligatorio");
        }
        if (psi.getSupplierId() == null || psi.getSupplierId().trim().length() == 0) {
            throw new BasicException("Proveedor obligatorio");
        }
        if (Double.isNaN(psi.getPriceBuy()) || Double.isInfinite(psi.getPriceBuy()) || psi.getPriceBuy() < 0) {
            throw new BasicException("Precio de compra invalido");
        }
        if (Double.isNaN(psi.getMinOrder()) || Double.isInfinite(psi.getMinOrder()) || psi.getMinOrder() < 0) {
            throw new BasicException("Pedido minimo invalido");
        }
        if (psi.getLeadDays() < 0) {
            throw new BasicException("Plazo de entrega invalido");
        }
        assertExists("PRODUCTS", psi.getProductId(), "Producto");
        assertExists("SUPPLIERS", psi.getSupplierId(), "Proveedor");
    }

    private void clearPreferred(String productId, String exceptId) throws BasicException {
        new PreparedSentence(s,
            "UPDATE PRODUCT_SUPPLIER SET PREFERRED = ? WHERE PRODUCT = ? AND ID <> ?",
            new SerializerWriteBasic(new Datas[] {Datas.BOOLEAN, Datas.STRING, Datas.STRING}))
            .exec(new Object[] {Boolean.FALSE, productId, exceptId});
    }

    private int insertProductSupplier(ProductSupplierInfo psi) throws BasicException {
        return new PreparedSentence(s,
            "INSERT INTO PRODUCT_SUPPLIER (ID, PRODUCT, SUPPLIER, SUPPLIER_CODE, PRICEBUY, MINORDER, LEADDAYS, PREFERRED) VALUES (?,?,?,?,?,?,?,?)",
            new SerializerWriteBasic(new Datas[] {
                Datas.STRING, Datas.STRING, Datas.STRING, Datas.STRING,
                Datas.DOUBLE, Datas.DOUBLE, Datas.INT, Datas.BOOLEAN
            })).exec(new Object[] {
                psi.getId(), psi.getProductId(), psi.getSupplierId(), psi.getSupplierCode(),
                psi.getPriceBuy(), psi.getMinOrder(), psi.getLeadDays(), psi.isPreferred()
            });
    }

    private List<ProductSupplierInfo> readProductSuppliers(String sql, String... params) throws BasicException {
        PreparedSentence sentence = new PreparedSentence(s, sql,
            params.length == 0 ? null : new SerializerWriteBasic(params.length == 1
                ? new Datas[] {Datas.STRING}
                : new Datas[] {Datas.STRING, Datas.STRING}),
            new SerializerRead() {
                @Override
                public Object readValues(DataRead dr) throws BasicException {
                    ProductSupplierInfo psi = new ProductSupplierInfo();
                    psi.setId(dr.getString(1));
                    psi.setProductId(dr.getString(2));
                    psi.setSupplierId(dr.getString(3));
                    psi.setSupplierCode(dr.getString(4));
                    psi.setPriceBuy(zero(dr.getDouble(5)));
                    psi.setMinOrder(zero(dr.getDouble(6)));
                    Integer leadDays = dr.getInt(7);
                    psi.setLeadDays(leadDays == null ? 0 : leadDays.intValue());
                    Boolean preferred = dr.getBoolean(8);
                    psi.setPreferred(preferred != null && preferred.booleanValue());
                    return psi;
                }
            });
        if (params.length == 0) {
            return sentence.list();
        }
        if (params.length == 1) {
            return sentence.list(new Object[] {params[0]});
        }
        return sentence.list(new Object[] {params[0], params[1]});
    }

    public List<ProductInfoExt> listProductsForPurchase() throws BasicException {
        return new PreparedSentence(s,
            "SELECT ID, REFERENCE, NAME, PRICEBUY FROM PRODUCTS ORDER BY NAME",
            null,
            new SerializerRead() {
                @Override
                public Object readValues(DataRead dr) throws BasicException {
                    ProductInfoExt p = new ProductInfoExt();
                    p.setID(dr.getString(1));
                    p.setReference(dr.getString(2));
                    p.setName(dr.getString(3));
                    p.setPriceBuy(zero(dr.getDouble(4)));
                    return p;
                }
            }).list();
    }

    public List<LocationInfo> listLocations() throws BasicException {
        return new PreparedSentence(s,
            "SELECT ID, NAME, ADDRESS FROM LOCATIONS ORDER BY NAME",
            null,
            new SerializerRead() {
                @Override
                public Object readValues(DataRead dr) throws BasicException {
                    LocationInfo loc = new LocationInfo();
                    loc.setID(dr.getString(1));
                    loc.setName(dr.getString(2));
                    loc.setAddress(dr.getString(3));
                    return loc;
                }
            }).list();
    }

    public List<PeopleInfo> listPeople() throws BasicException {
        return new PreparedSentence(s,
            "SELECT ID, NAME, VISIBLE FROM PEOPLE WHERE VISIBLE = ? ORDER BY NAME",
            new SerializerWriteBasic(new Datas[] {Datas.BOOLEAN}),
            new SerializerRead() {
                @Override
                public Object readValues(DataRead dr) throws BasicException {
                    PeopleInfo person = new PeopleInfo();
                    person.setId(dr.getString(1));
                    person.setName(dr.getString(2));
                    Boolean visible = dr.getBoolean(3);
                    person.setVisible(visible != null && visible.booleanValue());
                    return person;
                }
            }).list(new Object[] {Boolean.TRUE});
    }

    public List<PurchaseOrder> listPurchaseOrders() throws BasicException {
        List<PurchaseOrder> orders = new PreparedSentence(s,
            "SELECT ID, SUPPLIER, DATE, STATUS, LOCATION, NOTES, PERSON, TOTAL, CREATED, UPDATED FROM PURCHASE_ORDERS ORDER BY DATE DESC, ID DESC",
            null,
            orderSerializer()).list();
        for (PurchaseOrder order : orders) {
            order.setLines(listPurchaseOrderLines(order.getId()));
        }
        return orders;
    }

    public List<PurchaseOrder> listOpenPurchaseOrders() throws BasicException {
        List<PurchaseOrder> orders = new PreparedSentence(s,
            "SELECT ID, SUPPLIER, DATE, STATUS, LOCATION, NOTES, PERSON, TOTAL, CREATED, UPDATED FROM PURCHASE_ORDERS WHERE STATUS = ? OR STATUS = ? ORDER BY DATE DESC, ID DESC",
            new SerializerWriteBasic(new Datas[] {Datas.STRING, Datas.STRING}),
            orderSerializer()).list(new Object[] {
                PurchaseOrderStatus.ORDERED, PurchaseOrderStatus.PARTIAL
            });
        for (PurchaseOrder order : orders) {
            order.setLines(listPurchaseOrderLines(order.getId()));
        }
        return orders;
    }

    public PurchaseOrder getPurchaseOrderById(String id) throws BasicException {
        List<PurchaseOrder> orders = new PreparedSentence(s,
            "SELECT ID, SUPPLIER, DATE, STATUS, LOCATION, NOTES, PERSON, TOTAL, CREATED, UPDATED FROM PURCHASE_ORDERS WHERE ID = ?",
            SerializerWriteString.INSTANCE,
            orderSerializer()).list(id);
        if (orders.isEmpty()) {
            return null;
        }
        PurchaseOrder order = orders.get(0);
        order.setLines(listPurchaseOrderLines(order.getId()));
        return order;
    }

    public List<PurchaseOrderLine> listPurchaseOrderLines(String orderId) throws BasicException {
        return new PreparedSentence(s,
            "SELECT ID, ORDER_ID, LINE, PRODUCT, ATTSETINSTANCE_ID, UNITS, PRICE, RECEIVED, NOTES FROM PURCHASE_ORDERLINES WHERE ORDER_ID = ? ORDER BY LINE",
            SerializerWriteString.INSTANCE,
            lineSerializer()).list(orderId);
    }

    public PurchaseOrderLine getPurchaseOrderLineById(String id) throws BasicException {
        List<PurchaseOrderLine> lines = new PreparedSentence(s,
            "SELECT ID, ORDER_ID, LINE, PRODUCT, ATTSETINSTANCE_ID, UNITS, PRICE, RECEIVED, NOTES FROM PURCHASE_ORDERLINES WHERE ID = ?",
            SerializerWriteString.INSTANCE,
            lineSerializer()).list(id);
        return lines.isEmpty() ? null : lines.get(0);
    }

    public int savePurchaseOrder(final PurchaseOrder order) throws BasicException {
        if (order == null) {
            throw new BasicException("Pedido vacio");
        }
        if (order.getId() == null || order.getId().trim().length() == 0) {
            order.setId(UUID.randomUUID().toString());
        }
        final boolean exists = count("SELECT COUNT(*) FROM PURCHASE_ORDERS WHERE ID = ?", order.getId()) > 0;
        if (order.getStatus() == null || order.getStatus().trim().length() == 0) {
            order.setStatus(PurchaseOrderStatus.DRAFT);
        }
        if (!PurchaseOrderStatus.DRAFT.equals(order.getStatus())) {
            throw new BasicException("Solo se pueden guardar pedidos en estado DRAFT");
        }
        if (!exists && !PurchaseOrderStatus.DRAFT.equals(order.getStatus())) {
            throw new BasicException("Los pedidos nuevos deben crearse en estado DRAFT");
        }
        return new Transaction<Integer>(s) {
            @Override
            protected Integer transact() throws BasicException {
                if (exists) {
                    PurchaseOrder old = getPurchaseOrderById(order.getId());
                    if (old == null) {
                        throw new BasicException("Pedido no encontrado");
                    }
                    if (!PurchaseOrderStatus.isEditable(old.getStatus())) {
                        throw new BasicException("El pedido no es editable en estado " + old.getStatus());
                    }
                    for (PurchaseOrderLine oldLine : old.getLines()) {
                        if (oldLine.getReceived() > EPSILON) {
                            throw new BasicException("No se puede editar un pedido con recepciones");
                        }
                    }
                }
                validateOrderHeader(order);
                normalizeLines(order);
                Date now = new Date();
                if (order.getDate() == null) {
                    order.setDate(now);
                }
                if (order.getCreated() == null) {
                    order.setCreated(now);
                }
                order.setUpdated(now);
                if (exists) {
                    int updated = new PreparedSentence(s,
                        "UPDATE PURCHASE_ORDERS SET SUPPLIER=?, DATE=?, STATUS=?, LOCATION=?, NOTES=?, PERSON=?, TOTAL=?, UPDATED=? WHERE ID=?",
                        new SerializerWriteBasic(new Datas[] {
                            Datas.STRING, Datas.TIMESTAMP, Datas.STRING, Datas.STRING,
                            Datas.STRING, Datas.STRING, Datas.DOUBLE, Datas.TIMESTAMP,
                            Datas.STRING
                        })).exec(new Object[] {
                            order.getSupplierId(), order.getDate(), order.getStatus(),
                            order.getLocationId(), order.getNotes(), order.getPersonId(),
                            order.getTotal(), order.getUpdated(), order.getId()
                        });
                    if (updated != 1) {
                        throw new BasicException("No se pudo actualizar el pedido");
                    }
                    new PreparedSentence(s, "DELETE FROM PURCHASE_ORDERLINES WHERE ORDER_ID = ?",
                        SerializerWriteString.INSTANCE).exec(order.getId());
                } else {
                    new PreparedSentence(s,
                        "INSERT INTO PURCHASE_ORDERS (ID, SUPPLIER, DATE, STATUS, LOCATION, NOTES, PERSON, TOTAL, CREATED, UPDATED) VALUES (?,?,?,?,?,?,?,?,?,?)",
                        new SerializerWriteBasic(new Datas[] {
                            Datas.STRING, Datas.STRING, Datas.TIMESTAMP, Datas.STRING,
                            Datas.STRING, Datas.STRING, Datas.STRING, Datas.DOUBLE,
                            Datas.TIMESTAMP, Datas.TIMESTAMP
                        })).exec(new Object[] {
                            order.getId(), order.getSupplierId(), order.getDate(),
                            order.getStatus(), order.getLocationId(), order.getNotes(),
                            order.getPersonId(), order.getTotal(), order.getCreated(),
                            order.getUpdated()
                        });
                }
                for (PurchaseOrderLine line : order.getLines()) {
                    new PreparedSentence(s,
                        "INSERT INTO PURCHASE_ORDERLINES (ID, ORDER_ID, LINE, PRODUCT, ATTSETINSTANCE_ID, UNITS, PRICE, RECEIVED, NOTES) VALUES (?,?,?,?,?,?,?,?,?)",
                        new SerializerWriteBasic(new Datas[] {
                            Datas.STRING, Datas.STRING, Datas.INT, Datas.STRING,
                            Datas.STRING, Datas.DOUBLE, Datas.DOUBLE, Datas.DOUBLE,
                            Datas.STRING
                        })).exec(new Object[] {
                            line.getId(), order.getId(), line.getLine(), line.getProductId(),
                            line.getAttributeSetInstanceId(), line.getUnits(), line.getPrice(),
                            line.getReceived(), line.getNotes()
                        });
                }
                return 1;
            }
        }.execute();
    }

    public int confirmPurchaseOrder(final String orderId) throws BasicException {
        return new Transaction<Integer>(s) {
            @Override
            protected Integer transact() throws BasicException {
                PurchaseOrder order = getPurchaseOrderById(orderId);
                if (order == null) {
                    throw new BasicException("Pedido no encontrado");
                }
                if (!PurchaseOrderStatus.DRAFT.equals(order.getStatus())) {
                    throw new BasicException("Solo se confirman pedidos en estado DRAFT");
                }
                if (order.getLines().isEmpty()) {
                    throw new BasicException("El pedido no tiene lineas");
                }
                for (PurchaseOrderLine line : order.getLines()) {
                    if (line.getUnits() <= 0) {
                        throw new BasicException("Hay lineas sin unidades");
                    }
                }
                return new PreparedSentence(s,
                    "UPDATE PURCHASE_ORDERS SET STATUS=?, UPDATED=? WHERE ID=?",
                    new SerializerWriteBasic(new Datas[] {Datas.STRING, Datas.TIMESTAMP, Datas.STRING}))
                    .exec(new Object[] {
                        PurchaseOrderStatus.ORDERED, new Date(), orderId
                    });
            }
        }.execute();
    }

    public int cancelPurchaseOrder(final String orderId) throws BasicException {
        return new Transaction<Integer>(s) {
            @Override
            protected Integer transact() throws BasicException {
                PurchaseOrder order = getPurchaseOrderById(orderId);
                if (order == null) {
                    throw new BasicException("Pedido no encontrado");
                }
                if (!PurchaseOrderStatus.DRAFT.equals(order.getStatus())) {
                    throw new BasicException("Solo se anulan pedidos en estado DRAFT");
                }
                return new PreparedSentence(s,
                    "UPDATE PURCHASE_ORDERS SET STATUS=?, UPDATED=? WHERE ID=?",
                    new SerializerWriteBasic(new Datas[] {Datas.STRING, Datas.TIMESTAMP, Datas.STRING}))
                    .exec(new Object[] {
                        PurchaseOrderStatus.CANCELLED, new Date(), orderId
                    });
            }
        }.execute();
    }

    public int deletePurchaseOrder(final String orderId) throws BasicException {
        return new Transaction<Integer>(s) {
            @Override
            protected Integer transact() throws BasicException {
                PurchaseOrder order = getPurchaseOrderById(orderId);
                if (order == null) {
                    return 0;
                }
                if (!PurchaseOrderStatus.DRAFT.equals(order.getStatus())) {
                    throw new BasicException("Solo se eliminan pedidos en estado DRAFT");
                }
                new PreparedSentence(s, "DELETE FROM PURCHASE_ORDERLINES WHERE ORDER_ID = ?",
                    SerializerWriteString.INSTANCE).exec(orderId);
                return new PreparedSentence(s, "DELETE FROM PURCHASE_ORDERS WHERE ID = ?",
                    SerializerWriteString.INSTANCE).exec(orderId);
            }
        }.execute();
    }

    private void validateOrderHeader(PurchaseOrder order) throws BasicException {
        if (order.getSupplierId() == null || order.getSupplierId().trim().length() == 0) {
            throw new BasicException("Proveedor obligatorio");
        }
        assertExists("SUPPLIERS", order.getSupplierId(), "Proveedor");
        if (order.getLocationId() != null && order.getLocationId().trim().length() > 0) {
            assertExists("LOCATIONS", order.getLocationId(), "Ubicacion");
        } else {
            order.setLocationId(null);
        }
        if (order.getPersonId() != null && order.getPersonId().trim().length() > 0) {
            assertExists("PEOPLE", order.getPersonId(), "Usuario");
        } else {
            order.setPersonId(null);
        }
    }

    private void normalizeLines(PurchaseOrder order) throws BasicException {
        double total = 0.0;
        int index = 0;
        List<PurchaseOrderLine> lines = order.getLines();
        if (lines == null) {
            lines = new ArrayList<PurchaseOrderLine>();
            order.setLines(lines);
        }
        for (PurchaseOrderLine line : lines) {
            index++;
            if (line == null) {
                throw new BasicException("Linea de pedido vacia");
            }
            if (line.getId() == null || line.getId().trim().length() == 0) {
                line.setId(UUID.randomUUID().toString());
            }
            line.setOrderId(order.getId());
            if (line.getLine() <= 0) {
                line.setLine(index);
            }
            if (line.getProductId() == null || line.getProductId().trim().length() == 0) {
                throw new BasicException("Producto obligatorio en la linea " + line.getLine());
            }
            assertExists("PRODUCTS", line.getProductId(), "Producto");
            if (Double.isNaN(line.getUnits()) || Double.isInfinite(line.getUnits()) || line.getUnits() <= 0) {
                throw new BasicException("Unidades invalidas en la linea " + line.getLine());
            }
            if (Double.isNaN(line.getPrice()) || Double.isInfinite(line.getPrice()) || line.getPrice() < 0) {
                throw new BasicException("Precio invalido en la linea " + line.getLine());
            }
            if (line.getReceived() < 0 || line.getReceived() > line.getUnits() + EPSILON) {
                throw new BasicException("Unidades recibidas invalidas en la linea " + line.getLine());
            }
            total += line.getUnits() * line.getPrice();
        }
        order.setTotal(total);
    }

    public int receiveOrderLine(String orderLineId, double units, String locationId, String userId, String notes) throws BasicException {
        final String lineId = orderLineId;
        final double receivedUnits = units;
        final String requestedLocation = locationId;
        final String appUser = userId;
        final String receiptNotes = notes;
        return new Transaction<Integer>(s) {
            @Override
            protected Integer transact() throws BasicException {
                Object[] ctx = readReceiptContext(lineId);
                if (ctx == null) {
                    throw new BasicException("Linea de pedido no encontrada");
                }
                String orderId = (String) ctx[0];
                String productId = (String) ctx[1];
                String attrsId = (String) ctx[2];
                double ordered = zero((Double) ctx[3]);
                double price = zero((Double) ctx[4]);
                double alreadyReceived = zero((Double) ctx[5]);
                String status = (String) ctx[6];
                String orderLocation = (String) ctx[7];
                String supplierId = (String) ctx[8];
                if (!PurchaseOrderStatus.isReceivable(status)) {
                    throw new BasicException("El pedido no admite recepciones en estado " + status);
                }
                double pending = ordered - alreadyReceived;
                if (Double.isNaN(receivedUnits) || Double.isInfinite(receivedUnits) || receivedUnits <= 0) {
                    throw new BasicException("Las unidades a recibir deben ser mayores que cero");
                }
                if (receivedUnits > pending + EPSILON) {
                    throw new BasicException("No se pueden recibir mas unidades de las pendientes");
                }
                double toReceive = Math.abs(receivedUnits - pending) <= EPSILON ? pending : receivedUnits;
                String effectiveLocation = requestedLocation;
                if (effectiveLocation == null || effectiveLocation.trim().length() == 0) {
                    effectiveLocation = orderLocation;
                }
                if (effectiveLocation == null || effectiveLocation.trim().length() == 0) {
                    throw new BasicException("Ubicacion de recepcion obligatoria");
                }
                assertExists("LOCATIONS", effectiveLocation, "Ubicacion");
                int updatedLine = new PreparedSentence(s,
                    "UPDATE PURCHASE_ORDERLINES SET RECEIVED = RECEIVED + ? WHERE ID = ? AND RECEIVED = ?",
                    new SerializerWriteBasic(new Datas[] {Datas.DOUBLE, Datas.STRING, Datas.DOUBLE}))
                    .exec(new Object[] {toReceive, lineId, alreadyReceived});
                if (updatedLine != 1) {
                    throw new BasicException("La linea fue modificada por otra recepcion");
                }
                Integer reason = (Integer) MovementReason.IN_PURCHASE.getKey();
                new PreparedSentence(s,
                    "INSERT INTO STOCKDIARY (ID, DATENEW, REASON, LOCATION, PRODUCT, ATTRIBUTESETINSTANCE_ID, UNITS, PRICE, APPUSER) VALUES (?,?,?,?,?,?,?,?,?)",
                    new SerializerWriteBasic(new Datas[] {
                        Datas.STRING, Datas.TIMESTAMP, Datas.INT, Datas.STRING,
                        Datas.STRING, Datas.STRING, Datas.DOUBLE, Datas.DOUBLE,
                        Datas.STRING
                    })).exec(new Object[] {
                        UUID.randomUUID().toString(), new Date(), reason, effectiveLocation,
                        productId, attrsId, toReceive, price, appUser
                    });
                updateStockCurrent(effectiveLocation, productId, attrsId, toReceive);
                if (isPreferredSupplier(productId, supplierId)) {
                    new PreparedSentence(s, "UPDATE PRODUCTS SET PRICEBUY = ? WHERE ID = ?",
                        new SerializerWriteBasic(new Datas[] {Datas.DOUBLE, Datas.STRING}))
                        .exec(new Object[] {price, productId});
                }
                String newStatus = PurchaseOrderStatus.RECEIVED;
                for (PurchaseOrderLine line : listPurchaseOrderLines(orderId)) {
                    if (line.getReceived() < line.getUnits() - EPSILON) {
                        newStatus = PurchaseOrderStatus.PARTIAL;
                        break;
                    }
                }
                new PreparedSentence(s,
                    "UPDATE PURCHASE_ORDERS SET STATUS=?, UPDATED=? WHERE ID=?",
                    new SerializerWriteBasic(new Datas[] {Datas.STRING, Datas.TIMESTAMP, Datas.STRING}))
                    .exec(new Object[] {newStatus, new Date(), orderId});
                if (receiptNotes != null && receiptNotes.trim().length() > 0) {
                    new PreparedSentence(s,
                        "UPDATE PURCHASE_ORDERLINES SET NOTES = ? WHERE ID = ?",
                        new SerializerWriteBasic(new Datas[] {Datas.STRING, Datas.STRING}))
                        .exec(new Object[] {receiptNotes.trim(), lineId});
                }
                return 1;
            }
        }.execute();
    }

    public int receiveOrderLine(String orderLineId, double units, String locationId, String userId) throws BasicException {
        return receiveOrderLine(orderLineId, units, locationId, userId, null);
    }

    private Object[] readReceiptContext(String orderLineId) throws BasicException {
        return (Object[]) new PreparedSentence(s,
            "SELECT l.ORDER_ID, l.PRODUCT, l.ATTSETINSTANCE_ID, l.UNITS, l.PRICE, l.RECEIVED, o.STATUS, o.LOCATION, o.SUPPLIER "
                + "FROM PURCHASE_ORDERLINES l INNER JOIN PURCHASE_ORDERS o ON l.ORDER_ID = o.ID WHERE l.ID = ?",
            SerializerWriteString.INSTANCE,
            new SerializerRead() {
                @Override
                public Object readValues(DataRead dr) throws BasicException {
                    return new Object[] {
                        dr.getString(1), dr.getString(2), dr.getString(3),
                        dr.getDouble(4), dr.getDouble(5), dr.getDouble(6),
                        dr.getString(7), dr.getString(8), dr.getString(9)
                    };
                }
            }).find(orderLineId);
    }

    private void updateStockCurrent(String locationId, String productId, String attrsId, double units) throws BasicException {
        int updated;
        if (attrsId == null) {
            updated = new PreparedSentence(s,
                "UPDATE STOCKCURRENT SET UNITS = (UNITS + ?) WHERE LOCATION = ? AND PRODUCT = ? AND ATTRIBUTESETINSTANCE_ID IS NULL",
                new SerializerWriteBasic(new Datas[] {Datas.DOUBLE, Datas.STRING, Datas.STRING}))
                .exec(new Object[] {units, locationId, productId});
        } else {
            updated = new PreparedSentence(s,
                "UPDATE STOCKCURRENT SET UNITS = (UNITS + ?) WHERE LOCATION = ? AND PRODUCT = ? AND ATTRIBUTESETINSTANCE_ID = ?",
                new SerializerWriteBasic(new Datas[] {Datas.DOUBLE, Datas.STRING, Datas.STRING, Datas.STRING}))
                .exec(new Object[] {units, locationId, productId, attrsId});
        }
        if (updated == 0) {
            new PreparedSentence(s,
                "INSERT INTO STOCKCURRENT (LOCATION, PRODUCT, ATTRIBUTESETINSTANCE_ID, UNITS) VALUES (?, ?, ?, ?)",
                new SerializerWriteBasic(new Datas[] {Datas.STRING, Datas.STRING, Datas.STRING, Datas.DOUBLE}))
                .exec(new Object[] {locationId, productId, attrsId, units});
        }
    }

    private SerializerRead orderSerializer() {
        return new SerializerRead() {
            @Override
            public Object readValues(DataRead dr) throws BasicException {
                PurchaseOrder order = new PurchaseOrder();
                order.setId(dr.getString(1));
                order.setSupplierId(dr.getString(2));
                order.setDate(dr.getTimestamp(3));
                order.setStatus(dr.getString(4));
                order.setLocationId(dr.getString(5));
                order.setNotes(dr.getString(6));
                order.setPersonId(dr.getString(7));
                order.setTotal(zero(dr.getDouble(8)));
                order.setCreated(dr.getTimestamp(9));
                order.setUpdated(dr.getTimestamp(10));
                return order;
            }
        };
    }

    private SerializerRead lineSerializer() {
        return new SerializerRead() {
            @Override
            public Object readValues(DataRead dr) throws BasicException {
                PurchaseOrderLine line = new PurchaseOrderLine();
                line.setId(dr.getString(1));
                line.setOrderId(dr.getString(2));
                Integer lineNo = dr.getInt(3);
                line.setLine(lineNo == null ? 0 : lineNo.intValue());
                line.setProductId(dr.getString(4));
                line.setAttributeSetInstanceId(dr.getString(5));
                line.setUnits(zero(dr.getDouble(6)));
                line.setPrice(zero(dr.getDouble(7)));
                line.setReceived(zero(dr.getDouble(8)));
                line.setNotes(dr.getString(9));
                return line;
            }
        };
    }

    private int count(String sql, String id) throws BasicException {
        Integer value = (Integer) new PreparedSentence(s, sql, SerializerWriteString.INSTANCE,
            SerializerReadInteger.INSTANCE).find(id);
        return value == null ? 0 : value.intValue();
    }

    private void assertExists(String table, String id, String label) throws BasicException {
        if (id == null || id.trim().length() == 0) {
            throw new BasicException(label + " obligatorio");
        }
        if (count("SELECT COUNT(*) FROM " + table + " WHERE ID = ?", id) == 0) {
            throw new BasicException(label + " no existe: " + id);
        }
    }

    private static double zero(Double value) {
        return value == null ? 0.0 : value.doubleValue();
    }
}
