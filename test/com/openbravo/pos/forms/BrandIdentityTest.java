//    vendese - Touch Friendly Point Of Sale
//    Copyright (c) 2026 Marcelo Pesallaccia (@vendese)
//    Basado en uniCenta oPOS, por Jack Gerrard (GPL v3).
//
//    This file is part of vendese and is distributed under the terms of the
//    GNU General Public License as published by the Free Software Foundation,
//    either version 3 of the License, or (at your option) any later version.

package com.openbravo.pos.forms;

import static org.junit.Assert.*;
import java.util.Locale;
import java.util.ResourceBundle;
import org.junit.Test;

/** Verifies the vendese visible identity without changing legacy internal identifiers. */
public class BrandIdentityTest {

    @Test
    public void visibleBrandIsVendeseAndLegacyIdsRemain() {
        assertEquals("vendese", AppLocal.APP_NAME);
        assertEquals("vendese", AppLocal.BRAND_ID);
        assertEquals("unicentaopos", AppLocal.APP_ID);
        assertEquals("3.83.11", AppLocal.APP_VERSION);
        assertTrue(AppLocal.ATTRIBUTION.contains("uniCenta oPOS"));
        assertTrue(AppLocal.ATTRIBUTION.contains("@marcelompz"));
    }

    @Test
    public void bundlesUseVendeseAsVisibleTitle() {
        ResourceBundle spanish = ResourceBundle.getBundle("pos_messages", new Locale("es", "ES"));
        assertEquals("vendese", spanish.getString("Visor.Title"));
        assertTrue(spanish.getString("message.databasesuccess").contains("vendese"));

        ResourceBundle root = ResourceBundle.getBundle("pos_messages", Locale.ENGLISH);
        assertEquals("vendese", root.getString("Visor.Title"));
        assertTrue(root.getString("message.databasesuccess").contains("vendese"));
    }

    @Test
    public void legacyWindowTitleShowsVendeseWithoutChangingData() {
        assertEquals("vendese - Touch Friendly Point Of Sale",
                AppLocal.normalizeVisibleBrand("uniCenta oPOS - Touch Friendly Point Of Sale"));
        assertEquals("vendese", AppLocal.normalizeVisibleBrand("uniCenta POS"));
        assertEquals("vendese", AppLocal.normalizeVisibleBrand("Openbravo POS"));
        assertEquals("Mi tienda vendese", AppLocal.normalizeVisibleBrand("Mi tienda uniCenta oPOS"));
        assertEquals("@vendese oPOS - Touch friendly point of sale",
                AppLocal.normalizeVisibleBrand("@vendese oPOS - Touch friendly point of sale"));
        assertNull(AppLocal.normalizeVisibleBrand(null));
    }
}
