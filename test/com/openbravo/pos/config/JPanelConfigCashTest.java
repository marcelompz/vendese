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

package com.openbravo.pos.config;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;

import com.openbravo.pos.forms.AppConfig;
import java.io.File;
import org.junit.Test;

public class JPanelConfigCashTest {

    @Test
    public void roundTripsCashConfiguration() {
        AppConfig config = new AppConfig(new String[0]);
        config.setProperty("till.cash.opening.required", "false");
        config.setProperty("till.cash.opening.suggest.previous", "false");
        config.setProperty("till.cash.count.blind", "true");
        config.setProperty("till.cash.difference.threshold", "2,5");
        config.setProperty("till.cash.difference.requires.note", "false");

        JPanelConfigCash panel = new JPanelConfigCash();
        panel.loadProperties(config);
        assertFalse(panel.hasChanged());

        panel.saveProperties(config);

        assertEquals("false", config.getProperty("till.cash.opening.required"));
        assertEquals("false", config.getProperty("till.cash.opening.suggest.previous"));
        assertEquals("true", config.getProperty("till.cash.count.blind"));
        assertEquals("2.5", config.getProperty("till.cash.difference.threshold"));
        assertEquals("false", config.getProperty("till.cash.difference.requires.note"));
        assertFalse(panel.hasChanged());
    }

    @Test
    public void defaultsRequireCashOpening() throws Exception {
        File file = File.createTempFile("vendese-config", ".properties");
        file.delete();
        try {
            AppConfig config = new AppConfig(file);
            config.load();
            assertEquals("true", config.getProperty("till.cash.opening.required"));
            assertEquals("true", config.getProperty("till.cash.opening.suggest.previous"));
            assertEquals("false", config.getProperty("till.cash.count.blind"));
            assertEquals("0", config.getProperty("till.cash.difference.threshold"));
            assertEquals("true", config.getProperty("till.cash.difference.requires.note"));
        } finally {
            file.delete();
        }
    }
}