package com.openbravo.pos.forms;

import javax.swing.*;
import java.awt.*;

public class JDialogOpenCash extends JDialog {
    private final JTextField openingBalanceField = new JTextField("0.00");
    private final JTextField notesField = new JTextField();
    private boolean confirmed = false;
    private double openingBalance = 0.0;
    private String notes = "";

    public JDialogOpenCash(Frame parent, double suggestedBalance) {
        super(parent, "Apertura de caja", true);
        openingBalanceField.setText(String.valueOf(suggestedBalance));
        setLayout(new GridLayout(0, 2, 5, 5));
        add(new JLabel("Fondo inicial:"));
        add(openingBalanceField);
        add(new JLabel("Observaciones:"));
        add(notesField);
        JButton ok = new JButton("Abrir");
        ok.addActionListener(e -> {
            try {
                openingBalance = Double.parseDouble(openingBalanceField.getText().trim());
                if (openingBalance < 0) { JOptionPane.showMessageDialog(this, "El fondo no puede ser negativo"); return; }
                notes = notesField.getText().trim();
                confirmed = true;
                dispose();
            } catch (NumberFormatException ex) {
                JOptionPane.showMessageDialog(this, "Cantidad inválida");
            }
        });
        JButton cancel = new JButton("Cancelar");
        cancel.addActionListener(e -> dispose());
        add(ok);
        add(cancel);
        pack();
        setLocationRelativeTo(parent);
    }

    public boolean isConfirmed() { return confirmed; }
    public double getOpeningBalance() { return openingBalance; }
    public String getNotes() { return notes; }
}
