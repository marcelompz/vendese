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

package com.openbravo.pos.forms;

import com.openbravo.basic.BasicException;
import com.openbravo.data.gui.JMessageDialog;
import com.openbravo.data.gui.MessageInf;
import java.awt.Frame;
import java.util.Date;
import javax.swing.SwingUtilities;

/**
 * Servicio de apertura de caja en modo estricto (PLAN-APERTURA-CAJA).
 * Gestiona el dialogo de fondo inicial y la persistencia de datos de apertura.
 */
public class CashOpeningService {

    private final JRootApp app;
    private final DataLogicSystem dlSystem;

    public CashOpeningService(JRootApp app, DataLogicSystem dlSystem) {
        this.app = app;
        this.dlSystem = dlSystem;
    }

    /**
     * Decide si se requiere apertura de caja en modo estricto y el saldo sugerido.
     * Metodo estatico para pruebas unitarias sin dependencia de Swing ni de DataLogicSystem.
     * Recibe los valores ya resueltos por el caller.
     */
    public static CashOpeningDecision decide(String strictModeProperty, Date openingDate,
            Double lastCountedBalance) {
        if (isCashOpen(strictModeProperty, openingDate)) {
            return new CashOpeningDecision(false, 0.0);
        }
        double suggested = lastCountedBalance == null ? 0.0 : lastCountedBalance;
        return new CashOpeningDecision(true, suggested);
    }

    public static boolean isCashOpen(String strictModeProperty, Date openingDate) {
        return !"true".equals(strictModeProperty) || openingDate != null;
    }

    public boolean openIfRequired() throws BasicException {
        Date openingDate = dlSystem.findActiveCashOpening(app.getActiveCashIndex());
        Double lastCounted = null;
        if ("true".equals(app.getProperties().getProperty("till.cash.opening.suggest.previous"))) {
            try {
                lastCounted = dlSystem.findLastCountedBalance(app.getProperties().getHost());
            } catch (BasicException ignored) {
            }
        }
        CashOpeningDecision decision = decide(
            app.getProperties().getProperty("till.cash.opening.required"),
            openingDate,
            lastCounted);
        if (!decision.openRequired) {
            return true;
        }
        Frame parent = (Frame) SwingUtilities.getWindowAncestor(app);
        JDialogOpenCash dlg = new JDialogOpenCash(parent, decision.suggestedBalance);
        dlg.setVisible(true);
        if (!dlg.isConfirmed()) {
            JMessageDialog.showMessage(app, new MessageInf(MessageInf.SGN_NOTICE,
                    AppLocal.getIntString("message.cannotopenwithoutcash")));
            return false;
        }
        dlSystem.execUpdateCashOpening(
                new Object[] {
                    dlg.getOpeningBalance(),
                    new Date(),
                    "Sistema",
                    dlg.getNotes(),
                    app.getActiveCashIndex()
                });
        return true;
    }
}
