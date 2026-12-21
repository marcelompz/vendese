//    uniCenta oPOS  - Touch Friendly Point Of Sale
//    Copyright (c) 2009-2014 uniCenta & previous Openbravo POS works
//    http://www.unicenta.com
//
//    This file is part of uniCenta oPOS
//
//    uniCenta oPOS is free software: you can redistribute it and/or modify
//    it under the terms of the GNU General Public License as published by
//    the Free Software Foundation, either version 3 of the License, or
//    (at your option) any later version.
//
//   uniCenta oPOS is distributed in the hope that it will be useful,
//    but WITHOUT ANY WARRANTY; without even the implied warranty of
//    MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
//    GNU General Public License for more details.
//
//    You should have received a copy of the GNU General Public License
//    along with uniCenta oPOS.  If not, see <http://www.gnu.org/licenses/>.

package com.openbravo.pos.customers;

import com.csvreader.CsvReader;
import com.openbravo.basic.BasicException;
import com.openbravo.data.loader.Session;
import com.openbravo.data.user.SaveProvider;
import com.openbravo.pos.forms.AppLocal;
import com.openbravo.pos.forms.AppProperties;
import com.openbravo.pos.forms.AppView;
import com.openbravo.pos.forms.AppViewConnection;
import com.openbravo.pos.forms.JPanelView;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.io.File;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.logging.Level;
import java.util.logging.Logger;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.filechooser.FileNameExtensionFilter;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;

/**
 * Importa clientes desde un archivo CSV. Reconoce automaticamente las columnas
 * por su encabezado (name/nombre, taxid/ruc/nif, address/direccion,
 * phone/telefono, email, notes/notas, city/ciudad, etc.). Los clientes con
 * nombre vacio se descartan y los duplicados (por RUC/NIF o nombre) se omiten.
 *
 * @author vendese
 */
public class JPanelCSVCustomerImport extends JPanel implements JPanelView {

    private static final long serialVersionUID = 1L;

    private static final int[] SAVE_FIELDS = new int[] {
        0, 1, 2, 3, 4, 5, 6, 7, 10, 11, 12, 13, 14, 15, 16, 17, 18, 19, 20, 21, 22, 23
    };

    private Session s;
    private DataLogicCustomers m_dlCustomers;
    private SaveProvider spr;

    private final JTextField jFileName = new JTextField();
    private final JComboBox jComboSeparator = new JComboBox(new String[] {",", ";", "~", "^"});
    private final JButton jbtnBrowse = new JButton("Examinar");
    private final JButton jbtnImport = new JButton(AppLocal.getIntString("label.csvimpostbtn"));
    private final JTextArea jTextLog = new JTextArea();
    private boolean importing;

    public JPanelCSVCustomerImport(AppView oApp) {
        this(oApp.getProperties());
    }

    public JPanelCSVCustomerImport(AppProperties props) {
        this();
        try {
            s = AppViewConnection.createSession(props);
        } catch (BasicException e) {
            log(Level.SEVERE, e.getMessage());
        }
        m_dlCustomers = new DataLogicCustomers();
        m_dlCustomers.init(s);
        spr = new SaveProvider(m_dlCustomers.getTableCustomers(), SAVE_FIELDS);
    }

    public JPanelCSVCustomerImport() {
        buildUI();
    }

