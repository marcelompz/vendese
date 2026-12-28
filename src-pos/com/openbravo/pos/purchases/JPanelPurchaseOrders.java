package com.openbravo.pos.purchases;

import com.openbravo.pos.forms.AppView;
import com.openbravo.pos.forms.JPanelView;
import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.util.List;
import java.util.UUID;

public class JPanelPurchaseOrders extends JPanel implements JPanelView {
    private final AppView m_App;
    private final DataLogicPurchases dl;
    private final DefaultTableModel model = new DefaultTableModel(new String[]{"ID","Proveedor","Estado","Total","Fecha"},0);
    private JTable table;

    public JPanelPurchaseOrders(AppView app) {
        m_App = app;
        dl = (DataLogicPurchases) app.getBean("com.openbravo.pos.purchases.DataLogicPurchases");
        setLayout(new BorderLayout());
        table = new JTable(model);
        add(new JScrollPane(table), BorderLayout.CENTER);
        JPanel south = new JPanel();
        JButton add = new JButton("Nuevo pedido");
        add.addActionListener(new java.awt.event.ActionListener() { public void actionPerformed(ActionEvent e) { doAdd(e); } });
        south.add(add);
        JButton confirm = new JButton("Confirmar");
        confirm.addActionListener(new java.awt.event.ActionListener() { public void actionPerformed(ActionEvent e) { doConfirm(e); } });
        south.add(confirm);
        JButton delete = new JButton("Eliminar");
        delete.addActionListener(new java.awt.event.ActionListener() { public void actionPerformed(ActionEvent e) { doDelete(e); } });
        south.add(delete);
        add(south, BorderLayout.SOUTH);
        refresh();
    }

    private void doAdd(ActionEvent e) {
        try {
            java.util.List<SupplierInfo> suppliers = dl.listActiveSuppliers();
            if (suppliers.isEmpty()) { JOptionPane.showMessageDialog(this, "No hay proveedores activos"); return; }
            JComboBox<SupplierInfo> combo = new JComboBox<>(suppliers.toArray(new SupplierInfo[0]));
            if (JOptionPane.showConfirmDialog(this, combo, "Seleccionar proveedor", JOptionPane.OK_CANCEL_OPTION) != JOptionPane.OK_OPTION) return;
            SupplierInfo si = (SupplierInfo) combo.getSelectedItem();
            if (si == null) return;
            PurchaseOrder order = new PurchaseOrder();
            order.setSupplierId(si.getId());
            order.setLocationId("0");
            order.setPersonId("0");
            order.setNotes("");
            // add a line via product id input
            String productId = JOptionPane.showInputDialog(this, "ID producto (ej. xxx999):");
            if (productId == null || productId.trim().isEmpty()) return;
            PurchaseOrderLine line = new PurchaseOrderLine();
            line.setProductId(productId.trim());
            String unitsStr = JOptionPane.showInputDialog(this, "Cantidad:");
            if (unitsStr == null) return;
            line.setUnits(Double.parseDouble(unitsStr.trim()));
            String priceStr = JOptionPane.showInputDialog(this, "Precio de compra:");
            if (priceStr == null) return;
            line.setPrice(Double.parseDouble(priceStr.trim()));
            order.getLines().add(line);
            dl.savePurchaseOrder(order);
            refresh();
        } catch (Exception ex) { JOptionPane.showMessageDialog(this, ex.getMessage()); }
    }

    private void doConfirm(ActionEvent e) {
        int row = table.getSelectedRow();
        if (row < 0) { JOptionPane.showMessageDialog(this, "Seleccione un pedido"); return; }
        String id = model.getValueAt(row, 0).toString();
        try {
            dl.confirmPurchaseOrder(id);
            refresh();
        } catch (Exception ex) { JOptionPane.showMessageDialog(this, ex.getMessage()); }
    }

    private void doDelete(ActionEvent e) {
        int row = table.getSelectedRow();
        if (row < 0) { JOptionPane.showMessageDialog(this, "Seleccione un pedido"); return; }
        String id = model.getValueAt(row, 0).toString();
        if (JOptionPane.showConfirmDialog(this, "¿Eliminar pedido?", "Eliminar", JOptionPane.YES_NO_OPTION) == JOptionPane.YES_OPTION) {
            try { dl.deletePurchaseOrder(id); refresh(); } catch (Exception ex) { JOptionPane.showMessageDialog(this, ex.getMessage()); }
        }
    }

    private void refresh() {
        model.setRowCount(0);
        try {
            List<PurchaseOrder> list = dl.listPurchaseOrders();
            for (PurchaseOrder o : list) model.addRow(new Object[]{o.getId(), o.getSupplierId(), o.getStatus(), o.getTotal(), o.getDate()});
        } catch (Exception ex) { JOptionPane.showMessageDialog(this, ex.getMessage()); }
    }

    @Override public String getTitle(){ return "Pedidos de compra"; }
    @Override public void activate() throws com.openbravo.basic.BasicException { refresh(); }
    @Override public boolean deactivate(){ return true; }
    @Override public JComponent getComponent(){ return this; }
}
