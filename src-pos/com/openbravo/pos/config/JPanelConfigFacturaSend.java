//    vendese - Touch Friendly Point Of Sale
//
//    This file is part of vendese (GPLv3). See LICENSE.md.
//
//    Configuracion de FacturaSend (SIFEN) en el panel de administracion del POS.
//    Implementa PanelConfig: carga/guardado con AppConfig, DirtyManager y
//    patron crypt: de JPanelConfigERP. La red nunca corre en el EDT: "Probar
//    conexion" usa SwingWorker.
package com.openbravo.pos.config;

import com.openbravo.data.user.DirtyManager;
import com.openbravo.pos.forms.AppConfig;
import com.openbravo.pos.forms.AppLocal;
import com.openbravo.pos.fiscal.facturasend.FacturaSendClient;
import com.openbravo.pos.fiscal.facturasend.FacturaSendConfig;
import com.openbravo.pos.util.AltEncrypter;
import java.awt.Component;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;
import javax.swing.SwingWorker;

public class JPanelConfigFacturaSend extends JPanel implements PanelConfig {

    private final DirtyManager dirty = new DirtyManager();

    private final JCheckBox chkEnabled = new JCheckBox();
    private final JComboBox<String> cmbEnvironment = new JComboBox<String>(new String[]{"test", "prod"});
    private final JTextField txtUrl = new JTextField(40);
    private final JTextField txtTenant = new JTextField(20);
    private final JCheckBox chkTenantInPath = new JCheckBox();
    private final JPasswordField txtApiKey = new JPasswordField(20);
    private final JCheckBox chkDraftMode = new JCheckBox();
    private final JTextField txtEstablishment = new JTextField(5);
    private final JTextField txtPoint = new JTextField(5);
    private final JTextField txtSeries = new JTextField(5);
    private final JTextField txtPollSeconds = new JTextField(5);
    private final JTextField txtMaxAttempts = new JTextField(5);
    private final JButton btnTest = new JButton("Probar conexión");

