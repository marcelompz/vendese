package com.openbravo.pos.purchases;

import com.openbravo.basic.BasicException;
import com.openbravo.pos.forms.AppLocal;
import com.openbravo.pos.forms.AppView;
import com.openbravo.pos.forms.JPanelView;
import com.openbravo.pos.inventory.LocationInfo;
import com.openbravo.pos.ticket.ProductInfoExt;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.awt.Window;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JDialog;
import java.awt.Dialog.ModalityType;
import javax.swing.JFrame;
import javax.swing.SwingUtilities;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JComponent;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.table.DefaultTableModel;

/**
 * Listado de pedidos de compra con editor de cabecera y lineas.
 */
public class JPanelPurchaseOrders extends JPanel implements JPanelView {
    private final AppView m_App;
    private final DataLogicPurchases dl;
    private final DefaultTableModel model = new DefaultTableModel(new String[]{
        AppLocal.getIntString("purchases.orders.col.date"),
        AppLocal.getIntString("purchases.orders.col.supplier"),
        AppLocal.getIntString("purchases.orders.col.status"),
        AppLocal.getIntString("purchases.orders.col.total"),
        AppLocal.getIntString("purchases.orders.col.received"),
        AppLocal.getIntString("purchases.orders.col.pending"),
        AppLocal.getIntString("purchases.orders.col.notes")
    }, 0);
    private final JTable table = new JTable(model);
    private final List<String> orderIds = new ArrayList<String>();
    private final Map<String, String> supplierNames = new HashMap<String, String>();
    private final Map<String, String> productNames = new HashMap<String, String>();
    private final List<SupplierInfo> suppliers = new ArrayList<SupplierInfo>();
    private final List<ProductInfoExt> products = new ArrayList<ProductInfoExt>();
    private final List<LocationInfo> locations = new ArrayList<LocationInfo>();
    private final List<PeopleInfo> people = new ArrayList<PeopleInfo>();
    private final SimpleDateFormat dateFormat = new SimpleDateFormat("yyyy-MM-dd");

    public JPanelPurchaseOrders(AppView app) {
        m_App = app;
        dl = (DataLogicPurchases) app.getBean("com.openbravo.pos.purchases.DataLogicPurchases");
        setLayout(new BorderLayout());

        JPanel toolbar = new JPanel(new FlowLayout(FlowLayout.LEFT));
        JButton newOrder = new JButton(AppLocal.getIntString("purchases.orders.new"));
        newOrder.addActionListener(new ActionListener() {
            public void actionPerformed(ActionEvent e) { doNew(); }
        });
        JButton open = new JButton(AppLocal.getIntString("purchases.orders.open"));
        open.addActionListener(new ActionListener() {
            public void actionPerformed(ActionEvent e) { doOpen(); }
        });
        JButton confirm = new JButton(AppLocal.getIntString("purchases.orders.confirm"));
        confirm.addActionListener(new ActionListener() {
            public void actionPerformed(ActionEvent e) { doConfirm(); }
        });
        JButton cancel = new JButton(AppLocal.getIntString("purchases.orders.cancel"));
        cancel.addActionListener(new ActionListener() {
            public void actionPerformed(ActionEvent e) { doCancel(); }
        });
        JButton delete = new JButton(AppLocal.getIntString("purchases.orders.delete"));
        delete.addActionListener(new ActionListener() {
            public void actionPerformed(ActionEvent e) { doDelete(); }
        });
        JButton refresh = new JButton(AppLocal.getIntString("purchases.orders.refresh"));
        refresh.addActionListener(new ActionListener() {
            public void actionPerformed(ActionEvent e) { refresh(); }
        });
        toolbar.add(newOrder);
        toolbar.add(open);
        toolbar.add(confirm);
        toolbar.add(cancel);
        toolbar.add(delete);
        toolbar.add(refresh);
        add(toolbar, BorderLayout.NORTH);

        table.setSelectionMode(javax.swing.ListSelectionModel.SINGLE_SELECTION);
        table.getTableHeader().setReorderingAllowed(false);
        add(new JScrollPane(table), BorderLayout.CENTER);

        refresh();
    }

    private void doNew() {
        OrderEditor editor = new OrderEditor(this, null);
        editor.setVisible(true);
        refresh();
    }

    private void doOpen() {
        int row = table.getSelectedRow();
        if (row < 0) {
            JOptionPane.showMessageDialog(this, AppLocal.getIntString("purchases.orders.message.select"));
            return;
        }
        String id = orderIds.get(row);
        try {
            PurchaseOrder order = dl.getPurchaseOrderById(id);
            if (order == null) {
                JOptionPane.showMessageDialog(this, AppLocal.getIntString("purchases.orders.message.notfound"));
                return;
            }
            new OrderEditor(this, order).setVisible(true);
            refresh();
        } catch (Exception ex) {
            showError(ex);
        }
    }

