//    vendese - Touch Friendly Point Of Sale
//    Copyright (c) 2009-2027 @vendese
//
//    This file is part of vendese (fork of uniCenta oPOS).
//
//    vendese is free software: you can redistribute it and/or modify
//    it under the terms of the GNU General Public License as published by
//    the Free Software Foundation, either version 3 of the License, or
//    (at your option) any later version.
//
//    vendese is distributed in the hope that it will be useful,
//    but WITHOUT ANY WARRANTY; without even the implied warranty of
//    MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
//    GNU General Public License for more details.
//
//    You should have received a copy of the GNU General Public License
//    along with vendese.  If not, see <http://www.gnu.org/licenses/>.

package com.openbravo.pos.config;

import com.openbravo.data.gui.MessageInf;
import com.openbravo.data.user.DirtyManager;
import com.openbravo.pos.forms.AppConfig;
import com.openbravo.pos.forms.AppLocal;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import javax.swing.JCheckBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextArea;
import javax.swing.JTextField;

public class JPanelConfigCash extends JPanel implements PanelConfig {

    private final DirtyManager dirty = new DirtyManager();
    private final JCheckBox jchkOpeningRequired = new JCheckBox();
    private final JCheckBox jchkSuggestPrevious = new JCheckBox();
    private final JCheckBox jchkCountBlind = new JCheckBox();
    private final JTextField jtfDifferenceThreshold = new JTextField(8);
    private final JCheckBox jchkDifferenceRequiresNote = new JCheckBox();

    public JPanelConfigCash() {
        setLayout(new BorderLayout());

        JPanel content = new JPanel(new GridBagLayout());
        GridBagConstraints constraints = new GridBagConstraints();
        constraints.insets = new Insets(4, 4, 4, 4);
        constraints.anchor = GridBagConstraints.WEST;

        addPair(content, constraints, 0,
                AppLocal.getIntString("config.cash.opening.required"), jchkOpeningRequired);
        addPair(content, constraints, 1,
                AppLocal.getIntString("config.cash.opening.suggest.previous"), jchkSuggestPrevious);
        addPair(content, constraints, 2,
                AppLocal.getIntString("config.cash.count.blind"), jchkCountBlind);
        addPair(content, constraints, 3,
                AppLocal.getIntString("config.cash.difference.threshold"), jtfDifferenceThreshold);
        addPair(content, constraints, 4,
                AppLocal.getIntString("config.cash.difference.requires.note"), jchkDifferenceRequiresNote);

        JTextArea help = new JTextArea(AppLocal.getIntString("config.cash.help"));
        help.setEditable(false);
        help.setLineWrap(true);
        help.setWrapStyleWord(true);
        help.setOpaque(false);
        help.setRows(3);
        help.setColumns(40);

        constraints.gridx = 0;
        constraints.gridy = 5;
        constraints.gridwidth = 2;
        constraints.weightx = 1;
        constraints.anchor = GridBagConstraints.NORTHWEST;
        constraints.fill = GridBagConstraints.BOTH;
        content.add(help, constraints);

        add(content, BorderLayout.CENTER);

        jchkOpeningRequired.addActionListener(dirty);
        jchkSuggestPrevious.addActionListener(dirty);
        jchkCountBlind.addActionListener(dirty);
        jchkDifferenceRequiresNote.addActionListener(dirty);
        jtfDifferenceThreshold.getDocument().addDocumentListener(dirty);
    }

    private void addPair(JPanel parent, GridBagConstraints constraints, int gridy,
            String text, Component control) {
        constraints.gridx = 0;
        constraints.gridy = gridy;
        constraints.gridwidth = 1;
        constraints.weightx = 0;
        constraints.anchor = GridBagConstraints.WEST;
        parent.add(new JLabel(text), constraints);

        constraints.gridx = 1;
        constraints.weightx = 1;
        constraints.anchor = GridBagConstraints.EAST;
        parent.add(control, constraints);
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
        jchkOpeningRequired.setSelected(Boolean.parseBoolean(
                config.getProperty("till.cash.opening.required")));
        jchkSuggestPrevious.setSelected(Boolean.parseBoolean(
                config.getProperty("till.cash.opening.suggest.previous")));
        jchkCountBlind.setSelected(Boolean.parseBoolean(
                config.getProperty("till.cash.count.blind")));
        String threshold = config.getProperty("till.cash.difference.threshold");
        jtfDifferenceThreshold.setText(threshold == null ? "0" : threshold);
        jchkDifferenceRequiresNote.setSelected(Boolean.parseBoolean(
                config.getProperty("till.cash.difference.requires.note")));
        dirty.setDirty(false);
    }

    @Override
    public void saveProperties(AppConfig config) {
        Double threshold = parseThreshold(jtfDifferenceThreshold.getText());
        if (threshold == null) {
            new MessageInf(MessageInf.SGN_WARNING,
                    AppLocal.getIntString("message.invalidcashthreshold")).show(this);
            return;
        }
        config.setProperty("till.cash.opening.required",
                Boolean.toString(jchkOpeningRequired.isSelected()));
        config.setProperty("till.cash.opening.suggest.previous",
                Boolean.toString(jchkSuggestPrevious.isSelected()));
        config.setProperty("till.cash.count.blind",
                Boolean.toString(jchkCountBlind.isSelected()));
        config.setProperty("till.cash.difference.threshold", Double.toString(threshold));
        config.setProperty("till.cash.difference.requires.note",
                Boolean.toString(jchkDifferenceRequiresNote.isSelected()));
        dirty.setDirty(false);
    }

    private Double parseThreshold(String value) {
        try {
            return Double.parseDouble(value.trim().replace(',', '.'));
        } catch (NumberFormatException e) {
            return null;
        }
    }
}