    private void buildUI() {
        setLayout(new BorderLayout(5, 5));
        setBorder(BorderFactory.createTitledBorder(AppLocal.getIntString("Menu.CSVCustomerImport")));

        JPanel top = new JPanel(new FlowLayout(FlowLayout.LEFT, 5, 5));
        top.add(new JLabel("Archivo CSV:"));
        jFileName.setPreferredSize(new Dimension(360, 25));
        top.add(jFileName);
        jbtnBrowse.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent e) {
                browseFile();
            }
        });
        top.add(jbtnBrowse);
        top.add(new JLabel(AppLocal.getIntString("label.csvdelimit")));
        jComboSeparator.setPreferredSize(new Dimension(55, 25));
        top.add(jComboSeparator);

        jbtnImport.setEnabled(false);
        jbtnImport.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent e) {
                importCustomers();
            }
        });
        jFileName.getDocument().addDocumentListener(new DocumentListener() {
            @Override
            public void insertUpdate(DocumentEvent e) {
                updateImportButton();
            }

            @Override
            public void removeUpdate(DocumentEvent e) {
                updateImportButton();
            }

            @Override
            public void changedUpdate(DocumentEvent e) {
                updateImportButton();
            }
        });

        JPanel bottom = new JPanel(new FlowLayout(FlowLayout.LEFT, 5, 5));
        bottom.add(jbtnImport);

        jTextLog.setEditable(false);
        jTextLog.setFont(new java.awt.Font("Arial", 0, 12));

        add(top, BorderLayout.NORTH);
        add(new JScrollPane(jTextLog), BorderLayout.CENTER);
        add(bottom, BorderLayout.SOUTH);
    }

    private void browseFile() {
        FileNameExtensionFilter filter = new FileNameExtensionFilter("csv files", "csv");
        javax.swing.JFileChooser chooser = new javax.swing.JFileChooser("C:\\");
        chooser.setFileFilter(filter);
        if (chooser.showOpenDialog(this) == javax.swing.JFileChooser.APPROVE_OPTION) {
            File f = chooser.getSelectedFile();
            jFileName.setText(f.getAbsolutePath());
            updateImportButton();
        }
    }

    private void updateImportButton() {
        String fileName = jFileName.getText();
        jbtnImport.setEnabled(!importing && fileName != null && !fileName.trim().isEmpty());
    }

    @Override
    public String getTitle() {
        return AppLocal.getIntString("Menu.CSVCustomerImport");
    }

    @Override
    public JComponent getComponent() {
        return this;
    }

    @Override
    public void activate() throws BasicException {
        updateImportButton();
    }

    @Override
    public boolean deactivate() {
        return true;
    }

    private void importCustomers() {
        if (importing) {
            return;
        }
        importing = true;
        jbtnImport.setEnabled(false);
        jTextLog.setText("");
        try {
            importCustomersInternal();
        } finally {
            importing = false;
            updateImportButton();
        }
    }

    private void importCustomersInternal() {
        String csv = jFileName.getText().trim();
        File f = new File(csv);
        if (!f.exists()) {
            String message = "No se encontro el archivo: " + csv;
            log(Level.WARNING, message);
            JOptionPane.showMessageDialog(this, message, getTitle(), JOptionPane.WARNING_MESSAGE);
            return;
        }

        Set<String> existingTax = new HashSet<>();
        Set<String> existingName = new HashSet<>();
        try {
            for (Object o : m_dlCustomers.getCustomerList().list()) {
                CustomerInfo c = (CustomerInfo) o;
                if (c.getTaxid() != null && !c.getTaxid().trim().isEmpty()) {
                    existingTax.add(c.getTaxid().trim().toUpperCase());
                }
                if (c.getName() != null) {
                    existingName.add(c.getName().trim().toLowerCase());
                }
            }
        } catch (BasicException ex) {
            log(Level.SEVERE, "No se pudo leer la lista de clientes: " + ex.getMessage());
        }

        int inserted = 0;
        int duplicates = 0;
        int invalid = 0;
        int errors = 0;

        CsvReader reader = null;
        try {
            reader = new CsvReader(csv);
            reader.setDelimiter(((String) jComboSeparator.getSelectedItem()).charAt(0));
            if (!reader.readHeaders()) {
                String message = "El CSV no tiene encabezados.";
                log(Level.WARNING, message);
                JOptionPane.showMessageDialog(this, message, getTitle(), JOptionPane.WARNING_MESSAGE);
                return;
            }
            List<String> headers = new ArrayList<>();
            for (int i = 0; i < reader.getHeaderCount(); i++) {
                headers.add(reader.getHeader(i));
            }

            int colName = findColumn(headers, "name", "nombre", "cliente", "razon social", "raz\u00f3n social");
            int colTax = findColumn(headers, "taxid", "ruc", "nif", "cif", "documento", "identificacion", "identificaci\u00f3n");
            int colSearch = findColumn(headers, "searchkey", "clave", "codigo", "c\u00f3digo");
            int colAddr = findColumn(headers, "address", "direccion", "direcci\u00f3n", "domicilio");
            int colPhone = findColumn(headers, "phone", "telefono", "tel\u00e9fono", "celular", "movil", "m\u00f3vil");
            int colEmail = findColumn(headers, "email", "correo", "mail", "e-mail");
            int colNotes = findColumn(headers, "notes", "notas", "observaciones", "comentario");
            int colCity = findColumn(headers, "city", "ciudad");
            int colPostal = findColumn(headers, "postal", "cp", "codigo postal", "c\u00f3digo postal");
            int colCountry = findColumn(headers, "country", "pais", "pa\u00eds");
            int colFirst = findColumn(headers, "firstname", "primer nombre", "nombre1");
            int colLast = findColumn(headers, "lastname", "apellido", "ultimo nombre", "\u00faltimo nombre");

            if (colName < 0) {
                String message = "No se encontro la columna de nombre (name/nombre).";
                log(Level.WARNING, message);
                JOptionPane.showMessageDialog(this, message, getTitle(), JOptionPane.WARNING_MESSAGE);
                return;
            }

            while (reader.readRecord()) {
                String name = get(reader, colName);
                String tax = get(reader, colTax);
                if (name.trim().isEmpty()) {
                    invalid++;
                    continue;
                }
                String key = (tax != null && !tax.trim().isEmpty()) ? tax.trim() : name.trim();
                if ((tax != null && existingTax.contains(tax.trim().toUpperCase()))
                        || existingName.contains(name.trim().toLowerCase())) {
                    duplicates++;
                    continue;
                }

                Object[] cust = new Object[24];
                cust[0] = UUID.randomUUID().toString();
                cust[1] = (tax == null || tax.trim().isEmpty()) ? null : tax.trim();
                cust[2] = get(reader, colSearch) != null && !get(reader, colSearch).trim().isEmpty()
                        ? get(reader, colSearch).trim() : key;
                cust[3] = name.trim();
                cust[4] = get(reader, colNotes);
                cust[5] = true;
                cust[6] = null;
                cust[7] = 0.0;
                cust[8] = null;
                cust[9] = null;
                cust[10] = get(reader, colFirst);
                cust[11] = get(reader, colLast);
                cust[12] = get(reader, colEmail);
                cust[13] = get(reader, colPhone);
                cust[14] = null;
                cust[15] = null;
                cust[16] = get(reader, colAddr);
                cust[17] = null;
                cust[18] = get(reader, colPostal);
                cust[19] = get(reader, colCity);
                cust[20] = null;
                cust[21] = get(reader, colCountry);
                cust[22] = null;
                cust[23] = null;

                try {
                    spr.insertData(cust);
                    inserted++;
                    if (cust[1] != null) {
                        existingTax.add(cust[1].toString().toUpperCase());
                    }
                    existingName.add(name.trim().toLowerCase());
                } catch (BasicException ex) {
                    errors++;
                    log(Level.WARNING, "Error al insertar '" + name + "': " + ex.getMessage());
                }
            }
        } catch (Exception ex) {
            log(Level.SEVERE, "Error durante la importacion: " + ex.getMessage());
        } finally {
            if (reader != null) {
                try {
                    reader.close();
                } catch (Exception ignore) {
                    // ignore
                }
            }
        }

        log(Level.INFO, "Clientes importados: " + inserted
                + " | duplicados omitidos: " + duplicates
                + " | sin nombre: " + invalid
                + " | errores: " + errors);
        JOptionPane.showMessageDialog(this,
                "Importados: " + inserted + "\nDuplicados: " + duplicates
                + "\nSin nombre: " + invalid + "\nErrores: " + errors,
                getTitle(), JOptionPane.INFORMATION_MESSAGE);
    }

    private static String get(CsvReader reader, int col) throws java.io.IOException {
        if (col < 0) {
            return null;
        }
        String v = reader.get(col);
        return v == null ? null : v.trim();
    }

    private static int findColumn(List<String> headers, String... aliases) {
        for (int i = 0; i < headers.size(); i++) {
            String h = headers.get(i);
            if (h == null) {
                continue;
            }
            String low = h.trim().toLowerCase();
            for (String a : aliases) {
                if (low.equals(a) || low.contains(a)) {
                    return i;
                }
            }
        }
        return -1;
    }

    private void log(Level level, String msg) {
        Logger.getLogger(JPanelCSVCustomerImport.class.getName()).log(level, msg);
        jTextLog.append(msg + "\n");
        jTextLog.setCaretPosition(jTextLog.getDocument().getLength());
    }
}