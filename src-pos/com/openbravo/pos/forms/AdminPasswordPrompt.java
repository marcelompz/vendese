//    vendese - Touch Friendly Point Of Sale
//    Copyright (c) 2026 Marcelo Pesallaccia (@vendese)
//    Basado en uniCenta oPOS, por Jack Gerrard (GPL v3).
//
//    This file is part of vendese and is distributed under the terms of the
//    GNU General Public License as published by the Free Software Foundation,
//    either version 3 of the License, or (at your option) any later version.
//
//    vendese is distributed in the hope that it will be useful,
//    but WITHOUT ANY WARRANTY; without even the implied warranty of
//    MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
//    GNU General Public License for more details.
//
//    You should have received a copy of the GNU General Public License
//    along with vendese.  If not, see <http://www.gnu.org/licenses/>.

package com.openbravo.pos.forms;

import com.openbravo.pos.util.PasswordHasher;
import javax.swing.JOptionPane;

/**
 * First-run warning: when the Administrator (role "0") signs in with the
 * empty seed password, offer to open the Users panel to assign one.
 * Extracted from JRootApp to respect its line budget (ArchitectureBudgetTest).
 * Fase 3b-ii of PLAN-AJUSTES-2026-12-15.
 */
public final class AdminPasswordPrompt {

    private AdminPasswordPrompt() {
    }

    /**
     * @param owner     login window used as dialog parent
     * @param principal main application view to navigate when accepted
     * @param user      just authenticated user
     */
    public static void promptIfNeeded(JRootApp owner, JPrincipalApp principal, AppUser user) {
        if (principal == null || !requiresAdministratorPassword(user)) {
            return;
        }
        int option = JOptionPane.showConfirmDialog(owner,
                AppLocal.getIntString("message.AdminPasswordRequired"),
                AppLocal.getIntString("title.AdminPasswordRequired"),
                JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
        if (option == JOptionPane.YES_OPTION) {
            principal.showTask("com.openbravo.pos.admin.PeoplePanel");
        }
    }

    static boolean requiresAdministratorPassword(AppUser user) {
        return "0".equals(user.getRole())
                && PasswordHasher.isEmptyPassword(user.getPassword());
    }
}
