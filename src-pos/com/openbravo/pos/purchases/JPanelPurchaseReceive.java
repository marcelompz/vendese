package com.openbravo.pos.purchases;

import com.openbravo.pos.forms.AppView;
import com.openbravo.pos.forms.JPanelView;
import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.util.List;

public class JPanelPurchaseReceive extends JPanel implements JPanelView {
    private final AppView m_App;
    private final DataLogicPurchases dl;
    private final DefaultTableModel model = new DefaultTableModel(new String[]{"Linea","Producto","Pedido","Recibido","Cantidad"},0);
    private JTable table;
    private JTextField orderField;
    private PurchaseOrder currentOrder;

    public JPanelPurchaseReceive(AppView app) {
        m_App = app;
        dl = (DataLogicPurchases) app.getBean("com.openbravo.pos.purchases.DataLogicPurchases");
        setLayout(new BorderLayout());
        JPanel top = new JPanel();
        top.add(new JLabel("ID Pedido:"));
        orderField = new JTextField(20);
        top.add(orderField);
        JButton load = new JButton("Cargar");
        load.addActionListener(new java.awt.event.ActionListener() { public void actionPerformed(ActionEvent e) { doLoad(e); } });
        top.add(load);
        add(top, BorderLayout.NORTH);
        table = new JTable(model);
        add(new JScrollPane(table), BorderLayout.CENTER);
        JPanel south = new JPanel();
        JButton receive = new JButton("Recepcionar");
        receive.addActionListener(new java.awt.event.ActionListener() { public void actionPerformed(ActionEvent e) { doReceive(e); } });
        south.add(receive);
        add(south, BorderLayout.SOUTH);
    }

    private void doLoad(ActionEvent e) {
        String id = orderField.getText().trim();
        if (id.isEmpty()) { JOptionPane.showMessageDialog(this, "Ingrese ID de pedido"); return; }
        try {
            currentOrder = dl.getPurchaseOrderById(id);
            if (currentOrder == null) { JOptionPane.showMessageDialog(this, "Pedido no encontrado"); return; }
            model.setRowCount(0);
            for (PurchaseOrderLine l : currentOrder.getLines()) {
                model.addRow(new Object[]{l.getId(), l.getProductId(), l.getUnits(), l.getReceived(), 0.0});
            }
        } catch (Exception ex) { JOptionPane.showMessageDialog(this, ex.getMessage()); }
    }

    private void doReceive(ActionEvent e) {
        if (currentOrder == null) { JOptionPane.showMessageDialog(this, "Cargue un pedido primero"); return; }
        int row = table.getSelectedRow();
        if (row < 0) { JOptionPane.showMessageDialog(this, "Seleccione una linea"); return; }
        String lineId = model.getValueAt(row, 0).toString();
        String unitsStr = JOptionPane.showInputDialog(this, "Unidades a recibir:");
        if (unitsStr == null) return;
        try {
            double units = Double.parseDouble(unitsStr.trim());
            dl.receiveOrderLine(lineId, units, null, "0");
            doLoad(null);
        } catch (Exception ex) { JOptionPane.showMessageDialog(this, ex.getMessage()); }
    }

    @Override public String getTitle(){ return "Recepcionar pedidos"; }
    @Override public void activate() throws com.openbravo.basic.BasicException { }
    @Override public boolean deactivate(){ return true; }
    @Override public JComponent getComponent(){ return this; }
}
