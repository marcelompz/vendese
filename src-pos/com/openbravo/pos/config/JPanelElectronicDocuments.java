//    vendese - Touch Friendly Point Of Sale
//    This file is part of vendese (GPLv3). See LICENSE.md.
package com.openbravo.pos.config;

import com.openbravo.data.user.DirtyManager;
import com.openbravo.pos.forms.AppConfig;
import java.awt.Component;
import javax.swing.JPanel;

public class JPanelElectronicDocuments extends JPanel implements PanelConfig {
    private final DirtyManager dirty = new DirtyManager();

    public JPanelElectronicDocuments() {
        // Placeholder: electronic documents listing will be implemented in a follow-up.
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
