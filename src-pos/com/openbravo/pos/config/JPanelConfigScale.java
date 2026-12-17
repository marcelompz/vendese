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

package com.openbravo.pos.config;

import com.openbravo.data.user.DirtyManager;
import com.openbravo.pos.forms.AppConfig;
import com.openbravo.pos.forms.AppLocal;
import com.openbravo.pos.util.StringParser;
import java.awt.CardLayout;
import java.awt.Component;
import java.util.Arrays;
import java.util.List;
import javax.swing.*;
import javax.swing.GroupLayout;
import javax.swing.LayoutStyle;

public class JPanelConfigScale extends JPanel implements PanelConfig {

    private final DirtyManager dirty = new DirtyManager();

    private JLabel lblMachineScale;
    private JComboBox<String> cboMachineScale;
    private JLabel lblScalePort;
    private JComboBox<String> cboSerialScale;
    private JPanel pnlScaleParams;

    private static final List<String> SCALE_TYPES = Arrays.asList(
        "Not defined", "screen", "casiopd1", "dialog1", "samsungesp"
    );
    private static final List<String> SERIAL_PORTS = Arrays.asList(
        "COM1", "COM2", "COM3", "COM4", "COM5", "COM6", "COM7", "COM8",
        "/dev/ttyS0", "/dev/ttyS1", "/dev/ttyS2", "/dev/ttyS3", "/dev/ttyS4", "/dev/ttyS5"
    );

    public JPanelConfigScale() {
        initComponents();
        initData();
    }

