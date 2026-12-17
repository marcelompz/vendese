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
import com.openbravo.pos.util.ReportUtils;
import com.openbravo.pos.util.StringParser;
import java.awt.CardLayout;
import java.awt.Component;
import java.util.Arrays;
import java.util.List;
import javax.swing.*;
import javax.swing.GroupLayout;
import javax.swing.LayoutStyle;

public class JPanelConfigPrinter extends JPanel implements PanelConfig {

    private final int printerIndex;
    private final String configKey;
    private final String labelKey;
    private final DirtyManager dirty = new DirtyManager();
    private ParametersConfig printerParams;

    private JLabel lblMachinePrinter;
    private JComboBox<String> cboMachinePrinter;
    private JLabel lblConnPrinter;
    private JComboBox<String> cboConnPrinter;
    private JLabel lblPrinterPort;
    private JComboBox<String> cboSerialPrinter;
    private JPanel pnlPrinterParams;
    private JPanel pnlEmpty;
    private JPanel pnlComm;
    private JPanel pnlJavaPOS;
    private JLabel lblJPOSPrinter;
    private JTextField txtJPOSPrinter;
    private JLabel lblJPOSDrawer;
    private JTextField txtJPOSDrawer;

    private static final List<String> PRINTER_TYPES = Arrays.asList(
        "Not defined", "screen", "printer", "epson", "tmu220", "star", 
        "ODP1000", "ithaca", "surepos", "plain", "javapos"
    );
    private static final List<String> CONN_TYPES = Arrays.asList("serial", "file");
    private static final List<String> SERIAL_PORTS = Arrays.asList(
        "COM1", "COM2", "COM3", "COM4", "COM5", "COM6", "COM7", "COM8",
        "LPT1", "/dev/ttyS0", "/dev/ttyS1", "/dev/ttyS2", "/dev/ttyS3", "/dev/ttyS4", "/dev/ttyS5"
    );

    public JPanelConfigPrinter(int printerIndex) {
        this.printerIndex = printerIndex;
        this.configKey = printerIndex == 1 ? "machine.printer" : "machine.printer." + printerIndex;
        this.labelKey = printerIndex == 1 ? "Label.MachinePrinter" : "Label.MachinePrinter" + printerIndex;
        initComponents();
        initData();
    }