    public JPanelConfigFacturaSend() {
        setLayout(new GridBagLayout());
        GridBagConstraints c = new GridBagConstraints();
        c.insets = new Insets(4, 4, 4, 4);
        c.anchor = GridBagConstraints.WEST;
        int row = 0;

        addRow(c, row++, "Habilitado", chkEnabled);
        addRow(c, row++, "Entorno (test/prod)", cmbEnvironment);
        addRow(c, row++, "URL base", txtUrl);
        addRow(c, row++, "Tenant ID", txtTenant);
        addRow(c, row++, "Tenant en path", chkTenantInPath);
        addRow(c, row++, "API key", txtApiKey);
        addRow(c, row++, "Modo borrador", chkDraftMode);
        addRow(c, row++, "Establecimiento", txtEstablishment);
        addRow(c, row++, "Punto", txtPoint);
        addRow(c, row++, "Serie", txtSeries);
        addRow(c, row++, "Poll (seg)", txtPollSeconds);
        addRow(c, row++, "Max intentos", txtMaxAttempts);

        c.gridx = 0;
        c.gridy = row;
        c.gridwidth = 2;
        c.anchor = GridBagConstraints.CENTER;
        add(btnTest, c);

        chkEnabled.addItemListener(new java.awt.event.ItemListener() {
            public void itemStateChanged(java.awt.event.ItemEvent e) { dirty.setDirty(true); }
        });
        cmbEnvironment.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent e) { dirty.setDirty(true); }
        });
        chkTenantInPath.addItemListener(new java.awt.event.ItemListener() {
            public void itemStateChanged(java.awt.event.ItemEvent e) { dirty.setDirty(true); }
        });
        chkDraftMode.addItemListener(new java.awt.event.ItemListener() {
            public void itemStateChanged(java.awt.event.ItemEvent e) { dirty.setDirty(true); }
        });

        txtUrl.getDocument().addDocumentListener(dirty);
        txtTenant.getDocument().addDocumentListener(dirty);
        txtApiKey.getDocument().addDocumentListener(dirty);
        txtEstablishment.getDocument().addDocumentListener(dirty);
        txtPoint.getDocument().addDocumentListener(dirty);
        txtSeries.getDocument().addDocumentListener(dirty);
        txtPollSeconds.getDocument().addDocumentListener(dirty);
        txtMaxAttempts.getDocument().addDocumentListener(dirty);

        btnTest.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                testConnection();
            }
        });

        dirty.setDirty(false);
    }

    private void addRow(GridBagConstraints c, int row, String label, Component comp) {
        c.gridx = 0;
        c.gridy = row;
        c.gridwidth = 1;
        c.anchor = GridBagConstraints.EAST;
        add(new JLabel(label), c);
        c.gridx = 1;
        c.anchor = GridBagConstraints.WEST;
        add(comp, c);
    }

    @Override
    public boolean hasChanged() {
        return dirty.isDirty();
    }

    @Override
    public Component getConfigComponent() {
        return this;
    }

    @Override
    public void loadProperties(AppConfig config) {
        chkEnabled.setSelected(Boolean.parseBoolean(config.getProperty("facturasend.enabled")));
        String env = config.getProperty("facturasend.environment");
        cmbEnvironment.setSelectedItem(env == null ? "test" : env);
        txtUrl.setText(config.getProperty("facturasend.api.url"));
        txtTenant.setText(config.getProperty("facturasend.tenant.id"));
        chkTenantInPath.setSelected(Boolean.parseBoolean(firstNonEmpty(config.getProperty("facturasend.tenant.inpath"), "true")));
        chkDraftMode.setSelected(Boolean.parseBoolean(firstNonEmpty(config.getProperty("facturasend.draft.mode"), "true")));
        txtEstablishment.setText(firstNonEmpty(config.getProperty("facturasend.establishment"), "1"));
        txtPoint.setText(firstNonEmpty(config.getProperty("facturasend.point"), "001"));
        txtSeries.setText(config.getProperty("facturasend.series"));
        txtPollSeconds.setText(firstNonEmpty(config.getProperty("facturasend.poll.seconds"), "30"));
        txtMaxAttempts.setText(firstNonEmpty(config.getProperty("facturasend.max.attempts"), "10"));

        String apiKey = config.getProperty("facturasend.api.key");
        if (apiKey != null && apiKey.startsWith("crypt:")) {
            String tenant = txtTenant.getText();
            AltEncrypter cypher = new AltEncrypter("cypherkey" + (tenant == null ? "" : tenant));
            String plain = cypher.decrypt(apiKey.substring(6));
            txtApiKey.setText(plain == null ? "" : plain);
        } else if (apiKey != null) {
            txtApiKey.setText(apiKey);
        }

        dirty.setDirty(false);
    }

    @Override
    public void saveProperties(AppConfig config) {
        config.setProperty("facturasend.enabled", String.valueOf(chkEnabled.isSelected()));
        config.setProperty("facturasend.environment", String.valueOf(cmbEnvironment.getSelectedItem()));
        config.setProperty("facturasend.api.url", txtUrl.getText());
        config.setProperty("facturasend.tenant.id", txtTenant.getText());
        config.setProperty("facturasend.tenant.inpath", String.valueOf(chkTenantInPath.isSelected()));
        config.setProperty("facturasend.draft.mode", String.valueOf(chkDraftMode.isSelected()));
        config.setProperty("facturasend.establishment", txtEstablishment.getText());
        config.setProperty("facturasend.point", txtPoint.getText());
        config.setProperty("facturasend.series", txtSeries.getText());
        config.setProperty("facturasend.poll.seconds", txtPollSeconds.getText());
        config.setProperty("facturasend.max.attempts", txtMaxAttempts.getText());

        String tenant = txtTenant.getText();
        AltEncrypter cypher = new AltEncrypter("cypherkey" + (tenant == null ? "" : tenant));
        config.setProperty("facturasend.api.key", "crypt:" + cypher.encrypt(new String(txtApiKey.getPassword())));

        dirty.setDirty(false);
    }

    private void testConnection() {
        final FacturaSendConfig cfg = buildConfigFromForm();
        if (cfg == null || !cfg.isEnabled()) {
            JOptionPane.showMessageDialog(this, "Configuración incompleta (URL, tenant y API key requeridos).",
                    "FacturaSend", JOptionPane.WARNING_MESSAGE);
            return;
        }
        btnTest.setEnabled(false);
        new SwingWorker<FacturaSendClient.Response, Void>() {
            @Override
            protected FacturaSendClient.Response doInBackground() throws Exception {
                return FacturaSendClient.getTest(cfg);
            }

            @Override
            protected void done() {
                btnTest.setEnabled(true);
                try {
                    FacturaSendClient.Response r = get();
                    if (r.status >= 200 && r.status < 300) {
                        JOptionPane.showMessageDialog(JPanelConfigFacturaSend.this,
                                "Conexión OK (HTTP " + r.status + ")", "FacturaSend", JOptionPane.INFORMATION_MESSAGE);
                    } else {
                        JOptionPane.showMessageDialog(JPanelConfigFacturaSend.this,
                                "Error HTTP " + r.status + ": " + r.body, "FacturaSend", JOptionPane.ERROR_MESSAGE);
                    }
                } catch (Exception e) {
                    JOptionPane.showMessageDialog(JPanelConfigFacturaSend.this,
                            "Error de conexión: " + e.getMessage(), "FacturaSend", JOptionPane.ERROR_MESSAGE);
                }
            }
        }.execute();
    }

    private static String firstNonEmpty(String a, String fallback) {
        return a != null && !a.trim().isEmpty() ? a.trim() : fallback;
    }

    private FacturaSendConfig buildConfigFromForm() {
        try {
            // Reuse the loader by building a stub AppProperties from the form.
            java.util.Map<String, String> m = new java.util.HashMap<String, String>();
            m.put("facturasend.enabled", String.valueOf(chkEnabled.isSelected()));
            m.put("facturasend.environment", String.valueOf(cmbEnvironment.getSelectedItem()));
            m.put("facturasend.api.url", txtUrl.getText());
            m.put("facturasend.tenant.id", txtTenant.getText());
            m.put("facturasend.tenant.inpath", String.valueOf(chkTenantInPath.isSelected()));
            m.put("facturasend.draft.mode", String.valueOf(chkDraftMode.isSelected()));
            m.put("facturasend.establishment", txtEstablishment.getText());
            m.put("facturasend.point", txtPoint.getText());
            m.put("facturasend.series", txtSeries.getText());
            m.put("facturasend.poll.seconds", txtPollSeconds.getText());
            m.put("facturasend.max.attempts", txtMaxAttempts.getText());
            m.put("facturasend.api.key", new String(txtApiKey.getPassword()));
            return FacturaSendConfig.load(new StubProps(m));
        } catch (RuntimeException e) {
            return null;
        }
    }

    /** Minimal AppProperties stub backed by a map. */
    private static final class StubProps implements com.openbravo.pos.forms.AppProperties {
        private final java.util.Map<String, String> values;

        StubProps(java.util.Map<String, String> values) {
            this.values = values;
        }

        @Override
        public java.io.File getConfigFile() {
            return null;
        }

        @Override
        public String getHost() {
            return null;
        }

        @Override
        public String getProperty(String key) {
            return values.get(key);
        }
    }
}
