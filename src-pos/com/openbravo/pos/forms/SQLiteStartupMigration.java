//    uniCenta oPOS  - Touch Friendly Point Of Sale
//    Copyright (c) 2009-2027 @vendese
//    http://
//
//    This file is part of uniCenta oPOS.
//
//    uniCenta oPOS is free software: you can redistribute it and/or modify
//    it under the terms of the GNU General Public License as published by
//    the Free Software Foundation, either version 3 of the License, or
//    (at your option) any later version.
//
//    uniCenta oPOS is distributed in the hope that it will be useful,
//    but WITHOUT ANY WARRANTY; without even the implied warranty of
//    MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
//    GNU General Public License for more details.
//
//    You should have received a copy of the GNU General Public License
//    along with uniCenta oPOS.  If not, see <http://www.gnu.org/licenses/>.

package com.openbravo.pos.forms;

import com.openbravo.data.gui.JMessageDialog;
import com.openbravo.data.gui.MessageInf;
import com.openbravo.data.loader.SQLiteSchemaMigrator;
import com.openbravo.data.loader.Session;
import java.awt.Component;
import java.sql.SQLException;

/**
 * Normaliza el esquema SQLite legacy al arrancar, aunque APPLICATIONS.VERSION
 * ya coincida con la version de la aplicacion.
 */
public final class SQLiteStartupMigration {

    private SQLiteStartupMigration() {
    }

    public static boolean normalizeIfNeeded(Component parent, Session session) {
        if (!"SQLite".equalsIgnoreCase(session.DB.getName())) {
            return true;
        }
        try {
            SQLiteSchemaMigrator.migrate(session.getConnection());
            return true;
        } catch (SQLException e) {
            JMessageDialog.showMessage(parent, new MessageInf(MessageInf.SGN_DANGER,
                    "No se pudo migrar el esquema SQLite a la version " + AppLocal.APP_VERSION
                            + ". Se recomienda restaurar la copia de seguridad de la base de datos: "
                            + e.getMessage(), e));
            session.close();
            return false;
        }
    }
}