    private void initComponents() {
        setLayout(new BoxLayout(this, BoxLayout.Y_AXIS));
        setPreferredSize(new java.awt.Dimension(700, 400));

        lblMachineScale = new JLabel();
        lblMachineScale.setFont(new java.awt.Font("Arial", 0, 12));
        lblMachineScale.setText(AppLocal.getIntString("label.scale"));
        lblMachineScale.setPreferredSize(new java.awt.Dimension(110, 25));

        cboMachineScale = new JComboBox<>();
        cboMachineScale.setFont(new java.awt.Font("Arial", 0, 14));
        cboMachineScale.setCursor(new java.awt.Cursor(java.awt.Cursor.DEFAULT_CURSOR));
        cboMachineScale.setPreferredSize(new java.awt.Dimension(200, 23));
        cboMachineScale.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent e) {
                onMachineScaleChanged();
            }
        });

        lblScalePort = new JLabel();
        lblScalePort.setFont(new java.awt.Font("Arial", 0, 12));
        lblScalePort.setText(AppLocal.getIntString("label.machineprinterport"));
        lblScalePort.setPreferredSize(new java.awt.Dimension(50, 25));

        cboSerialScale = new JComboBox<>();
        cboSerialScale.setEditable(true);
        cboSerialScale.setFont(new java.awt.Font("Arial", 0, 12));
        cboSerialScale.setPreferredSize(new java.awt.Dimension(100, 23));

        pnlScaleParams = new JPanel();
        pnlScaleParams.setLayout(new CardLayout());
        pnlScaleParams.add(new JPanel(), "empty");
        pnlScaleParams.add(createCommPanel(), "comm");

        GroupLayout layout = new GroupLayout(this);
        this.setLayout(layout);
        layout.setHorizontalGroup(
            layout.createParallelGroup(GroupLayout.Alignment.LEADING)
            .addGroup(layout.createSequentialGroup()
                .addContainerGap()
                .addGroup(layout.createParallelGroup(GroupLayout.Alignment.LEADING)
                    .addGroup(layout.createSequentialGroup()
                        .addComponent(lblMachineScale, GroupLayout.PREFERRED_SIZE, GroupLayout.DEFAULT_SIZE, GroupLayout.PREFERRED_SIZE)
                        .addPreferredGap(LayoutStyle.ComponentPlacement.RELATED)
                        .addComponent(cboMachineScale, GroupLayout.PREFERRED_SIZE, GroupLayout.DEFAULT_SIZE, GroupLayout.PREFERRED_SIZE))
                    .addComponent(pnlScaleParams, GroupLayout.PREFERRED_SIZE, GroupLayout.DEFAULT_SIZE, GroupLayout.PREFERRED_SIZE))
                .addContainerGap())
        );
        layout.setVerticalGroup(
            layout.createParallelGroup(GroupLayout.Alignment.LEADING)
            .addGroup(layout.createSequentialGroup()
                .addContainerGap()
                .addGroup(layout.createParallelGroup(GroupLayout.Alignment.BASELINE)
                    .addComponent(lblMachineScale, GroupLayout.PREFERRED_SIZE, GroupLayout.DEFAULT_SIZE, GroupLayout.PREFERRED_SIZE)
                    .addComponent(cboMachineScale, GroupLayout.PREFERRED_SIZE, GroupLayout.DEFAULT_SIZE, GroupLayout.PREFERRED_SIZE))
                .addPreferredGap(LayoutStyle.ComponentPlacement.RELATED)
                .addComponent(pnlScaleParams, GroupLayout.PREFERRED_SIZE, GroupLayout.DEFAULT_SIZE, GroupLayout.PREFERRED_SIZE)
                .addContainerGap())
        );
    }

    private JPanel createCommPanel() {
        JPanel panel = new JPanel();
        GroupLayout layout = new GroupLayout(panel);
        panel.setLayout(layout);
        layout.setHorizontalGroup(
            layout.createParallelGroup(GroupLayout.Alignment.LEADING)
            .addGroup(layout.createSequentialGroup()
                .addContainerGap()
                .addComponent(lblScalePort, GroupLayout.PREFERRED_SIZE, GroupLayout.DEFAULT_SIZE, GroupLayout.PREFERRED_SIZE)
                .addPreferredGap(LayoutStyle.ComponentPlacement.UNRELATED)
                .addComponent(cboSerialScale, GroupLayout.PREFERRED_SIZE, GroupLayout.DEFAULT_SIZE, GroupLayout.PREFERRED_SIZE)
                .addContainerGap(54, Short.MAX_VALUE))
        );
        layout.setVerticalGroup(
            layout.createParallelGroup(GroupLayout.Alignment.LEADING)
            .addGroup(layout.createSequentialGroup()
                .addGroup(layout.createParallelGroup(GroupLayout.Alignment.BASELINE)
                    .addComponent(lblScalePort, GroupLayout.PREFERRED_SIZE, GroupLayout.DEFAULT_SIZE, GroupLayout.PREFERRED_SIZE)
                    .addComponent(cboSerialScale, GroupLayout.PREFERRED_SIZE, GroupLayout.DEFAULT_SIZE, GroupLayout.PREFERRED_SIZE))
                .addGap(0, 0, 0))
        );
        return panel;
    }

    private void initData() {
        for (String type : SCALE_TYPES) {
            cboMachineScale.addItem(type);
        }
        for (String port : SERIAL_PORTS) {
            cboSerialScale.addItem(port);
        }

        cboMachineScale.addActionListener(dirty);
        cboSerialScale.addActionListener(dirty);
    }

    private void onMachineScaleChanged() {
        CardLayout cl = (CardLayout) pnlScaleParams.getLayout();
        String selected = (String) cboMachineScale.getSelectedItem();
        if ("casiopd1".equals(selected) || "dialog1".equals(selected) || "samsungesp".equals(selected)) {
            cl.show(pnlScaleParams, "comm");
        } else {
            cl.show(pnlScaleParams, "empty");
        }
    }

    private String comboValue(Object value) {
        return value == null ? "" : value.toString();
    }

    @Override
    public void loadProperties(AppConfig config) {
        StringParser p = new StringParser(config.getProperty("machine.scale"));
        String sparam = p.nextToken(':');
        cboMachineScale.setSelectedItem(sparam);
        if ("casiopd1".equals(sparam) || "dialog1".equals(sparam) || "samsungesp".equals(sparam)) {
            cboSerialScale.setSelectedItem(p.nextToken(','));
        }
        onMachineScaleChanged();
        dirty.setDirty(false);
    }

    @Override
    public void saveProperties(AppConfig config) {
        String sMachineScale = comboValue(cboMachineScale.getSelectedItem());
        if ("casiopd1".equals(sMachineScale) || 
                "dialog1".equals(sMachineScale) || 
                "samsungesp".equals(sMachineScale)) {
            config.setProperty("machine.scale", sMachineScale + ":" + comboValue(cboSerialScale.getSelectedItem()));
        } else {
            config.setProperty("machine.scale", sMachineScale);
        }
        dirty.setDirty(false);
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