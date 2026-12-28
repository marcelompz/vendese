package com.openbravo.pos.forms;

import javax.swing.*;
import java.awt.*;

public class JDialogCloseCash extends JDialog {
    private final JTextField countedBalanceField = new JTextField("0.00");
    private final JTextField notesField = new JTextField();
    private boolean confirmed = false;
    private double countedBalance = 0.0;
    private String notes = "";

    public JDialogCloseCash(Frame parent, double expectedBalance) {
        super(parent, "Cierre de caja", true);
        setLayout(new GridLayout(0, 2, 5, 5));
        add(new JLabel("Efectivo esperado:"));
        JTextField expectedField = new JTextField(String.valueOf(expectedBalance));
        expectedField.setEditable(false);
        add(expectedField);
        add(new JLabel("Efectivo contado:"));
        add(countedBalanceField);
        add(new JLabel("Observaciones:"));
        add(notesField);
        JButton ok = new JButton("Cerrar");
        ok.addActionListener(e -> {
            try {
                countedBalance = Double.parseDouble(countedBalanceField.getText().trim());
                if (countedBalance < 0) { JOptionPane.showMessageDialog(this, "El conteo no puede ser negativo"); return; }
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
    public double getCountedBalance() { return countedBalance; }
    public String getNotes() { return notes; }
}