    private void doConfirm() {
        String id = selectedOrderId();
        if (id == null) {
            return;
        }
        try {
            dl.confirmPurchaseOrder(id);
            refresh();
        } catch (Exception ex) {
            showError(ex);
        }
    }

    private void doCancel() {
        String id = selectedOrderId();
        if (id == null) {
            return;
        }
        try {
            dl.cancelPurchaseOrder(id);
            refresh();
        } catch (Exception ex) {
            showError(ex);
        }
    }

    private void doDelete() {
        String id = selectedOrderId();
        if (id == null) {
            return;
        }
        if (JOptionPane.showConfirmDialog(this,
                AppLocal.getIntString("purchases.orders.message.deleteConfirm"),
                AppLocal.getIntString("purchases.orders.delete"), JOptionPane.YES_NO_OPTION) != JOptionPane.YES_OPTION) {
            return;
        }
        try {
            dl.deletePurchaseOrder(id);
            refresh();
        } catch (Exception ex) {
            showError(ex);
        }
    }

    private String selectedOrderId() {
        int row = table.getSelectedRow();
        if (row < 0) {
            JOptionPane.showMessageDialog(this, AppLocal.getIntString("purchases.orders.message.select"));
            return null;
        }
        return orderIds.get(row);
    }

    private void refresh() {
        try {
            suppliers.clear();
            suppliers.addAll(dl.listSuppliers());
            supplierNames.clear();
            for (SupplierInfo si : suppliers) {
                supplierNames.put(si.getId(), si.getName());
            }
            products.clear();
            products.addAll(dl.listProductsForPurchase());
            productNames.clear();
            for (ProductInfoExt p : products) {
                productNames.put(p.getID(), formatProduct(p));
            }
            locations.clear();
            locations.addAll(dl.listLocations());
            people.clear();
            people.addAll(dl.listPeople());

            model.setRowCount(0);
            orderIds.clear();
            for (PurchaseOrder order : dl.listPurchaseOrders()) {
                double received = 0.0;
                double pending = 0.0;
                for (PurchaseOrderLine line : order.getLines()) {
                    received += line.getReceived();
                    pending += line.getPending();
                }
                orderIds.add(order.getId());
                model.addRow(new Object[]{
                    formatDate(order.getDate()),
                    supplierNames.getOrDefault(order.getSupplierId(), order.getSupplierId()),
                    AppLocal.getIntString(PurchaseOrderStatus.labelKey(order.getStatus())),
                    formatNumber(order.getTotal()),
                    formatNumber(received),
                    formatNumber(pending),
                    order.getNotes() == null ? "" : order.getNotes()
                });
            }
        } catch (Exception ex) {
            showError(ex);
        }
    }

