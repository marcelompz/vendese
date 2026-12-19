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

import com.openbravo.basic.BasicException;
import com.openbravo.beans.JFlowPanel;
import com.openbravo.beans.JPasswordDialog;
import com.openbravo.data.gui.MessageInf;
import com.openbravo.pos.util.PasswordHasher;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.event.ActionEvent;
import java.util.List;
import java.util.logging.Level;
import java.util.logging.Logger;
import javax.swing.AbstractAction;
import javax.swing.AbstractButton;
import javax.swing.Action;
import javax.swing.JButton;
import javax.swing.SwingConstants;

/**
 * Panel de listado de usuarios para el login. Extraido de JRootApp.listPeople()
 * + AppUserAction + upgradePasswordIfNeeded() para reducir el tamano de JRootApp.
 */
public class LoginPeoplePanel extends JFlowPanel {

    private static final Logger logger = Logger.getLogger("com.openbravo.pos.forms.LoginPeoplePanel");

    public interface PeopleListener {
        void onUserAuthenticated(AppUser user, boolean needsAdminPrompt);
    }

    private final DataLogicSystem m_dlSystem;
    private final Component m_parent;
    private final PeopleListener m_listener;

    public LoginPeoplePanel(DataLogicSystem dlSystem, Component parent, PeopleListener listener) throws BasicException {
        m_dlSystem = dlSystem;
        m_parent = parent;
        m_listener = listener;

        applyComponentOrientation(parent.getComponentOrientation());

        List<Object> people = m_dlSystem.listPeopleVisible();

        for (int i = 0; i < people.size(); i++) {
            AppUser user = (AppUser) people.get(i);
            JButton btn = new JButton(new AppUserAction(user));
            btn.applyComponentOrientation(parent.getComponentOrientation());
            btn.setFocusPainted(false);
            btn.setFocusable(false);
            btn.setRequestFocusEnabled(false);
            btn.setMaximumSize(new Dimension(110, 60));
            btn.setPreferredSize(new Dimension(110, 60));
            btn.setMinimumSize(new Dimension(110, 60));
            btn.setHorizontalAlignment(SwingConstants.CENTER);
            btn.setHorizontalTextPosition(AbstractButton.CENTER);
            btn.setVerticalTextPosition(AbstractButton.BOTTOM);
            add(btn);
        }
    }

    private void upgradePasswordIfNeeded(AppUser user, String sPassword) {
        String sStored = user.getPassword();
        if (!PasswordHasher.needsUpgrade(sStored)) {
            return;
        }
        String sNewHash = PasswordHasher.hash(sPassword);
        try {
            m_dlSystem.execChangePassword(new Object[] {sNewHash, user.getId()});
            user.setPassword(sNewHash);
            logger.log(Level.INFO, "Upgraded password hash for user {0}", user.getId());
        } catch (BasicException e) {
            logger.log(Level.WARNING, "Cannot upgrade password hash for user " + user.getId(), e);
        }
    }

    private class AppUserAction extends AbstractAction {

        private final AppUser m_actionuser;

        public AppUserAction(AppUser user) {
            m_actionuser = user;
            putValue(Action.SMALL_ICON, m_actionuser.getIcon());
            putValue(Action.NAME, m_actionuser.getName());
        }

        @Override
        public void actionPerformed(ActionEvent evt) {
            if (m_actionuser.authenticate()) {
                m_listener.onUserAuthenticated(m_actionuser, true);
            } else {
                String sPassword = JPasswordDialog.showEditPassword(m_parent,
                        AppLocal.getIntString("Label.Password"),
                        m_actionuser.getName(),
                        m_actionuser.getIcon());
                if (sPassword != null) {
                    if (m_actionuser.authenticate(sPassword)) {
                        upgradePasswordIfNeeded(m_actionuser, sPassword);
                        m_listener.onUserAuthenticated(m_actionuser, false);
                    } else {
                        MessageInf msg = new MessageInf(MessageInf.SGN_WARNING, AppLocal.getIntString("message.BadPassword"));
                        msg.show(m_parent);
                    }
                }
            }
        }
    }
}
