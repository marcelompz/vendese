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

import com.openbravo.beans.LocaleResources;

/**
 *
 * @author adrianromero
 */
public class AppLocal {
    
    /**
     * Nombre comercial visible. El carácter '@' del logotipo es solo un recurso gráfico.
     */
    public static final String APP_NAME = "vendese";

    /**
     * Identificador de nombre de archivo para la compatibilidad heredada.
     * No sustituye a APP_ID: los paquetes, el ID RMI y el esquema se mantienen.
     */
    public static final String BRAND_ID = "vendese";

    /**
     * Atribución legal que debe conservarse aunque cambie la marca visible.
     */
    public static final String ATTRIBUTION =
            "Basado en uniCenta oPOS, por Jack Gerrard (GPL v3); fork de @marcelompz";

    /**
     *
     */
    public static final String APP_ID = "unicentaopos";

    /**
     *
     */
    public static final String APP_VERSION = "3.83.10";

    /**
     * Nombres heredados que pueden aparecer en recursos visibles persistidos en
     * bases de datos creadas por versiones anteriores (por ejemplo Window.Title).
     * Se normalizan solo al mostrarlos; el dato almacenado no se modifica.
     */
    private static final java.util.regex.Pattern LEGACY_VISIBLE_BRAND =
            java.util.regex.Pattern.compile("(?i)(uniCenta|Openbravo)\\s+o?POS");

    /**
     * About dialog text (HTML). Used by the login screen.
     *
     * @return HTML about text
     */
    public static String getAboutText() {
        return "<html><center>" + APP_NAME + " - Touch Friendly Point Of Sale<br>" +
            "Copyright \u00A9 2026-2027 @vendese<br>" +
            "Fork de @marcelompz - https://github.com/marcelompz/vendese<br>" +
            "Proyecto original: http://www.unicenta.com<br>" +
            "<br>" +
            ATTRIBUTION + "<br>" +
            APP_NAME + " is free software: you can redistribute it and/or modify it under the terms of the GNU General Public License as published by the Free Software Foundation, either version 3 of the License, or (at your option) any later version.<br>" +
            "<br>" +
            APP_NAME + " is distributed in the hope that it will be useful, but WITHOUT ANY WARRANTY; without even the implied warranty of MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the GNU General Public License for more details.<br>" +
            "<br>" +
            "You should have received a copy of the GNU General Public License along with " + APP_NAME + ".  If not, see http://www.gnu.org/licenses/<br>" +
            "</center>";
    }

    private static final LocaleResources m_resources;
    
    static {
        m_resources = new LocaleResources();
        m_resources.addBundleName("pos_messages");
        m_resources.addBundleName("erp_messages");
    }
    
    /** Creates a new instance of AppLocal */
    private AppLocal() {
    }
    
    /**
     *
     * @param sKey
     * @return
     */
    public static String getIntString(String sKey) {
        return m_resources.getString(sKey);
    }
    
    /**
     *
     * @param sKey
     * @param sValues
     * @return
     */
    public static String getIntString(String sKey, Object ... sValues) {
        return m_resources.getString(sKey, sValues);
    }

    /**
     * Sustituye el nombre comercial heredado por la marca visible actual en
     * textos que provienen de la base de datos (p. ej. el recurso
     * {@code Window.Title} de una instalación antigua). No modifica el dato
     * persistido: instalaciones nuevas muestran su propio texto.
     *
     * @param sText texto original; puede ser {@code null}
     * @return el texto con la marca actual, o {@code null} si la entrada lo era
     */
    public static String normalizeVisibleBrand(String sText) {
        return sText == null ? null : LEGACY_VISIBLE_BRAND.matcher(sText).replaceAll(APP_NAME);
    }
}