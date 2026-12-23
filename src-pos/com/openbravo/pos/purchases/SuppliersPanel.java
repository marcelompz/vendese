package com.openbravo.pos.purchases;

import com.openbravo.pos.forms.AppView;
import com.openbravo.pos.forms.JPanelView;
import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.util.List;

public class SuppliersPanel extends JPanel implements JPanelView {
    private final AppView m_App;
    private final DataLogicPurchases dl;
    private final DefaultTableModel model = new DefaultTableModel(new String[]{"ID","Nombre","NIF","Teléfono","Email"},0);
    private JTable table;

    public SuppliersPanel(AppView app) {
        m_App = app;
        dl = (DataLogicPurchases) app.getBean("com.openbravo.pos.purchases.DataLogicPurchases");
        setLayout(new BorderLayout());
        table = new JTable(model);
        add(new JScrollPane(table), BorderLayout.CENTER);
        JPanel south = new JPanel();
        JButton add = new JButton("Nuevo proveedor");
        add.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(ActionEvent e) { doAdd(e); }
        });
        south.add(add);
        JButton edit = new JButton("Editar");
        edit.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(ActionEvent e) { doEdit(e); }
        });
        south.add(edit);
        JButton delete = new JButton("Eliminar");
        delete.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(ActionEvent e) { doDelete(e); }
        });
        south.add(delete);
        add(south, BorderLayout.SOUTH);
        refresh();
    }

    private void doAdd(ActionEvent e) {
        String name = JOptionPane.showInputDialog(SuppliersPanel.this,"Nombre:");
        if (name==null||name.trim().isEmpty()) return;
        SupplierInfo si = new SupplierInfo();
        si.setName(name.trim());
        si.setVisible(true);
        try { dl.saveSupplier(si); refresh(); } catch (Exception ex){ JOptionPane.showMessageDialog(SuppliersPanel.this, ex.getMessage()); }
    }

    private void doEdit(ActionEvent e) {
        int row = table.getSelectedRow();
        if (row < 0) { JOptionPane.showMessageDialog(this, "Seleccione un proveedor"); return; }
        String id = model.getValueAt(row, 0).toString();
        SupplierInfo si;
        try {
            si = dl.getSupplierById(id);
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(SuppliersPanel.this, ex.getMessage());
            return;
        }
        if (si == null) { JOptionPane.showMessageDialog(this, "Proveedor no encontrado"); return; }

        JTextField nameField = new JTextField(si.getName());
        JTextField taxField = new JTextField(si.getTaxId());
        JTextField phoneField = new JTextField(si.getPhone());
        JTextField emailField = new JTextField(si.getEmail());
        JCheckBox visible = new JCheckBox("Visible", si.isVisible());

        JPanel panel = new JPanel(new GridLayout(0,2));
        panel.add(new JLabel("Nombre:")); panel.add(nameField);
        panel.add(new JLabel("NIF:")); panel.add(taxField);
        panel.add(new JLabel("Teléfono:")); panel.add(phoneField);
        panel.add(new JLabel("Email:")); panel.add(emailField);
        panel.add(new JLabel("")); panel.add(visible);

        if (JOptionPane.showConfirmDialog(this, panel, "Editar proveedor", JOptionPane.OK_CANCEL_OPTION) == JOptionPane.OK_OPTION) {
            si.setName(nameField.getText().trim());
            si.setTaxId(taxField.getText().trim());
            si.setPhone(phoneField.getText().trim());
            si.setEmail(emailField.getText().trim());
            si.setVisible(visible.isSelected());
            try { dl.updateSupplier(si); refresh(); } catch (Exception ex){ JOptionPane.showMessageDialog(SuppliersPanel.this, ex.getMessage()); }
        }
    }

    private void doDelete(ActionEvent e) {
        int row = table.getSelectedRow();
        if (row < 0) { JOptionPane.showMessageDialog(this, "Seleccione un proveedor"); return; }
        String id = model.getValueAt(row, 0).toString();
        String name = model.getValueAt(row, 1) == null ? "" : model.getValueAt(row, 1).toString();
        if (JOptionPane.showConfirmDialog(this, "¿Eliminar al proveedor \"" + name + "\"?", "Eliminar proveedor", JOptionPane.YES_NO_OPTION) == JOptionPane.YES_OPTION) {
            try { dl.deleteSupplier(id); refresh(); } catch (Exception ex){ JOptionPane.showMessageDialog(SuppliersPanel.this, ex.getMessage()); }
        }
    }

    private void refresh() {
        model.setRowCount(0);
        try {
            List<SupplierInfo> list = dl.listSuppliers();
            for (SupplierInfo s : list) model.addRow(new Object[]{s.getId(),s.getName(),s.getTaxId(),s.getPhone(),s.getEmail()});
        } catch (Exception ex){ JOptionPane.showMessageDialog(this, ex.getMessage()); }
    }

    @Override public String getTitle(){ return "Proveedores"; }
    @Override public void activate() throws com.openbravo.basic.BasicException { refresh(); }
    @Override public boolean deactivate(){ return true; }
    @Override public JComponent getComponent(){ return this; }
}
