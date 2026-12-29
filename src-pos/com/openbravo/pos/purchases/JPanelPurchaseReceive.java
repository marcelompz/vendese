package com.openbravo.pos.purchases;

import com.openbravo.basic.BasicException;
import com.openbravo.pos.forms.AppLocal;
import com.openbravo.pos.forms.AppView;
import com.openbravo.pos.forms.JPanelView;
import com.openbravo.pos.inventory.LocationInfo;
import com.openbravo.pos.ticket.ProductInfoExt;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JComponent;
import javax.swing.JTable;
import javax.swing.table.DefaultTableModel;

/**
 * Recepcion de mercancia en pedidos confirmados (ORDERED / PARTIAL).
 */
public class JPanelPurchaseReceive extends JPanel implements JPanelView {
    private final AppView m_App;
    private final DataLogicPurchases dl;
    private final DefaultTableModel model = new DefaultTableModel(new String[]{
        AppLocal.getIntString("purchases.receive.col.line"),
        AppLocal.getIntString("purchases.receive.col.product"),
        AppLocal.getIntString("purchases.receive.col.ordered"),
        AppLocal.getIntString("purchases.receive.col.received"),
        AppLocal.getIntString("purchases.receive.col.pending"),
        AppLocal.getIntString("purchases.receive.col.toReceive"),
        AppLocal.getIntString("purchases.receive.col.notes")
    }, 0) {
        @Override
        public boolean isCellEditable(int row, int column) {
            return column == 5 || column == 6;
        }
    };
    private final JTable table = new JTable(model);
    private final JComboBox<String> cboOrders = new JComboBox<String>();
    private final JComboBox<String> cboLocation = new JComboBox<String>();
    private final JComboBox<String> cboPerson = new JComboBox<String>();
    private final JLabel lblInfo = new JLabel();
    private final List<String> orderIds = new ArrayList<String>();
    private final List<PurchaseOrder> orders = new ArrayList<PurchaseOrder>();
    private final List<LocationInfo> locations = new ArrayList<LocationInfo>();
    private final List<PeopleInfo> people = new ArrayList<PeopleInfo>();
    private final List<SupplierInfo> suppliers = new ArrayList<SupplierInfo>();
    private final Map<String, String> supplierNames = new HashMap<String, String>();
    private final Map<String, String> productNames = new HashMap<String, String>();
    private String[] locationIds = new String[1];
    private String[] personIds = new String[1];
    private final SimpleDateFormat dateFormat = new SimpleDateFormat("yyyy-MM-dd");
    private PurchaseOrder current;

