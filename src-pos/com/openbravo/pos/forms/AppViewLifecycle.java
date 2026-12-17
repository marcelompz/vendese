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
//    along with uniCenta oPOS.  If not, see <http://www.gnu.org/licenses/>

package com.openbravo.pos.forms;

import java.awt.Component;
import java.awt.Container;
import javax.swing.JPanel;

/**
 * Utilidad para el ciclo de vida de la vista de aplicacion (abrir/cerrar
 * tarjeta de usuario). Extraido de JRootApp.closeAppView().
 */
public final class AppViewLifecycle {

    private AppViewLifecycle() {
    }

    public static boolean deactivateAndClose(JPrincipalApp principalapp, JPanel notificatorPanel, Container cardContainer, Runnable onLoggedOut) {
        if (principalapp == null) {
            return true;
        } else if (!principalapp.deactivate()) {
            return false;
        } else {
            notificatorPanel.remove(principalapp.getNotificator());
            notificatorPanel.revalidate();
            notificatorPanel.repaint();
            cardContainer.remove((Component) principalapp);
            onLoggedOut.run();
            return true;
        }
    }
}
