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

public class JPanelConfigScanner extends JPanel implements PanelConfig {

    private final DirtyManager dirty = new DirtyManager();

    private JLabel lblMachineScanner;
    private JComboBox<String> cboMachineScanner;
    private JLabel lblScannerPort;
    private JComboBox<String> cboSerialScanner;
    private JPanel pnlScannerParams;

    private static final List<String> SCANNER_TYPES = Arrays.asList(
        "Not defined", "scanpal2"
    );
    private static final List<String> SERIAL_PORTS = Arrays.asList(
        "COM1", "COM2", "COM3", "COM4", "COM5", "COM6", "COM7", "COM8",
        "/dev/ttyS0", "/dev/ttyS1", "/dev/ttyS2", "/dev/ttyS3", "/dev/ttyS4", "/dev/ttyS5"
    );

    public JPanelConfigScanner() {
        initComponents();
        initData();
    }

    private void initComponents() {
        setLayout(new BoxLayout(this, BoxLayout.Y_AXIS));
        setPreferredSize(new java.awt.Dimension(700, 400));

        lblMachineScanner = new JLabel();
        lblMachineScanner.setFont(new java.awt.Font("Arial", 0, 12));
        lblMachineScanner.setText(AppLocal.getIntString("label.scanner"));
        lblMachineScanner.setPreferredSize(new java.awt.Dimension(110, 25));

        cboMachineScanner = new JComboBox<>();
        cboMachineScanner.setFont(new java.awt.Font("Arial", 0, 14));
        cboMachineScanner.setCursor(new java.awt.Cursor(java.awt.Cursor.DEFAULT_CURSOR));
        cboMachineScanner.setPreferredSize(new java.awt.Dimension(200, 23));
        cboMachineScanner.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent e) {
                onMachineScannerChanged();
            }
        });

        lblScannerPort = new JLabel();
        lblScannerPort.setFont(new java.awt.Font("Arial", 0, 12));
        lblScannerPort.setText(AppLocal.getIntString("label.machineprinterport"));
        lblScannerPort.setPreferredSize(new java.awt.Dimension(50, 25));

        cboSerialScanner = new JComboBox<>();
        cboSerialScanner.setEditable(true);
        cboSerialScanner.setFont(new java.awt.Font("Arial", 0, 12));
        cboSerialScanner.setPreferredSize(new java.awt.Dimension(100, 23));

        pnlScannerParams = new JPanel();
        pnlScannerParams.setLayout(new CardLayout());
        pnlScannerParams.add(new JPanel(), "empty");
        pnlScannerParams.add(createCommPanel(), "comm");

        GroupLayout layout = new GroupLayout(this);
        this.setLayout(layout);
        layout.setHorizontalGroup(
            layout.createParallelGroup(GroupLayout.Alignment.LEADING)
            .addGroup(layout.createSequentialGroup()
                .addContainerGap()
                .addGroup(layout.createParallelGroup(GroupLayout.Alignment.LEADING)
                    .addGroup(layout.createSequentialGroup()
                        .addComponent(lblMachineScanner, GroupLayout.PREFERRED_SIZE, GroupLayout.DEFAULT_SIZE, GroupLayout.PREFERRED_SIZE)
                        .addPreferredGap(LayoutStyle.ComponentPlacement.RELATED)
                        .addComponent(cboMachineScanner, GroupLayout.PREFERRED_SIZE, GroupLayout.DEFAULT_SIZE, GroupLayout.PREFERRED_SIZE))
                    .addComponent(pnlScannerParams, GroupLayout.PREFERRED_SIZE, GroupLayout.DEFAULT_SIZE, GroupLayout.PREFERRED_SIZE))
                .addContainerGap())
        );
        layout.setVerticalGroup(
            layout.createParallelGroup(GroupLayout.Alignment.LEADING)
            .addGroup(layout.createSequentialGroup()
                .addContainerGap()
                .addGroup(layout.createParallelGroup(GroupLayout.Alignment.BASELINE)
                    .addComponent(lblMachineScanner, GroupLayout.PREFERRED_SIZE, GroupLayout.DEFAULT_SIZE, GroupLayout.PREFERRED_SIZE)
                    .addComponent(cboMachineScanner, GroupLayout.PREFERRED_SIZE, GroupLayout.DEFAULT_SIZE, GroupLayout.PREFERRED_SIZE))
                .addPreferredGap(LayoutStyle.ComponentPlacement.RELATED)
                .addComponent(pnlScannerParams, GroupLayout.PREFERRED_SIZE, GroupLayout.DEFAULT_SIZE, GroupLayout.PREFERRED_SIZE)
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
                .addComponent(lblScannerPort, GroupLayout.PREFERRED_SIZE, GroupLayout.DEFAULT_SIZE, GroupLayout.PREFERRED_SIZE)
                .addPreferredGap(LayoutStyle.ComponentPlacement.UNRELATED)
                .addComponent(cboSerialScanner, GroupLayout.PREFERRED_SIZE, GroupLayout.DEFAULT_SIZE, GroupLayout.PREFERRED_SIZE)
                .addContainerGap(54, Short.MAX_VALUE))
        );
        layout.setVerticalGroup(
            layout.createParallelGroup(GroupLayout.Alignment.LEADING)
            .addGroup(layout.createSequentialGroup()
                .addGroup(layout.createParallelGroup(GroupLayout.Alignment.BASELINE)
                    .addComponent(lblScannerPort, GroupLayout.PREFERRED_SIZE, GroupLayout.DEFAULT_SIZE, GroupLayout.PREFERRED_SIZE)
                    .addComponent(cboSerialScanner, GroupLayout.PREFERRED_SIZE, GroupLayout.DEFAULT_SIZE, GroupLayout.PREFERRED_SIZE))
                .addGap(0, 0, 0))
        );
        return panel;
    }

    private void initData() {
        for (String type : SCANNER_TYPES) {
            cboMachineScanner.addItem(type);
        }
        for (String port : SERIAL_PORTS) {
            cboSerialScanner.addItem(port);
        }

        cboMachineScanner.addActionListener(dirty);
        cboSerialScanner.addActionListener(dirty);
    }

    private void onMachineScannerChanged() {
        CardLayout cl = (CardLayout) pnlScannerParams.getLayout();
        String selected = (String) cboMachineScanner.getSelectedItem();
        if ("scanpal2".equals(selected)) {
            cl.show(pnlScannerParams, "comm");
        } else {
            cl.show(pnlScannerParams, "empty");
        }
    }

    private String comboValue(Object value) {
        return value == null ? "" : value.toString();
    }

    @Override
    public void loadProperties(AppConfig config) {
        StringParser p = new StringParser(config.getProperty("machine.scanner"));
        String sparam = p.nextToken(':');
        cboMachineScanner.setSelectedItem(sparam);
        if ("scanpal2".equals(sparam)) {
            cboSerialScanner.setSelectedItem(p.nextToken(','));
        }
        onMachineScannerChanged();
        dirty.setDirty(false);
    }

    @Override
    public void saveProperties(AppConfig config) {
        String sMachineScanner = comboValue(cboMachineScanner.getSelectedItem());
        if ("scanpal2".equals(sMachineScanner)) {
            config.setProperty("machine.scanner", sMachineScanner + ":" + comboValue(cboSerialScanner.getSelectedItem()));
        } else {
            config.setProperty("machine.scanner", sMachineScanner);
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