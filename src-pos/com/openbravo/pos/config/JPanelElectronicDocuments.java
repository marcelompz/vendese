//    vendese - Touch Friendly Point Of Sale
//    This file is part of vendese (GPLv3). See LICENSE.md.
package com.openbravo.pos.config;

import com.openbravo.data.user.DirtyManager;
import com.openbravo.pos.forms.AppConfig;
import com.openbravo.pos.fiscal.facturasend.FiscalOutboxWriter;
import java.awt.Component;
import java.awt.FlowLayout;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JTextField;

public class JPanelElectronicDocuments extends JPanel implements PanelConfig {
    private final DirtyManager dirty = new DirtyManager();

    private final JTextField txtDocumentId = new JTextField(36);
    private final JTextField txtCdc = new JTextField(44);
    private final JTextField txtMotivo = new JTextField(30);
    private final JButton btnCancelar = new JButton("Cancelar factura");
    private final JButton btnNotaCredito = new JButton("Emitir nota de crédito");
    private final JLabel lblStatus = new JLabel("Listo");

    public JPanelElectronicDocuments() {
        setLayout(new FlowLayout(FlowLayout.LEFT));

        add(new JLabel("ID documento:"));
        add(txtDocumentId);
        add(new JLabel("CDC:"));
        add(txtCdc);
        add(new JLabel("Motivo:"));
        add(txtMotivo);

        btnCancelar.addActionListener(e -> {
            String docId = txtDocumentId.getText().trim();
            String cdc = txtCdc.getText().trim();
            String motivo = txtMotivo.getText().trim();
            if (docId.isEmpty() || cdc.isEmpty()) {
                JOptionPane.showMessageDialog(this, "Indique ID de documento y CDC");
                return;
            }
            try {
                com.openbravo.data.loader.Session session =
                        com.openbravo.pos.forms.AppViewConnection.createSession(
                                new com.openbravo.pos.forms.AppConfig(com.openbravo.pos.forms.AppConfig.getDefaultConfig()));
                FiscalOutboxWriter.enqueueCancel(session, docId, cdc,
                        motivo.isEmpty() ? "Cancelacion solicitada" : motivo);
                session.close();
                lblStatus.setText("Cancelacion encolada para " + docId);
            } catch (Exception ex) {
                lblStatus.setText("Error: " + ex.getMessage());
            }
        });
        add(btnCancelar);

        btnNotaCredito.addActionListener(e -> {
            lblStatus.setText("Emision de NC requiere ticket de devolucion desde POS");
        });
        add(btnNotaCredito);

        add(lblStatus);
    }

    @Override
    public void loadProperties(AppConfig config) {
    }

    @Override
    public void saveProperties(AppConfig config) {
    }

    @Override
    public boolean hasChanged() {
        return dirty.isDirty();
    }

    @Override
    public Component getConfigComponent() {
        return this;
    }
}
