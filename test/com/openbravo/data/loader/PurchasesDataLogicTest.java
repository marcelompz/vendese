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

package com.openbravo.data.loader;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;
import com.openbravo.basic.BasicException;
import com.openbravo.pos.purchases.DataLogicPurchases;
import com.openbravo.pos.purchases.PeopleInfo;
import com.openbravo.pos.purchases.ProductSupplierInfo;
import com.openbravo.pos.purchases.PurchaseOrder;
import com.openbravo.pos.purchases.PurchaseOrderLine;
import com.openbravo.pos.purchases.PurchaseOrderStatus;
import com.openbravo.pos.purchases.SupplierInfo;
import java.sql.Connection;
import java.util.List;
import org.junit.Test;

/**
 * Pruebas de integracion del modulo ligero de compras sobre el esquema SQLite
 * real con claves foraneas activas.
 */
public class PurchasesDataLogicTest {

    private static final String PRODUCT_ID = "xxx999_999xxx_x9x9x9";

    @Test
    public void supplierAndProductSupplierCrud() throws Exception {
        Session session = newSession();
        try {
            DataLogicPurchases dl = new DataLogicPurchases();
            dl.init(session);

            SupplierInfo supplier = new SupplierInfo();
            supplier.setName("Proveedor Uno");
            supplier.setTaxId("12345678");
            supplier.setAddress("Calle 1");
            supplier.setCity("Asuncion");
            supplier.setPhone("099111111");
            supplier.setEmail("compras@example.com");
            supplier.setContact("Ana");
            supplier.setNotes("Preferido");
            assertEquals(1, dl.saveSupplier(supplier));

            SupplierInfo loaded = dl.getSupplierById(supplier.getId());
            assertNotNull(loaded);
            assertEquals("Proveedor Uno", loaded.getName());
            assertEquals("12345678", loaded.getTaxId());
            assertEquals("Asuncion", loaded.getCity());
            assertTrue(loaded.isVisible());
            assertNotNull(loaded.getCreated());
            assertNotNull(loaded.getUpdated());

            loaded.setName("Proveedor Uno Actualizado");
            loaded.setVisible(false);
            assertEquals(1, dl.updateSupplier(loaded));
            SupplierInfo updated = dl.getSupplierById(supplier.getId());
            assertEquals("Proveedor Uno Actualizado", updated.getName());
            assertFalse(updated.isVisible());
            assertTrue(dl.listActiveSuppliers().isEmpty());

            SupplierInfo second = new SupplierInfo();
            second.setName("Proveedor Dos");
            dl.saveSupplier(second);

            ProductSupplierInfo firstLink = new ProductSupplierInfo();
            firstLink.setProductId(PRODUCT_ID);
            firstLink.setSupplierId(supplier.getId());
            firstLink.setSupplierCode("PROV-001");
            firstLink.setPriceBuy(10.5);
            firstLink.setMinOrder(2);
            firstLink.setLeadDays(5);
            firstLink.setPreferred(true);
            assertEquals(1, dl.saveProductSupplier(firstLink));

            assertNotNull(dl.getProductSupplierById(firstLink.getId()));
            assertTrue(dl.isPreferredSupplier(PRODUCT_ID, supplier.getId()));
            assertEquals(1, dl.listProductSuppliersByProduct(PRODUCT_ID).size());
            assertEquals(1, dl.listProductSuppliersBySupplier(supplier.getId()).size());

            ProductSupplierInfo secondLink = new ProductSupplierInfo();
            secondLink.setProductId(PRODUCT_ID);
            secondLink.setSupplierId(second.getId());
            secondLink.setPriceBuy(9.75);
            secondLink.setPreferred(true);
            dl.saveProductSupplier(secondLink);

            assertFalse("Solo puede haber un proveedor preferido por producto",
                    dl.isPreferredSupplier(PRODUCT_ID, supplier.getId()));
            assertTrue(dl.isPreferredSupplier(PRODUCT_ID, second.getId()));

            firstLink.setPriceBuy(11.0);
            firstLink.setPreferred(false);
            dl.updateProductSupplier(firstLink);
            ProductSupplierInfo reloaded = dl.getProductSupplierById(firstLink.getId());
            assertEquals(11.0, reloaded.getPriceBuy(), 0.0001);
            assertFalse(reloaded.isPreferred());

            assertEquals(1, dl.deleteProductSupplier(firstLink.getId()));
            assertEquals(1, dl.listProductSuppliersByProduct(PRODUCT_ID).size());
        } finally {
            session.close();
        }
    }

