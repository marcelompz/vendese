package com.openbravo.pos.purchases;

import com.openbravo.pos.forms.AppView;
import com.openbravo.pos.forms.JPanelView;
import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.util.List;

public class JPanelProductSupplier extends JPanel implements JPanelView {
    private final AppView m_App;
    private final DataLogicPurchases dl;
    private final DefaultTableModel model = new DefaultTableModel(new String[]{"ID","Producto","Proveedor","Código prov.","Precio compra","Preferido"},0);
    private JTable table;
    private JTextField productField;
    private JTextField supplierField;

    public JPanelProductSupplier(AppView app) {
        m_App = app;
        dl = (DataLogicPurchases) app.getBean("com.openbravo.pos.purchases.DataLogicPurchases");
        setLayout(new BorderLayout());
        JPanel top = new JPanel();
        top.add(new JLabel("Producto ID:"));
        productField = new JTextField(15);
        top.add(productField);
        top.add(new JLabel("Proveedor ID:"));
        supplierField = new JTextField(15);
        top.add(supplierField);
        JButton add = new JButton("Asociar");
        add.addActionListener(new java.awt.event.ActionListener() { public void actionPerformed(ActionEvent e) { doAdd(e); } });
        top.add(add);
        add(top, BorderLayout.NORTH);
        table = new JTable(model);
        add(new JScrollPane(table), BorderLayout.CENTER);
        JPanel south = new JPanel();
        JButton delete = new JButton("Eliminar asociación");
        delete.addActionListener(new java.awt.event.ActionListener() { public void actionPerformed(ActionEvent e) { doDelete(e); } });
        south.add(delete);
        JButton refresh = new JButton("Actualizar");
        refresh.addActionListener(new java.awt.event.ActionListener() { public void actionPerformed(ActionEvent e) { doRefresh(e); } });
        south.add(refresh);
        add(south, BorderLayout.SOUTH);
        refresh();
    }

    private void doAdd(ActionEvent e) {
        String pid = productField.getText().trim();
        String sid = supplierField.getText().trim();
        if (pid.isEmpty() || sid.isEmpty()) { JOptionPane.showMessageDialog(this, "Ingrese producto y proveedor"); return; }
        try {
            ProductSupplierInfo psi = new ProductSupplierInfo();
            psi.setProductId(pid);
            psi.setSupplierId(sid);
            String code = JOptionPane.showInputDialog(this, "Código del proveedor:");
            if (code != null) psi.setSupplierCode(code.trim());
            String price = JOptionPane.showInputDialog(this, "Precio de compra:");
            if (price != null) psi.setPriceBuy(Double.parseDouble(price.trim()));
            String min = JOptionPane.showInputDialog(this, "Pedido mínimo:");
            if (min != null) psi.setMinOrder(Double.parseDouble(min.trim()));
            String lead = JOptionPane.showInputDialog(this, "Días de entrega:");
            if (lead != null) psi.setLeadDays(Integer.parseInt(lead.trim()));
            int pref = JOptionPane.showConfirmDialog(this, "¿Proveedor preferido?", "Preferido", JOptionPane.YES_NO_OPTION);
            psi.setPreferred(pref == JOptionPane.YES_OPTION);
            dl.saveProductSupplier(psi);
            refresh();
        } catch (Exception ex) { JOptionPane.showMessageDialog(this, ex.getMessage()); }
    }

    private void doDelete(ActionEvent e) {
        int row = table.getSelectedRow();
        if (row < 0) { JOptionPane.showMessageDialog(this, "Seleccione una asociación"); return; }
        String id = model.getValueAt(row, 0).toString();
        if (JOptionPane.showConfirmDialog(this, "¿Eliminar asociación?", "Eliminar", JOptionPane.YES_NO_OPTION) == JOptionPane.YES_OPTION) {
            try { dl.deleteProductSupplier(id); refresh(); } catch (Exception ex) { JOptionPane.showMessageDialog(this, ex.getMessage()); }
        }
    }

    private void doRefresh(ActionEvent e) { refresh(); }

    private void refresh() {
        model.setRowCount(0);
        try {
            List<ProductSupplierInfo> list = dl.listProductSuppliers();
            for (ProductSupplierInfo psi : list) {
                model.addRow(new Object[]{psi.getId(), psi.getProductId(), psi.getSupplierId(), psi.getSupplierCode(), psi.getPriceBuy(), psi.isPreferred()});
            }
        } catch (Exception ex) { JOptionPane.showMessageDialog(this, ex.getMessage()); }
    }

    @Override public String getTitle(){ return "Producto-Proveedor"; }
    @Override public void activate() throws com.openbravo.basic.BasicException { refresh(); }
    @Override public boolean deactivate(){ return true; }
    @Override public JComponent getComponent(){ return this; }
}