    private void initComponents() {
        setLayout(new BoxLayout(this, BoxLayout.Y_AXIS));
        setPreferredSize(new java.awt.Dimension(700, 400));

        lblMachinePrinter = new JLabel();
        lblMachinePrinter.setFont(new java.awt.Font("Arial", 0, 12));
        lblMachinePrinter.setText(AppLocal.getIntString(labelKey));
        lblMachinePrinter.setPreferredSize(new java.awt.Dimension(110, 25));

        cboMachinePrinter = new JComboBox<>();
        cboMachinePrinter.setFont(new java.awt.Font("Arial", 0, 14));
        cboMachinePrinter.setCursor(new java.awt.Cursor(java.awt.Cursor.DEFAULT_CURSOR));
        cboMachinePrinter.setPreferredSize(new java.awt.Dimension(200, 23));
        cboMachinePrinter.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent e) {
                onMachinePrinterChanged();
            }
        });

        lblConnPrinter = new JLabel();
        lblConnPrinter.setFont(new java.awt.Font("Arial", 0, 12));
        lblConnPrinter.setText(AppLocal.getIntString("label.machinedisplayconn"));
        lblConnPrinter.setPreferredSize(new java.awt.Dimension(50, 25));

        cboConnPrinter = new JComboBox<>();
        cboConnPrinter.setFont(new java.awt.Font("Arial", 0, 12));
        cboConnPrinter.setPreferredSize(new java.awt.Dimension(100, 23));

        lblPrinterPort = new JLabel();
        lblPrinterPort.setFont(new java.awt.Font("Arial", 0, 12));
        lblPrinterPort.setText(AppLocal.getIntString("label.machineprinterport"));
        lblPrinterPort.setPreferredSize(new java.awt.Dimension(50, 25));

        cboSerialPrinter = new JComboBox<>();
        cboSerialPrinter.setEditable(true);
        cboSerialPrinter.setFont(new java.awt.Font("Arial", 0, 12));
        cboSerialPrinter.setPreferredSize(new java.awt.Dimension(100, 23));

        pnlPrinterParams = new JPanel();
        pnlPrinterParams.setPreferredSize(new java.awt.Dimension(200, 25));
        pnlPrinterParams.setLayout(new CardLayout());

        pnlEmpty = new JPanel();
        pnlEmpty.setPreferredSize(new java.awt.Dimension(10, 25));
        pnlPrinterParams.add(pnlEmpty, "empty");

        pnlComm = new JPanel();
        GroupLayout commLayout = new GroupLayout(pnlComm);
        pnlComm.setLayout(commLayout);
        commLayout.setHorizontalGroup(
            commLayout.createParallelGroup(GroupLayout.Alignment.LEADING)
            .addGroup(commLayout.createSequentialGroup()
                .addContainerGap()
                .addComponent(lblConnPrinter, GroupLayout.PREFERRED_SIZE, GroupLayout.DEFAULT_SIZE, GroupLayout.PREFERRED_SIZE)
                .addPreferredGap(LayoutStyle.ComponentPlacement.UNRELATED)
                .addComponent(cboConnPrinter, GroupLayout.PREFERRED_SIZE, GroupLayout.DEFAULT_SIZE, GroupLayout.PREFERRED_SIZE)
                .addPreferredGap(LayoutStyle.ComponentPlacement.UNRELATED)
                .addComponent(lblPrinterPort, GroupLayout.PREFERRED_SIZE, GroupLayout.DEFAULT_SIZE, GroupLayout.PREFERRED_SIZE)
                .addPreferredGap(LayoutStyle.ComponentPlacement.UNRELATED)
                .addComponent(cboSerialPrinter, GroupLayout.PREFERRED_SIZE, GroupLayout.DEFAULT_SIZE, GroupLayout.PREFERRED_SIZE)
                .addContainerGap(54, Short.MAX_VALUE))
        );
        commLayout.setVerticalGroup(
            commLayout.createParallelGroup(GroupLayout.Alignment.LEADING)
            .addGroup(commLayout.createSequentialGroup()
                .addGroup(commLayout.createParallelGroup(GroupLayout.Alignment.BASELINE)
                    .addComponent(cboConnPrinter, GroupLayout.PREFERRED_SIZE, GroupLayout.DEFAULT_SIZE, GroupLayout.PREFERRED_SIZE)
                    .addComponent(lblPrinterPort, GroupLayout.PREFERRED_SIZE, GroupLayout.DEFAULT_SIZE, GroupLayout.PREFERRED_SIZE)
                    .addComponent(cboSerialPrinter, GroupLayout.PREFERRED_SIZE, GroupLayout.DEFAULT_SIZE, GroupLayout.PREFERRED_SIZE)
                    .addComponent(lblConnPrinter, GroupLayout.PREFERRED_SIZE, GroupLayout.DEFAULT_SIZE, GroupLayout.PREFERRED_SIZE))
                .addGap(0, 0, 0))
        );
        pnlPrinterParams.add(pnlComm, "comm");

        pnlJavaPOS = new JPanel();
        lblJPOSPrinter = new JLabel();
        lblJPOSPrinter.setFont(new java.awt.Font("Arial", 0, 12));
        lblJPOSPrinter.setText(AppLocal.getIntString("label.javapos.printer"));
        lblJPOSPrinter.setPreferredSize(new java.awt.Dimension(50, 25));

        txtJPOSPrinter = new JTextField();
        txtJPOSPrinter.setFont(new java.awt.Font("Arial", 0, 12));
        txtJPOSPrinter.setPreferredSize(new java.awt.Dimension(120, 25));

        lblJPOSDrawer = new JLabel();
        lblJPOSDrawer.setFont(new java.awt.Font("Arial", 0, 12));
        lblJPOSDrawer.setText(AppLocal.getIntString("label.javapos.drawer"));
        lblJPOSDrawer.setPreferredSize(new java.awt.Dimension(50, 25));

        txtJPOSDrawer = new JTextField();
        txtJPOSDrawer.setFont(new java.awt.Font("Arial", 0, 12));
        txtJPOSDrawer.setPreferredSize(new java.awt.Dimension(120, 25));

        GroupLayout javaposLayout = new GroupLayout(pnlJavaPOS);
        pnlJavaPOS.setLayout(javaposLayout);
        javaposLayout.setHorizontalGroup(
            javaposLayout.createParallelGroup(GroupLayout.Alignment.LEADING)
            .addGroup(javaposLayout.createSequentialGroup()
                .addContainerGap()
                .addComponent(lblJPOSPrinter, GroupLayout.PREFERRED_SIZE, GroupLayout.DEFAULT_SIZE, GroupLayout.PREFERRED_SIZE)
                .addPreferredGap(LayoutStyle.ComponentPlacement.UNRELATED)
                .addComponent(txtJPOSPrinter, GroupLayout.PREFERRED_SIZE, GroupLayout.DEFAULT_SIZE, GroupLayout.PREFERRED_SIZE)
                .addPreferredGap(LayoutStyle.ComponentPlacement.UNRELATED)
                .addComponent(lblJPOSDrawer, GroupLayout.PREFERRED_SIZE, GroupLayout.DEFAULT_SIZE, GroupLayout.PREFERRED_SIZE)
                .addPreferredGap(LayoutStyle.ComponentPlacement.UNRELATED)
                .addComponent(txtJPOSDrawer, GroupLayout.PREFERRED_SIZE, GroupLayout.DEFAULT_SIZE, GroupLayout.PREFERRED_SIZE)
                .addContainerGap(14, Short.MAX_VALUE))
        );
        javaposLayout.setVerticalGroup(
            javaposLayout.createParallelGroup(GroupLayout.Alignment.LEADING)
            .addGroup(javaposLayout.createSequentialGroup()
                .addGroup(javaposLayout.createParallelGroup(GroupLayout.Alignment.BASELINE)
                    .addComponent(txtJPOSPrinter, GroupLayout.PREFERRED_SIZE, GroupLayout.DEFAULT_SIZE, GroupLayout.PREFERRED_SIZE)
                    .addComponent(lblJPOSDrawer, GroupLayout.PREFERRED_SIZE, GroupLayout.DEFAULT_SIZE, GroupLayout.PREFERRED_SIZE)
                    .addComponent(txtJPOSDrawer, GroupLayout.PREFERRED_SIZE, GroupLayout.DEFAULT_SIZE, GroupLayout.PREFERRED_SIZE)
                    .addComponent(lblJPOSPrinter, GroupLayout.PREFERRED_SIZE, GroupLayout.DEFAULT_SIZE, GroupLayout.PREFERRED_SIZE))
                .addGap(0, 0, 0))
        );
        pnlPrinterParams.add(pnlJavaPOS, "javapos");

        GroupLayout layout = new GroupLayout(this);
        this.setLayout(layout);
        layout.setHorizontalGroup(
            layout.createParallelGroup(GroupLayout.Alignment.LEADING)
            .addGroup(layout.createSequentialGroup()
                .addContainerGap()
                .addGroup(layout.createParallelGroup(GroupLayout.Alignment.LEADING)
                    .addGroup(layout.createSequentialGroup()
                        .addComponent(lblMachinePrinter, GroupLayout.PREFERRED_SIZE, GroupLayout.DEFAULT_SIZE, GroupLayout.PREFERRED_SIZE)
                        .addPreferredGap(LayoutStyle.ComponentPlacement.RELATED)
                        .addComponent(cboMachinePrinter, GroupLayout.PREFERRED_SIZE, GroupLayout.DEFAULT_SIZE, GroupLayout.PREFERRED_SIZE))
                    .addComponent(pnlPrinterParams, GroupLayout.PREFERRED_SIZE, GroupLayout.DEFAULT_SIZE, GroupLayout.PREFERRED_SIZE))
                .addContainerGap())
        );
        layout.setVerticalGroup(
            layout.createParallelGroup(GroupLayout.Alignment.LEADING)
            .addGroup(layout.createSequentialGroup()
                .addContainerGap()
                .addGroup(layout.createParallelGroup(GroupLayout.Alignment.BASELINE)
                    .addComponent(lblMachinePrinter, GroupLayout.PREFERRED_SIZE, GroupLayout.DEFAULT_SIZE, GroupLayout.PREFERRED_SIZE)
                    .addComponent(cboMachinePrinter, GroupLayout.PREFERRED_SIZE, GroupLayout.DEFAULT_SIZE, GroupLayout.PREFERRED_SIZE))
                .addPreferredGap(LayoutStyle.ComponentPlacement.RELATED)
                .addComponent(pnlPrinterParams, GroupLayout.PREFERRED_SIZE, GroupLayout.DEFAULT_SIZE, GroupLayout.PREFERRED_SIZE)
                .addContainerGap())
        );
    }

    private void initData() {
        String[] printernames = ReportUtils.getPrintNames();

        for (String type : PRINTER_TYPES) {
            cboMachinePrinter.addItem(type);
        }
        for (String type : CONN_TYPES) {
            cboConnPrinter.addItem(type);
        }
        for (String port : SERIAL_PORTS) {
            cboSerialPrinter.addItem(port);
        }

        printerParams = new ParametersPrinter(printernames);
        printerParams.addDirtyManager(dirty);
        pnlPrinterParams.add(printerParams.getComponent(), "printer");

        cboMachinePrinter.addActionListener(dirty);
        cboConnPrinter.addActionListener(dirty);
        cboSerialPrinter.addActionListener(dirty);
        txtJPOSPrinter.getDocument().addDocumentListener(dirty);
        txtJPOSDrawer.getDocument().addDocumentListener(dirty);
    }

    private void onMachinePrinterChanged() {
        CardLayout cl = (CardLayout) pnlPrinterParams.getLayout();
        String selected = (String) cboMachinePrinter.getSelectedItem();
        if ("javapos".equals(selected)) {
            cl.show(pnlPrinterParams, "javapos");
        } else if ("printer".equals(selected)) {
            cl.show(pnlPrinterParams, "printer");
        } else if ("serial".equals(selected) || "file".equals(selected)) {
            cl.show(pnlPrinterParams, "comm");
        } else {
            cl.show(pnlPrinterParams, "empty");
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
        StringParser p = new StringParser(config.getProperty(configKey));
        String sparam = unifySerialInterface(p.nextToken(':'));

        switch (sparam) {
            case "serial":
            case "file":
                cboMachinePrinter.setSelectedItem("epson");
                cboConnPrinter.setSelectedItem(sparam);
                cboSerialPrinter.setSelectedItem(p.nextToken(','));
                break;
            case "javapos":
                cboMachinePrinter.setSelectedItem(sparam);
                txtJPOSPrinter.setText(p.nextToken(','));
                txtJPOSDrawer.setText(p.nextToken(','));
                break;
            case "printer":
                cboMachinePrinter.setSelectedItem(sparam);
                printerParams.setParameters(p);
                break;
            default:
                cboMachinePrinter.setSelectedItem(sparam);
                cboConnPrinter.setSelectedItem(unifySerialInterface(p.nextToken(',')));
                cboSerialPrinter.setSelectedItem(p.nextToken(','));
                break;
        }
        onMachinePrinterChanged();
        dirty.setDirty(false);
    }

    @Override
    public void saveProperties(AppConfig config) {
        String sMachinePrinter = comboValue(cboMachinePrinter.getSelectedItem());
        switch (sMachinePrinter) {
            case "epson":
            case "tmu220":
            case "star":
            case "ODP1000":
            case "ithaca":
            case "surepos":
                config.setProperty(configKey, sMachinePrinter + ":" + comboValue(cboConnPrinter.getSelectedItem()) + "," + comboValue(cboSerialPrinter.getSelectedItem()));
                break;
            case "javapos":
                config.setProperty(configKey, sMachinePrinter + ":" + txtJPOSPrinter.getText() + "," + txtJPOSDrawer.getText());
                break;
            case "printer":
                config.setProperty(configKey, sMachinePrinter + ":" + printerParams.getParameters());
                break;
            default:
                config.setProperty(configKey, sMachinePrinter);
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