    @Test
    public void orderLifecycleAndPartialFullReception() throws Exception {
        Session session = newSession();
        try {
            DataLogicPurchases dl = new DataLogicPurchases();
            dl.init(session);
            Connection c = session.getConnection();

            SupplierInfo supplier = new SupplierInfo();
            supplier.setName("Proveedor Preferido");
            dl.saveSupplier(supplier);

            ProductSupplierInfo link = new ProductSupplierInfo();
            link.setProductId(PRODUCT_ID);
            link.setSupplierId(supplier.getId());
            link.setPriceBuy(1.0);
            link.setPreferred(true);
            dl.saveProductSupplier(link);

            PurchaseOrder order = new PurchaseOrder();
            order.setSupplierId(supplier.getId());
            order.setLocationId("0");
            order.setPersonId("0");
            order.setNotes("Pedido de prueba");
            PurchaseOrderLine line = new PurchaseOrderLine();
            line.setProductId(PRODUCT_ID);
            line.setUnits(5.0);
            line.setPrice(4.0);
            order.getLines().add(line);

            assertEquals(1, dl.savePurchaseOrder(order));
            PurchaseOrder saved = dl.getPurchaseOrderById(order.getId());
            assertNotNull(saved);
            assertEquals(PurchaseOrderStatus.DRAFT, saved.getStatus());
            assertEquals(20.0, saved.getTotal(), 0.0001);
            assertEquals(1, saved.getLines().size());
            assertEquals(0.0, saved.getLines().get(0).getReceived(), 0.0001);
            assertEquals("Pedido de prueba", saved.getNotes());
            assertEquals("0", saved.getPersonId());

            assertEquals(1, dl.confirmPurchaseOrder(order.getId()));
            PurchaseOrder ordered = dl.getPurchaseOrderById(order.getId());
            assertEquals(PurchaseOrderStatus.ORDERED, ordered.getStatus());
            assertEquals(1, dl.listOpenPurchaseOrders().size());

            boolean failed = false;
            try {
                dl.receiveOrderLine(line.getId(), 0.0, null, "0");
            } catch (BasicException expected) {
                failed = true;
            }
            assertTrue("Cantidad cero debe rechazarse", failed);

            assertEquals(1, dl.receiveOrderLine(line.getId(), 2.0, null, "0"));
            PurchaseOrder partial = dl.getPurchaseOrderById(order.getId());
            assertEquals(PurchaseOrderStatus.PARTIAL, partial.getStatus());
            assertEquals(2.0, partial.getLines().get(0).getReceived(), 0.0001);
            assertEquals(1, SQLiteTestSupport.queryInt(c,
                    "SELECT COUNT(*) FROM STOCKDIARY WHERE REASON = 1 AND PRODUCT = '" + PRODUCT_ID + "'"));
            assertEquals(2.0, Double.parseDouble(SQLiteTestSupport.queryString(c,
                    "SELECT SUM(UNITS) FROM STOCKCURRENT WHERE LOCATION = '0' AND PRODUCT = '" + PRODUCT_ID + "'")), 0.0001);
            assertEquals(4.0, Double.parseDouble(SQLiteTestSupport.queryString(c,
                    "SELECT PRICEBUY FROM PRODUCTS WHERE ID = '" + PRODUCT_ID + "'")), 0.0001);
            assertEquals("0", SQLiteTestSupport.queryString(c,
                    "SELECT APPUSER FROM STOCKDIARY WHERE PRODUCT = '" + PRODUCT_ID + "'"));

            int diaryBefore = SQLiteTestSupport.queryInt(c, "SELECT COUNT(*) FROM STOCKDIARY");
            double stockBefore = Double.parseDouble(SQLiteTestSupport.queryString(c,
                    "SELECT SUM(UNITS) FROM STOCKCURRENT WHERE PRODUCT = '" + PRODUCT_ID + "'"));
            boolean overReceive = false;
            try {
                dl.receiveOrderLine(line.getId(), 4.0, null, "0");
            } catch (BasicException expected) {
                overReceive = true;
            }
            assertTrue("No se puede recibir mas de lo pendiente", overReceive);
            PurchaseOrder afterFailed = dl.getPurchaseOrderById(order.getId());
            assertEquals(PurchaseOrderStatus.PARTIAL, afterFailed.getStatus());
            assertEquals(2.0, afterFailed.getLines().get(0).getReceived(), 0.0001);
            assertEquals(diaryBefore, SQLiteTestSupport.queryInt(c, "SELECT COUNT(*) FROM STOCKDIARY"));
            assertEquals(stockBefore, Double.parseDouble(SQLiteTestSupport.queryString(c,
                    "SELECT SUM(UNITS) FROM STOCKCURRENT WHERE PRODUCT = '" + PRODUCT_ID + "'")), 0.0001);

            assertEquals(1, dl.receiveOrderLine(line.getId(), 3.0, "0", "0", "Llegada final"));
            PurchaseOrder received = dl.getPurchaseOrderById(order.getId());
            assertEquals(PurchaseOrderStatus.RECEIVED, received.getStatus());
            assertEquals(5.0, received.getLines().get(0).getReceived(), 0.0001);
            assertEquals("Llegada final", received.getLines().get(0).getNotes());
            assertTrue(dl.listOpenPurchaseOrders().isEmpty());
            assertEquals(2, SQLiteTestSupport.queryInt(c,
                    "SELECT COUNT(*) FROM STOCKDIARY WHERE REASON = 1 AND PRODUCT = '" + PRODUCT_ID + "'"));
            assertEquals(5.0, Double.parseDouble(SQLiteTestSupport.queryString(c,
                    "SELECT SUM(UNITS) FROM STOCKCURRENT WHERE LOCATION = '0' AND PRODUCT = '" + PRODUCT_ID + "'")), 0.0001);

            boolean afterReceived = false;
            try {
                dl.receiveOrderLine(line.getId(), 1.0, null, "0");
            } catch (BasicException expected) {
                afterReceived = true;
            }
            assertTrue("Un pedido recibido no admite mas recepciones", afterReceived);
        } finally {
            session.close();
        }
    }

