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
import javax.swing.GroupLayout;
import javax.swing.LayoutStyle;

public class JPanelConfigDisplay extends JPanel implements PanelConfig {

    private final DirtyManager dirty = new DirtyManager();

    private JLabel lblMachineDisplay;
    private JComboBox<String> cboMachineDisplay;
    private JLabel lblConnDisplay;
    private JComboBox<String> cboConnDisplay;
    private JLabel lblDisplayPort;
    private JComboBox<String> cboSerialDisplay;
    private JPanel pnlDisplayParams;
    private JPanel pnlEmpty;
    private JPanel pnlComm;
    private JPanel pnlJavaPOS;
    private JLabel lblJPOSName;
    private JTextField txtJPOSName;

    private static final List<String> DISPLAY_TYPES = Arrays.asList(
        "Not defined", "screen", "window", "javapos", "epson", "ld200", "surepos"
    );
    private static final List<String> CONN_TYPES = Arrays.asList("serial", "file");
    private static final List<String> SERIAL_PORTS = Arrays.asList(
        "COM1", "COM2", "COM3", "COM4", "COM5", "COM6", "COM7", "COM8",
        "LPT1", "/dev/ttyS0", "/dev/ttyS1", "/dev/ttyS2", "/dev/ttyS3", "/dev/ttyS4", "/dev/ttyS5"
    );

    public JPanelConfigDisplay() {
        initComponents();
        initData();
    }