    public JPanelPurchaseReceive(AppView app) {
        m_App = app;
        dl = (DataLogicPurchases) app.getBean("com.openbravo.pos.purchases.DataLogicPurchases");
        setLayout(new BorderLayout());

        JPanel toolbar = new JPanel(new FlowLayout(FlowLayout.LEFT));
        JButton refresh = new JButton(AppLocal.getIntString("purchases.receive.refresh"));
        refresh.addActionListener(new ActionListener() {
            public void actionPerformed(ActionEvent e) { refreshOrders(); }
        });
        toolbar.add(refresh);

        JPanel top = new JPanel(new BorderLayout());
        top.add(toolbar, BorderLayout.NORTH);
        lblInfo.setText(AppLocal.getIntString("purchases.receive.info.empty"));
        top.add(lblInfo, BorderLayout.SOUTH);
        add(top, BorderLayout.NORTH);

        table.setSelectionMode(javax.swing.ListSelectionModel.MULTIPLE_INTERVAL_SELECTION);
        table.setAutoCreateRowSorter(false);
        table.getTableHeader().setReorderingAllowed(false);
        add(new JScrollPane(table), BorderLayout.CENTER);

        JPanel south = new JPanel(new GridLayout(0, 2, 4, 4));
        cboLocation.addItem(AppLocal.getIntString("purchases.receive.location.all"));
        cboPerson.addItem(AppLocal.getIntString("purchases.receive.person.all"));
        south.add(new JLabel(AppLocal.getIntString("purchases.receive.field.location")));
        south.add(cboLocation);
        south.add(new JLabel(AppLocal.getIntString("purchases.receive.field.person")));
        south.add(cboPerson);

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.LEFT));
        JButton receive = new JButton(AppLocal.getIntString("purchases.receive.receive"));
        receive.addActionListener(new ActionListener() {
            public void actionPerformed(ActionEvent e) { receive(false); }
        });
        JButton receiveAll = new JButton(AppLocal.getIntString("purchases.receive.receiveAll"));
        receiveAll.addActionListener(new ActionListener() {
            public void actionPerformed(ActionEvent e) { receive(true); }
        });
        buttons.add(receive);
        buttons.add(receiveAll);
        south.add(buttons);
        add(south, BorderLayout.SOUTH);

        refreshOrders();
    }

    private void refreshOrders() {
        try {
            suppliers.clear();
            suppliers.addAll(dl.listSuppliers());
            supplierNames.clear();
            for (SupplierInfo supplier : suppliers) {
                supplierNames.put(supplier.getId(), supplier.getName());
            }
            productsForNames();

            orders.clear();
            orders.addAll(dl.listOpenPurchaseOrders());
            cboOrders.removeAllItems();
            orderIds.clear();
            for (PurchaseOrder order : orders) {
                double pending = 0.0;
                for (PurchaseOrderLine line : order.getLines()) {
                    pending += line.getPending();
                }
                cboOrders.addItem(formatDate(order.getDate()) + " - " + supplierName(order.getSupplierId())
                    + " - " + AppLocal.getIntString(PurchaseOrderStatus.labelKey(order.getStatus()))
                    + " (" + formatNumber(pending) + ")");
                orderIds.add(order.getId());
            }

            locationIds = new String[] {null};
            cboLocation.removeAllItems();
            cboLocation.addItem(AppLocal.getIntString("purchases.receive.location.all"));
            for (LocationInfo loc : locations) {
                cboLocation.addItem(loc.getName());
                locationIds = append(locationIds, loc.getID());
            }
            personIds = new String[] {null};
            cboPerson.removeAllItems();
            cboPerson.addItem(AppLocal.getIntString("purchases.receive.person.all"));
            for (PeopleInfo person : people) {
                cboPerson.addItem(person.getName());
                personIds = append(personIds, person.getId());
            }
            loadCurrent();
        } catch (Exception ex) {
            showError(ex);
        }
    }

    private static String[] append(String[] ids, String id) {
        String[] result = new String[ids.length + 1];
        System.arraycopy(ids, 0, result, 0, ids.length);
        result[ids.length] = id;
        return result;
    }

    private void loadCurrent() {
        try {
            model.setRowCount(0);
            int index = cboOrders.getSelectedIndex();
            if (index < 0 || index >= orderIds.size()) {
                current = null;
                lblInfo.setText(AppLocal.getIntString("purchases.receive.info.empty"));
                return;
            }
            current = dl.getPurchaseOrderById(orderIds.get(index));
            if (current == null) {
                model.setRowCount(0);
                lblInfo.setText(AppLocal.getIntString("purchases.receive.info.empty"));
                return;
            }
            for (PurchaseOrderLine line : current.getLines()) {
                model.addRow(new Object[]{
                    String.valueOf(line.getLine()),
                    productNames.getOrDefault(line.getProductId(), line.getProductId()),
                    formatNumber(line.getUnits()),
                    formatNumber(line.getReceived()),
                    formatNumber(line.getPending()),
                    0.0,
                    line.getNotes() == null ? "" : line.getNotes()
                });
            }
            selectLocation(current.getLocationId());
            selectPerson(current.getPersonId());
            lblInfo.setText(formatDate(current.getDate()) + " - " + supplierName(current.getSupplierId())
                + " - " + AppLocal.getIntString(PurchaseOrderStatus.labelKey(current.getStatus()))
                + " - " + AppLocal.getIntString("purchases.receive.field.location") + ": "
                + (current.getLocationId() == null ? "-" : locationName(current.getLocationId()))
                + " - " + AppLocal.getIntString("purchases.receive.field.person") + ": "
                + (current.getPersonId() == null ? "-" : personName(current.getPersonId())));
        } catch (Exception ex) {
            showError(ex);
        }
    }

    private void productsForNames() throws BasicException {
        productNames.clear();
        for (ProductInfoExt product : dl.listProductsForPurchase()) {
            String reference = product.getReference() == null ? "" : product.getReference();
            String name = product.getName() == null ? "" : product.getName();
            productNames.put(product.getID(), reference + " - " + name);
        }
        locations.clear();
        locations.addAll(dl.listLocations());
        people.clear();
        people.addAll(dl.listPeople());
    }

    private void receive(boolean allPending) {
        if (current == null) {
            JOptionPane.showMessageDialog(this, AppLocal.getIntString("purchases.receive.message.order"));
            return;
        }
        String locationId = selectedId(cboLocation, locationIds);
        String personId = selectedId(cboPerson, personIds);
        if (locationId == null) {
            JOptionPane.showMessageDialog(this, AppLocal.getIntString("purchases.receive.message.location"));
            return;
        }
        if (personId == null) {
            JOptionPane.showMessageDialog(this, AppLocal.getIntString("purchases.receive.message.person"));
            return;
        }
        List<Integer> rows = new ArrayList<Integer>();
        if (allPending) {
            for (int row = 0; row < model.getRowCount(); row++) {
                double pending = ((Number) model.getValueAt(row, 4)).doubleValue();
                if (pending > 0) {
                    rows.add(row);
                }
            }
        } else {
            for (int row : table.getSelectedRows()) {
                rows.add(table.convertRowIndexToModel(row));
            }
        }
        if (rows.isEmpty()) {
            JOptionPane.showMessageDialog(this, AppLocal.getIntString("purchases.receive.message.nothing"));
            return;
        }
        int received = 0;
        StringBuilder errors = new StringBuilder();
        for (int row : rows) {
            String lineId = current.getLines().get(row).getId();
            double units;
            String notes = null;
            if (allPending) {
                units = ((Number) model.getValueAt(row, 4)).doubleValue();
            } else {
                Object value = model.getValueAt(row, 5);
                try {
                    units = Double.parseDouble(value == null ? "0" : value.toString().trim().replace(",", "."));
                } catch (Exception ex) {
                    errors.append(AppLocal.getIntString("purchases.receive.error.quantity")).append('\n');
                    continue;
                }
                notes = (String) model.getValueAt(row, 6);
            }
            if (units <= 0) {
                continue;
            }
            try {
                dl.receiveOrderLine(lineId, units, locationId, personId, notes);
                received++;
            } catch (Exception ex) {
                errors.append(ex.getMessage() == null ? ex.toString() : ex.getMessage()).append('\n');
                break;
            }
        }
        refreshOrders();
        if (errors.length() == 0) {
            JOptionPane.showMessageDialog(this,
                AppLocal.getIntString("purchases.receive.message.done", received));
        } else {
            JOptionPane.showMessageDialog(this, errors.toString(),
                AppLocal.getIntString("purchases.receive.title"), JOptionPane.ERROR_MESSAGE);
        }
    }

    private String selectedId(JComboBox<String> combo, String[] ids) {
        int index = combo.getSelectedIndex();
        return index <= 0 ? null : ids[index];
    }

    private void selectLocation(String id) {
        if (id == null) {
            return;
        }
        for (int i = 0; i < cboLocation.getItemCount(); i++) {
            if (i < locationIds.length && id.equals(locationIds[i])) {
                cboLocation.setSelectedIndex(i);
                return;
            }
        }
    }

    private void selectPerson(String id) {
        if (id == null) {
            return;
        }
        for (int i = 0; i < cboPerson.getItemCount(); i++) {
            if (i < personIds.length && id.equals(personIds[i])) {
                cboPerson.setSelectedIndex(i);
                return;
            }
        }
    }

    private String supplierName(String id) {
        return supplierNames.getOrDefault(id, id);
    }

    private String locationName(String id) {
        for (LocationInfo loc : locations) {
            if (loc.getID().equals(id)) {
                return loc.getName();
            }
        }
        return id;
    }

    private String personName(String id) {
        for (PeopleInfo person : people) {
            if (person.getId().equals(id)) {
                return person.getName();
            }
        }
        return id;
    }

    private String formatDate(Date date) {
        return date == null ? "" : dateFormat.format(date);
    }

    private String formatNumber(double value) {
        return String.valueOf(Math.round(value * 100.0) / 100.0);
    }

    private void showError(Exception ex) {
        String message = ex.getMessage() == null ? ex.toString() : ex.getMessage();
        JOptionPane.showMessageDialog(this, message, AppLocal.getIntString("purchases.error"), JOptionPane.ERROR_MESSAGE);
    }

    @Override
    public String getTitle() {
        return AppLocal.getIntString("purchases.receive.title");
    }

    @Override
    public void activate() throws BasicException {
        refreshOrders();
    }

    @Override
    public boolean deactivate() {
        return true;
    }

    @Override
    public JComponent getComponent() {
        return this;
    }
}