    @Test
    public void draftTransitionsAndRollbackOnInvalidLines() throws Exception {
        Session session = newSession();
        try {
            DataLogicPurchases dl = new DataLogicPurchases();
            dl.init(session);
            Connection c = session.getConnection();

            SupplierInfo supplier = new SupplierInfo();
            supplier.setName("Proveedor Rollback");
            dl.saveSupplier(supplier);

            PurchaseOrder bad = new PurchaseOrder();
            bad.setSupplierId(supplier.getId());
            PurchaseOrderLine duplicateA = new PurchaseOrderLine();
            duplicateA.setId("dup-line");
            duplicateA.setProductId(PRODUCT_ID);
            duplicateA.setUnits(1);
            duplicateA.setPrice(2);
            PurchaseOrderLine duplicateB = new PurchaseOrderLine();
            duplicateB.setId("dup-line");
            duplicateB.setProductId(PRODUCT_ID);
            duplicateB.setUnits(1);
            duplicateB.setPrice(2);
            bad.getLines().add(duplicateA);
            bad.getLines().add(duplicateB);
            boolean duplicateFailed = false;
            try {
                dl.savePurchaseOrder(bad);
            } catch (BasicException expected) {
                duplicateFailed = true;
            }
            assertTrue("El ID duplicado de linea debe fallar", duplicateFailed);
            assertEquals(0, SQLiteTestSupport.queryInt(c,
                    "SELECT COUNT(*) FROM PURCHASE_ORDERS WHERE ID = '" + bad.getId() + "'"));
            assertEquals(0, SQLiteTestSupport.queryInt(c,
                    "SELECT COUNT(*) FROM PURCHASE_ORDERLINES WHERE ORDER_ID = '" + bad.getId() + "'"));

            PurchaseOrder draft = new PurchaseOrder();
            draft.setSupplierId(supplier.getId());
            PurchaseOrderLine line = new PurchaseOrderLine();
            line.setProductId(PRODUCT_ID);
            line.setUnits(2);
            line.setPrice(3);
            draft.getLines().add(line);
            dl.savePurchaseOrder(draft);
            assertEquals(6.0, draft.getTotal(), 0.0001);
            assertTrue(PurchaseOrderStatus.isEditable(draft.getStatus()));

            assertEquals(1, dl.cancelPurchaseOrder(draft.getId()));
            PurchaseOrder cancelled = dl.getPurchaseOrderById(draft.getId());
            assertEquals(PurchaseOrderStatus.CANCELLED, cancelled.getStatus());
            assertFalse(PurchaseOrderStatus.isReceivable(cancelled.getStatus()));

            PurchaseOrder deletable = new PurchaseOrder();
            deletable.setSupplierId(supplier.getId());
            PurchaseOrderLine deleteLine = new PurchaseOrderLine();
            deleteLine.setProductId(PRODUCT_ID);
            deleteLine.setUnits(1);
            deleteLine.setPrice(1);
            deletable.getLines().add(deleteLine);
            dl.savePurchaseOrder(deletable);
            assertEquals(1, dl.deletePurchaseOrder(deletable.getId()));
            assertEquals(0, SQLiteTestSupport.queryInt(c,
                    "SELECT COUNT(*) FROM PURCHASE_ORDERLINES WHERE ORDER_ID = '" + deletable.getId() + "'"));

            PurchaseOrder missingSupplier = new PurchaseOrder();
            missingSupplier.setSupplierId("no-existe");
            boolean missingFailed = false;
            try {
                dl.savePurchaseOrder(missingSupplier);
            } catch (BasicException expected) {
                missingFailed = true;
            }
            assertTrue(missingFailed);

            List<PurchaseOrder> all = dl.listPurchaseOrders();
            assertFalse(all.isEmpty());
        } finally {
            session.close();
        }
    }

    @Test
    public void listPeopleVisible() throws Exception {
        Session session = newSession();
        try {
            DataLogicPurchases dl = new DataLogicPurchases();
            dl.init(session);
            List<PeopleInfo> people = dl.listPeople();
            assertFalse(people.isEmpty());
            boolean administrator = false;
            for (PeopleInfo person : people) {
                assertTrue(person.isVisible());
                if ("Administrator".equals(person.getName())) {
                    administrator = true;
                }
            }
            assertTrue(administrator);
        } finally {
            session.close();
        }
    }

    private static Session newSession() throws Exception {
        Class.forName("org.sqlite.JDBC");
        Session session = new Session("jdbc:sqlite::memory:", "", "");
        SQLiteTestSupport.executeResource(session,
                "/com/openbravo/pos/scripts/SQLite-create.sql", "test");
        return session;
    }
}