    private void initComponents() {
        setLayout(new BoxLayout(this, BoxLayout.Y_AXIS));
        setPreferredSize(new java.awt.Dimension(700, 400));

        lblMachineDisplay = new JLabel();
        lblMachineDisplay.setFont(new java.awt.Font("Arial", 0, 12));
        lblMachineDisplay.setText(AppLocal.getIntString("Label.MachineDisplay"));
        lblMachineDisplay.setPreferredSize(new java.awt.Dimension(110, 25));

        cboMachineDisplay = new JComboBox<>();
        cboMachineDisplay.setFont(new java.awt.Font("Arial", 0, 14));
        cboMachineDisplay.setCursor(new java.awt.Cursor(java.awt.Cursor.DEFAULT_CURSOR));
        cboMachineDisplay.setPreferredSize(new java.awt.Dimension(200, 23));
        cboMachineDisplay.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent e) {
                onMachineDisplayChanged();
            }
        });

        lblConnDisplay = new JLabel();
        lblConnDisplay.setFont(new java.awt.Font("Arial", 0, 12));
        lblConnDisplay.setText(AppLocal.getIntString("label.machinedisplayconn"));
        lblConnDisplay.setPreferredSize(new java.awt.Dimension(50, 25));

        cboConnDisplay = new JComboBox<>();
        cboConnDisplay.setFont(new java.awt.Font("Arial", 0, 12));
        cboConnDisplay.setPreferredSize(new java.awt.Dimension(100, 23));

        lblDisplayPort = new JLabel();
        lblDisplayPort.setFont(new java.awt.Font("Arial", 0, 12));
        lblDisplayPort.setText(AppLocal.getIntString("label.machinedisplayport"));
        lblDisplayPort.setPreferredSize(new java.awt.Dimension(50, 25));

        cboSerialDisplay = new JComboBox<>();
        cboSerialDisplay.setEditable(true);
        cboSerialDisplay.setFont(new java.awt.Font("Arial", 0, 12));
        cboSerialDisplay.setPreferredSize(new java.awt.Dimension(100, 23));

        pnlDisplayParams = new JPanel();
        pnlDisplayParams.setPreferredSize(new java.awt.Dimension(200, 25));
        pnlDisplayParams.setLayout(new CardLayout());

        pnlEmpty = new JPanel();
        pnlEmpty.setPreferredSize(new java.awt.Dimension(10, 25));
        pnlDisplayParams.add(pnlEmpty, "empty");

        pnlComm = new JPanel();
        GroupLayout commLayout = new GroupLayout(pnlComm);
        pnlComm.setLayout(commLayout);
        commLayout.setHorizontalGroup(
            commLayout.createParallelGroup(GroupLayout.Alignment.LEADING)
            .addGroup(commLayout.createSequentialGroup()
                .addContainerGap()
                .addComponent(lblConnDisplay, GroupLayout.PREFERRED_SIZE, GroupLayout.DEFAULT_SIZE, GroupLayout.PREFERRED_SIZE)
                .addPreferredGap(LayoutStyle.ComponentPlacement.UNRELATED)
                .addComponent(cboConnDisplay, GroupLayout.PREFERRED_SIZE, GroupLayout.DEFAULT_SIZE, GroupLayout.PREFERRED_SIZE)
                .addPreferredGap(LayoutStyle.ComponentPlacement.UNRELATED)
                .addComponent(lblDisplayPort, GroupLayout.PREFERRED_SIZE, GroupLayout.DEFAULT_SIZE, GroupLayout.PREFERRED_SIZE)
                .addPreferredGap(LayoutStyle.ComponentPlacement.UNRELATED)
                .addComponent(cboSerialDisplay, GroupLayout.PREFERRED_SIZE, GroupLayout.DEFAULT_SIZE, GroupLayout.PREFERRED_SIZE)
                .addContainerGap(54, Short.MAX_VALUE))
        );
        commLayout.setVerticalGroup(
            commLayout.createParallelGroup(GroupLayout.Alignment.LEADING)
            .addGroup(commLayout.createSequentialGroup()
                .addGroup(commLayout.createParallelGroup(GroupLayout.Alignment.BASELINE)
                    .addComponent(cboConnDisplay, GroupLayout.PREFERRED_SIZE, GroupLayout.DEFAULT_SIZE, GroupLayout.PREFERRED_SIZE)
                    .addComponent(lblDisplayPort, GroupLayout.PREFERRED_SIZE, GroupLayout.DEFAULT_SIZE, GroupLayout.PREFERRED_SIZE)
                    .addComponent(cboSerialDisplay, GroupLayout.PREFERRED_SIZE, GroupLayout.DEFAULT_SIZE, GroupLayout.PREFERRED_SIZE)
                    .addComponent(lblConnDisplay, GroupLayout.PREFERRED_SIZE, GroupLayout.DEFAULT_SIZE, GroupLayout.PREFERRED_SIZE))
                .addGap(0, 0, 0))
        );
        pnlDisplayParams.add(pnlComm, "comm");

        pnlJavaPOS = new JPanel();
        lblJPOSName = new JLabel();
        lblJPOSName.setFont(new java.awt.Font("Arial", 0, 12));
        lblJPOSName.setText(AppLocal.getIntString("Label.Name"));
        lblJPOSName.setPreferredSize(new java.awt.Dimension(50, 25));

        txtJPOSName = new JTextField();
        txtJPOSName.setFont(new java.awt.Font("Arial", 0, 12));
        txtJPOSName.setPreferredSize(new java.awt.Dimension(120, 25));
        txtJPOSName.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent e) {
            }
        });

        GroupLayout javaposLayout = new GroupLayout(pnlJavaPOS);
        pnlJavaPOS.setLayout(javaposLayout);
        javaposLayout.setHorizontalGroup(
            javaposLayout.createParallelGroup(GroupLayout.Alignment.LEADING)
            .addGroup(javaposLayout.createSequentialGroup()
                .addContainerGap()
                .addComponent(lblJPOSName, GroupLayout.PREFERRED_SIZE, GroupLayout.DEFAULT_SIZE, GroupLayout.PREFERRED_SIZE)
                .addPreferredGap(LayoutStyle.ComponentPlacement.UNRELATED)
                .addComponent(txtJPOSName, GroupLayout.PREFERRED_SIZE, GroupLayout.DEFAULT_SIZE, GroupLayout.PREFERRED_SIZE)
                .addContainerGap(204, Short.MAX_VALUE))
        );
        javaposLayout.setVerticalGroup(
            javaposLayout.createParallelGroup(GroupLayout.Alignment.LEADING)
            .addGroup(javaposLayout.createSequentialGroup()
                .addGroup(javaposLayout.createParallelGroup(GroupLayout.Alignment.BASELINE)
                    .addComponent(txtJPOSName, GroupLayout.PREFERRED_SIZE, GroupLayout.DEFAULT_SIZE, GroupLayout.PREFERRED_SIZE)
                    .addComponent(lblJPOSName, GroupLayout.PREFERRED_SIZE, GroupLayout.DEFAULT_SIZE, GroupLayout.PREFERRED_SIZE))
                .addGap(0, 0, 0))
        );
        pnlDisplayParams.add(pnlJavaPOS, "javapos");

        GroupLayout layout = new GroupLayout(this);
        this.setLayout(layout);
        layout.setHorizontalGroup(
            layout.createParallelGroup(GroupLayout.Alignment.LEADING)
            .addGroup(layout.createSequentialGroup()
                .addContainerGap()
                .addGroup(layout.createParallelGroup(GroupLayout.Alignment.LEADING)
                    .addGroup(layout.createSequentialGroup()
                        .addComponent(lblMachineDisplay, GroupLayout.PREFERRED_SIZE, GroupLayout.DEFAULT_SIZE, GroupLayout.PREFERRED_SIZE)
                        .addPreferredGap(LayoutStyle.ComponentPlacement.RELATED)
                        .addComponent(cboMachineDisplay, GroupLayout.PREFERRED_SIZE, GroupLayout.DEFAULT_SIZE, GroupLayout.PREFERRED_SIZE))
                    .addComponent(pnlDisplayParams, GroupLayout.PREFERRED_SIZE, GroupLayout.DEFAULT_SIZE, GroupLayout.PREFERRED_SIZE))
                .addContainerGap())
        );
        layout.setVerticalGroup(
            layout.createParallelGroup(GroupLayout.Alignment.LEADING)
            .addGroup(layout.createSequentialGroup()
                .addContainerGap()
                .addGroup(layout.createParallelGroup(GroupLayout.Alignment.BASELINE)
                    .addComponent(lblMachineDisplay, GroupLayout.PREFERRED_SIZE, GroupLayout.DEFAULT_SIZE, GroupLayout.PREFERRED_SIZE)
                    .addComponent(cboMachineDisplay, GroupLayout.PREFERRED_SIZE, GroupLayout.DEFAULT_SIZE, GroupLayout.PREFERRED_SIZE))
                .addPreferredGap(LayoutStyle.ComponentPlacement.RELATED)
                .addComponent(pnlDisplayParams, GroupLayout.PREFERRED_SIZE, GroupLayout.DEFAULT_SIZE, GroupLayout.PREFERRED_SIZE)
                .addContainerGap())
        );
    }

    private void initData() {
        for (String type : DISPLAY_TYPES) {
            cboMachineDisplay.addItem(type);
        }
        for (String type : CONN_TYPES) {
            cboConnDisplay.addItem(type);
        }
        for (String port : SERIAL_PORTS) {
            cboSerialDisplay.addItem(port);
        }

        cboMachineDisplay.addActionListener(dirty);
        cboConnDisplay.addActionListener(dirty);
        cboSerialDisplay.addActionListener(dirty);
        txtJPOSName.getDocument().addDocumentListener(dirty);
    }

    private void onMachineDisplayChanged() {
        CardLayout cl = (CardLayout) pnlDisplayParams.getLayout();
        String selected = (String) cboMachineDisplay.getSelectedItem();
        if ("javapos".equals(selected)) {
            cl.show(pnlDisplayParams, "javapos");
        } else if ("serial".equals(selected) || "file".equals(selected)) {
            cl.show(pnlDisplayParams, "comm");
        } else {
            cl.show(pnlDisplayParams, "empty");
        }
    }

    private String unifySerialInterface(String sparam) {
        return "rxtx".equals(sparam) ? "serial" : sparam;
    }

    private String comboValue(Object value) {
        return value == null ? "" : value.toString();
    }

    @Override
    public void loadProperties(AppConfig config) {
        StringParser p = new StringParser(config.getProperty("machine.display"));
        String sparam = unifySerialInterface(p.nextToken(':'));

        switch (sparam) {
            case "serial":
            case "file":
                cboMachineDisplay.setSelectedItem("epson");
                cboConnDisplay.setSelectedItem(sparam);
                cboSerialDisplay.setSelectedItem(p.nextToken(','));
                break;
            case "javapos":
                cboMachineDisplay.setSelectedItem(sparam);
                txtJPOSName.setText(p.nextToken(','));
                break;
            default:
                cboMachineDisplay.setSelectedItem(sparam);
                cboConnDisplay.setSelectedItem(unifySerialInterface(p.nextToken(',')));
                cboSerialDisplay.setSelectedItem(p.nextToken(','));
                break;
        }
        onMachineDisplayChanged();
        dirty.setDirty(false);
    }

    @Override
    public void saveProperties(AppConfig config) {
        String sMachineDisplay = comboValue(cboMachineDisplay.getSelectedItem());
        switch (sMachineDisplay) {
            case "epson":
            case "ld200":
            case "surepos":
                config.setProperty("machine.display", sMachineDisplay + ":" + comboValue(cboConnDisplay.getSelectedItem()) + "," + comboValue(cboSerialDisplay.getSelectedItem()));
                break;
            case "javapos":
                config.setProperty("machine.display", sMachineDisplay + ":" + txtJPOSName.getText());
                break;
            default:
                config.setProperty("machine.display", sMachineDisplay);
                break;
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