    private String formatProduct(ProductInfoExt p) {
        String reference = p.getReference() == null ? "" : p.getReference();
        String name = p.getName() == null ? "" : p.getName();
        return reference + " - " + name;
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

    /**
     * Editor modal de un pedido. Solo los pedidos en DRAFT son editables.
     */
    private class OrderEditor extends JDialog {
        private final JPanel parentPanel;
        private final PurchaseOrder order;
        private final boolean isNew;
        private final boolean editable;
        private final List<PurchaseOrderLine> lines = new ArrayList<PurchaseOrderLine>();
        private final DefaultTableModel linesModel;
        private final JTable linesTable;
        private final JComboBox<String> cboSupplier = new JComboBox<String>();
        private final JComboBox<String> cboLocation = new JComboBox<String>();
        private final JComboBox<String> cboPerson = new JComboBox<String>();
        private final JTextField txtDate = new JTextField(12);
        private final JTextArea taNotes = new JTextArea(3, 24);
        private final JLabel lblStatus = new JLabel();
        private final JLabel lblTotal = new JLabel();
        private final String[] supplierIds;
        private final String[] locationIds;
        private final String[] personIds;

        OrderEditor(JPanel parent, PurchaseOrder order) {
            super(windowFor(parent), AppLocal.getIntString("purchases.orders.title"), ModalityType.APPLICATION_MODAL);
            this.parentPanel = parent;
            this.order = order == null ? new PurchaseOrder() : order;
            this.isNew = order == null || order.getId() == null || order.getId().trim().length() == 0;
            this.editable = isNew || PurchaseOrderStatus.DRAFT.equals(this.order.getStatus());

            setDefaultCloseOperation(JDialog.DISPOSE_ON_CLOSE);
            setLayout(new BorderLayout());

            JPanel header = new JPanel(new GridLayout(0, 2, 4, 4));
            header.setBorder(BorderFactory.createEmptyBorder(6, 6, 6, 6));
            cboSupplier.addItem(AppLocal.getIntString("purchases.orders.supplier.none"));
            for (SupplierInfo si : suppliers) {
                cboSupplier.addItem(si.getName());
            }
            cboLocation.addItem(AppLocal.getIntString("purchases.orders.location.all"));
            for (LocationInfo loc : locations) {
                cboLocation.addItem(loc.getName());
            }
            cboPerson.addItem(AppLocal.getIntString("purchases.orders.person.none"));
            for (PeopleInfo person : people) {
                cboPerson.addItem(person.getName());
            }
            supplierIds = new String[cboSupplier.getItemCount()];
            locationIds = new String[cboLocation.getItemCount()];
            personIds = new String[cboPerson.getItemCount()];
            for (int i = 0; i < supplierIds.length; i++) {
                supplierIds[i] = i == 0 ? null : suppliers.get(i - 1).getId();
                locationIds[i] = i == 0 ? null : locations.get(i - 1).getID();
                personIds[i] = i == 0 ? null : people.get(i - 1).getId();
            }

            header.add(new JLabel(AppLocal.getIntString("purchases.orders.field.supplier")));
            header.add(cboSupplier);
            header.add(new JLabel(AppLocal.getIntString("purchases.orders.field.location")));
            header.add(cboLocation);
            header.add(new JLabel(AppLocal.getIntString("purchases.orders.field.person")));
            header.add(cboPerson);
            header.add(new JLabel(AppLocal.getIntString("purchases.orders.field.date")));
            header.add(txtDate);
            header.add(new JLabel(AppLocal.getIntString("purchases.orders.field.notes")));
            header.add(taNotes);
            lblStatus.setText(AppLocal.getIntString("purchases.orders.field.status") + ": "
                + AppLocal.getIntString(PurchaseOrderStatus.labelKey(order.getStatus()))
                + (editable ? "" : " (" + AppLocal.getIntString("purchases.orders.readonly") + ")"));
            header.add(lblStatus);
            header.add(lblTotal);

            if (isNew) {
                txtDate.setText(dateFormat.format(new Date()));
                order.setDate(new Date());
                order.setStatus(PurchaseOrderStatus.DRAFT);
            } else {
                txtDate.setText(formatDate(order.getDate()));
            }
            if (order.getSupplierId() != null) {
                selectItem(cboSupplier, supplierNames.get(order.getSupplierId()));
            }
            if (order.getLocationId() != null) {
                selectItem(cboLocation, locationName(order.getLocationId()));
            }
            if (order.getPersonId() != null) {
                selectItem(cboPerson, personName(order.getPersonId()));
            }
            taNotes.setText(order.getNotes() == null ? "" : order.getNotes());

            linesModel = new DefaultTableModel(new String[]{
                AppLocal.getIntString("purchases.orders.line.product"),
                AppLocal.getIntString("purchases.orders.line.units"),
                AppLocal.getIntString("purchases.orders.line.price"),
                AppLocal.getIntString("purchases.orders.line.received"),
                AppLocal.getIntString("purchases.orders.line.notes")
            }, 0) {
                @Override
                public boolean isCellEditable(int row, int column) {
                    return editable && (column == 1 || column == 2 || column == 4);
                }
            };
            linesTable = new JTable(linesModel);
            linesTable.setDefaultRenderer(Object.class, new javax.swing.table.TableCellRenderer() {
                public java.awt.Component getTableCellRendererComponent(JTable table, Object value,
                        boolean isSelected, boolean hasFocus, int row, int column) {
                    JLabel label = new JLabel(value == null ? "" : value.toString());
                    label.setOpaque(true);
                    if (column == 3) {
                        label.setForeground(Color.GRAY);
                    }
                    return label;
                }
            });
            rebuildLines();

            JPanel linesPanel = new JPanel(new BorderLayout());
            linesPanel.setBorder(BorderFactory.createTitledBorder(AppLocal.getIntString("purchases.orders.lines")));
            linesPanel.add(new JScrollPane(linesTable), BorderLayout.CENTER);
            JPanel lineButtons = new JPanel(new FlowLayout(FlowLayout.LEFT));
            JButton addLine = new JButton(AppLocal.getIntString("purchases.orders.addLine"));
            addLine.addActionListener(new ActionListener() {
                public void actionPerformed(ActionEvent e) { addLine(); }
            });
            JButton removeLine = new JButton(AppLocal.getIntString("purchases.orders.removeLine"));
            removeLine.addActionListener(new ActionListener() {
                public void actionPerformed(ActionEvent e) { removeLine(); }
            });
            lineButtons.add(addLine);
            lineButtons.add(removeLine);
            linesPanel.add(lineButtons, BorderLayout.SOUTH);

            JPanel center = new JPanel(new BorderLayout());
            center.add(header, BorderLayout.NORTH);
            center.add(linesPanel, BorderLayout.CENTER);
            add(center, BorderLayout.CENTER);

            JPanel south = new JPanel(new BorderLayout());
            south.setBorder(BorderFactory.createEmptyBorder(6, 6, 6, 6));
            JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT));
            JButton save = new JButton(AppLocal.getIntString("purchases.orders.save"));
            save.addActionListener(new ActionListener() {
                public void actionPerformed(ActionEvent e) { save(); }
            });
            JButton confirm = new JButton(AppLocal.getIntString("purchases.orders.confirm"));
            confirm.addActionListener(new ActionListener() {
                public void actionPerformed(ActionEvent e) { confirm(); }
            });
            JButton cancelOrder = new JButton(AppLocal.getIntString("purchases.orders.cancel"));
            cancelOrder.addActionListener(new ActionListener() {
                public void actionPerformed(ActionEvent e) { cancelOrder(); }
            });
            JButton deleteOrder = new JButton(AppLocal.getIntString("purchases.orders.delete"));
            deleteOrder.addActionListener(new ActionListener() {
                public void actionPerformed(ActionEvent e) { deleteOrder(); }
            });
            JButton close = new JButton(AppLocal.getIntString("purchases.orders.close"));
            close.addActionListener(new ActionListener() {
                public void actionPerformed(ActionEvent e) { dispose(); }
            });
            buttons.add(save);
            buttons.add(confirm);
            buttons.add(cancelOrder);
            buttons.add(deleteOrder);
            buttons.add(close);
            south.add(buttons, BorderLayout.EAST);
            add(south, BorderLayout.SOUTH);

            if (isNew) {
                cancelOrder.setEnabled(false);
                deleteOrder.setEnabled(false);
            }
            if (!editable) {
                save.setEnabled(false);
                confirm.setEnabled(false);
                cancelOrder.setEnabled(false);
                deleteOrder.setEnabled(false);
                addLine.setEnabled(false);
                removeLine.setEnabled(false);
            }
            updateTotal();
            pack();
            setLocationRelativeTo(parent);
        }

