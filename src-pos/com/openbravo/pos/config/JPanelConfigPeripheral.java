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

import com.openbravo.pos.forms.AppConfig;
import com.openbravo.pos.forms.AppLocal;
import java.awt.Component;
import java.util.ArrayList;
import java.util.List;
import javax.swing.*;

public class JPanelConfigPeripheral extends JPanel implements PanelConfig {

    private final List<PanelConfig> panels = new ArrayList<>();
    private JTabbedPane tabbedPane;

    public JPanelConfigPeripheral() {
        initComponents();
        initPanels();
    }

    private void initComponents() {
        setLayout(new BoxLayout(this, BoxLayout.Y_AXIS));
        setPreferredSize(new java.awt.Dimension(700, 400));

        tabbedPane = new JTabbedPane();
        tabbedPane.setFont(new java.awt.Font("Arial", 0, 12));
        tabbedPane.setPreferredSize(new java.awt.Dimension(700, 400));

        add(tabbedPane);
    }

    private void initPanels() {
        // Printer 1-6
        for (int i = 1; i <= 6; i++) {
            JPanelConfigPrinter printerPanel = new JPanelConfigPrinter(i);
            panels.add(printerPanel);
            String tabTitle = i == 1 
                ? AppLocal.getIntString("Label.MachinePrinter") 
                : AppLocal.getIntString("Label.MachinePrinter") + i;
            tabbedPane.addTab(tabTitle, printerPanel.getConfigComponent());
        }

        // Display
        JPanelConfigDisplay displayPanel = new JPanelConfigDisplay();
        panels.add(displayPanel);
        tabbedPane.addTab(AppLocal.getIntString("Label.MachineDisplay"), displayPanel.getConfigComponent());

        // Scale
        JPanelConfigScale scalePanel = new JPanelConfigScale();
        panels.add(scalePanel);
        tabbedPane.addTab(AppLocal.getIntString("label.scale"), scalePanel.getConfigComponent());

        // Scanner
        JPanelConfigScanner scannerPanel = new JPanelConfigScanner();
        panels.add(scannerPanel);
        tabbedPane.addTab(AppLocal.getIntString("label.scanner"), scannerPanel.getConfigComponent());

        // Reports Printer
        JPanelConfigReportsPrinter reportsPrinterPanel = new JPanelConfigReportsPrinter();
        panels.add(reportsPrinterPanel);
        tabbedPane.addTab(AppLocal.getIntString("label.reportsprinter"), reportsPrinterPanel.getConfigComponent());
    }

    @Override
    public void loadProperties(AppConfig config) {
        for (PanelConfig panel : panels) {
            panel.loadProperties(config);
        }
    }

    @Override
    public void saveProperties(AppConfig config) {
        for (PanelConfig panel : panels) {
            panel.saveProperties(config);
        }
    }

    @Override
    public boolean hasChanged() {
        for (PanelConfig panel : panels) {
            if (panel.hasChanged()) {
                return true;
            }
        }
        return false;
    }

    @Override
    public Component getConfigComponent() {
        return this;
    }
}