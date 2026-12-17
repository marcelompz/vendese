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

package com.openbravo.pos.forms;

import com.openbravo.format.Formats;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.util.Date;
import javax.swing.JLabel;
import javax.swing.Timer;

/**
 * Updates the title bar clock and date labels on a timer.
 */
public class TitleBarClock {

    private final JLabel m_jLblTitle;
    private final JLabel m_jLabel2;
    private final DataLogicSystem m_dlSystem;

    public TitleBarClock(JLabel jLblTitle, JLabel jLabel2, DataLogicSystem dlSystem) {
        this.m_jLblTitle = jLblTitle;
        this.m_jLabel2 = jLabel2;
        this.m_dlSystem = dlSystem;
    }

    public void start() {
        new Timer(250, new PrintTimeAction()).start();
    }

    private class PrintTimeAction implements ActionListener {
        @Override
        public void actionPerformed(ActionEvent evt) {
            String clock = getLineTimer();
            String date = getLineDate();
            m_jLblTitle.setText(AppLocal.normalizeVisibleBrand(m_dlSystem.getResourceAsText("Window.Title")));
            m_jLblTitle.repaint();
            m_jLabel2.setText("  " + date + " " + clock);
        }
    }

    private String getLineTimer() {
        return Formats.HOURMIN.formatValue(new Date());
    }

    private String getLineDate() {
        return Formats.SIMPLEDATE.formatValue(new Date());
    }
}