        private void selectItem(JComboBox<String> combo, String name) {
            if (name != null) {
                for (int i = 0; i < combo.getItemCount(); i++) {
                    if (combo.getItemAt(i).equals(name)) {
                        combo.setSelectedIndex(i);
                        return;
                    }
                }
            }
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

        private void rebuildLines() {
            linesModel.setRowCount(0);
            lines.clear();
            if (order.getLines() != null) {
                lines.addAll(order.getLines());
            }
            for (PurchaseOrderLine line : lines) {
                linesModel.addRow(new Object[]{
                    productNames.getOrDefault(line.getProductId(), line.getProductId()),
                    formatNumber(line.getUnits()),
                    formatNumber(line.getPrice()),
                    formatNumber(line.getReceived()),
                    line.getNotes() == null ? "" : line.getNotes()
                });
            }
            updateTotal();
        }

        private void updateTotal() {
            double total = 0.0;
            for (PurchaseOrderLine line : lines) {
                total += line.getUnits() * line.getPrice();
            }
            lblTotal.setText(AppLocal.getIntString("purchases.orders.field.total") + ": " + formatNumber(total));
        }

        private void addLine() {
            JComboBox<ProductInfoExt> cboProduct = new JComboBox<ProductInfoExt>(products.toArray(new ProductInfoExt[0]));
            JTextField txtUnits = new JTextField(8);
            JTextField txtPrice = new JTextField(8);
            JPanel panel = new JPanel(new GridLayout(0, 2));
            panel.add(new JLabel(AppLocal.getIntString("purchases.orders.line.product")));
            panel.add(cboProduct);
            panel.add(new JLabel(AppLocal.getIntString("purchases.orders.line.units")));
            panel.add(txtUnits);
            panel.add(new JLabel(AppLocal.getIntString("purchases.orders.line.price")));
            panel.add(txtPrice);
            if (JOptionPane.showConfirmDialog(this, panel, AppLocal.getIntString("purchases.orders.addLine"),
                    JOptionPane.OK_CANCEL_OPTION) != JOptionPane.OK_OPTION) {
                return;
            }
            try {
                ProductInfoExt product = (ProductInfoExt) cboProduct.getSelectedItem();
                double units = Double.parseDouble(txtUnits.getText().trim().replace(",", "."));
                double price = Double.parseDouble(txtPrice.getText().trim().replace(",", "."));
                if (units <= 0) {
                    throw new BasicException(AppLocal.getIntString("purchases.orders.error.units"));
                }
                if (price < 0) {
                    throw new BasicException(AppLocal.getIntString("purchases.orders.error.price"));
                }
                PurchaseOrderLine line = new PurchaseOrderLine();
                line.setId(UUID.randomUUID().toString());
                line.setOrderId(order.getId());
                line.setLine(lines.size() + 1);
                line.setProductId(product.getID());
                line.setAttributeSetInstanceId(null);
                line.setUnits(units);
                line.setPrice(price);
                line.setReceived(0.0);
                line.setNotes("");
                order.getLines().add(line);
                rebuildLines();
            } catch (Exception ex) {
                showError(ex);
            }
        }

        private void removeLine() {
            int row = linesTable.getSelectedRow();
            if (row < 0) {
                JOptionPane.showMessageDialog(this, AppLocal.getIntString("purchases.orders.message.selectLine"));
                return;
            }
            PurchaseOrderLine line = lines.get(tableRowModel(row));
            if (line.getReceived() > 0) {
                JOptionPane.showMessageDialog(this, AppLocal.getIntString("purchases.orders.error.receivedLine"));
                return;
            }
            order.getLines().remove(line);
            rebuildLines();
        }

        private int tableRowModel(int row) {
            return linesTable.convertRowIndexToModel(row);
        }

        private boolean persist() {
            try {
                order.setSupplierId(selectedId(cboSupplier, supplierIds));
                order.setLocationId(selectedId(cboLocation, locationIds));
                order.setPersonId(selectedId(cboPerson, personIds));
                order.setNotes(taNotes.getText().trim());
                Date date = parseDate(txtDate.getText(), new Date());
                order.setDate(date);
                if (order.getLines() == null || order.getLines().isEmpty()) {
                    throw new BasicException(AppLocal.getIntString("purchases.orders.error.emptyLines"));
                }
                for (PurchaseOrderLine line : order.getLines()) {
                    if (line.getUnits() <= 0 || line.getPrice() < 0) {
                        throw new BasicException(AppLocal.getIntString("purchases.orders.error.invalidLine"));
                    }
                }
                dl.savePurchaseOrder(order);
                return true;
            } catch (Exception ex) {
                showError(ex);
                return false;
            }
        }

        private void save() {
            if (persist()) {
                refreshParent();
                dispose();
            }
        }

        private String selectedId(JComboBox<String> combo, String[] ids) {
            int index = combo.getSelectedIndex();
            return index <= 0 ? null : ids[index];
        }

        private void confirm() {
            try {
                if (!persist()) {
                    return;
                }
                dl.confirmPurchaseOrder(order.getId());
                refreshParent();
                dispose();
            } catch (Exception ex) {
                showError(ex);
            }
        }

        private void cancelOrder() {
            try {
                dl.cancelPurchaseOrder(order.getId());
                refreshParent();
                dispose();
            } catch (Exception ex) {
                showError(ex);
            }
        }

        private void deleteOrder() {
            try {
                if (JOptionPane.showConfirmDialog(this,
                        AppLocal.getIntString("purchases.orders.message.deleteConfirm"),
                        AppLocal.getIntString("purchases.orders.delete"), JOptionPane.YES_NO_OPTION) != JOptionPane.YES_OPTION) {
                    return;
                }
                dl.deletePurchaseOrder(order.getId());
                refreshParent();
                dispose();
            } catch (Exception ex) {
                showError(ex);
            }
        }

        private Date parseDate(String text, Date fallback) {
            try {
                return dateFormat.parse(text.trim());
            } catch (Exception ex) {
                return fallback;
            }
        }

        private void refreshParent() {
            if (parentPanel instanceof JPanelPurchaseOrders) {
                ((JPanelPurchaseOrders) parentPanel).refresh();
            }
        }
    }

    private static Window windowFor(Component parent) {
        Window window = SwingUtilities.getWindowAncestor(parent);
        return window != null ? window : new JFrame();
    }

    @Override
    public String getTitle() {
        return AppLocal.getIntString("purchases.orders.title");
    }

    @Override
    public void activate() throws BasicException {
        refresh();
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