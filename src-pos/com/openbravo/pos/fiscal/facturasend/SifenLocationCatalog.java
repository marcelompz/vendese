//    vendese - Touch Friendly Point Of Sale
//
//    This file is part of vendese (GPLv3). See LICENSE.md.
//
//    Cat\u00e1logo de ubicaciones SIFEN (departamentos, distritos, ciudades).
//    Fase 1: carga un recurso empaquetado sin red para que la edici\u00f3n de
//    clientes funcione offline. Fase 2+: opci\u00f3n "Actualizar ubicaciones"
//    que consulta /ubicaciones/* y escribe una cach\u00e9 local en el home del
//    usuario con fallback al recurso empaquetado.
package com.openbravo.pos.fiscal.facturasend;

import java.io.InputStream;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Cat\u00e1logo SIFEN de ubicaciones. Fase 1 lee un recurso empaquetado
 * (clasepath) sin red. Los datos se modelan como l\u00edneas simples:
 * {@code codigo|descripcion|codigoPadre}. Para departamentos el padre es
 * nulo; para distritos el padre es el departamento; para ciudades el padre
 * es el distrito.
 */
public final class SifenLocationCatalog {

    private static final Logger logger = Logger.getLogger("com.openbravo.pos.fiscal.facturasend.SifenLocationCatalog");

    private static volatile SifenLocationCatalog current;

    private final Map<String, Location> byCode = new HashMap<String, Location>();
    private final Map<String, List<Location>> childrenByParent = new HashMap<String, List<Location>>();

    private SifenLocationCatalog() {
    }

    /** Carga el cat\u00e1logo desde un recurso del clasepath (formato: c\u00f3digo|descripci\u00f3n|c\u00f3digoPadre). */
    public static SifenLocationCatalog load(InputStream resource) {
        SifenLocationCatalog catalog = new SifenLocationCatalog();
        if (resource != null) {
            try {
                byte[] buf = new byte[8192];
                StringBuilder sb = new StringBuilder();
                int read;
                while ((read = resource.read(buf)) >= 0) {
                    sb.append(new String(buf, 0, read, "UTF-8"));
                }
                catalog.loadText(sb.toString());
            } catch (Exception e) {
                logger.log(Level.WARNING, "Cannot read SIFEN location catalog resource; empty catalog", e);
            } finally {
                try {
                    resource.close();
                } catch (Exception e) {
                    // ignore
                }
            }
        }
        activate(catalog);
        return catalog;
    }

    /** Carga el cat\u00e1logo desde texto con l\u00edneas c\u00f3digo|descripci\u00f3n|c\u00f3digoPadre. */
    private void loadText(String text) {
        String[] lines = text.split("\n");
        for (String line : lines) {
            line = line.trim();
            if (line.isEmpty() || line.startsWith("#")) {
                continue;
            }
            String[] parts = line.split("\\|", -1);
            if (parts.length < 2) {
                continue;
            }
            String code = parts[0].trim();
            String desc = parts[1].trim();
            String parent = parts.length >= 3 ? parts[2].trim() : null;
            Location loc = new Location(code, desc, parent);
            byCode.put(code, loc);
            if (parent != null && !parent.isEmpty()) {
                List<Location> children = childrenByParent.get(parent);
                if (children == null) {
                    children = new ArrayList<Location>();
                    childrenByParent.put(parent, children);
                }
                children.add(loc);
            }
        }
    }

    /** Instala el cat\u00e1logo como instancia vigente. */
    public static void activate(SifenLocationCatalog catalog) {
        current = catalog;
    }

    /** Instancia vigente, o null si no se ha cargado. */
    public static SifenLocationCatalog current() {
        return current;
    }

    /** Ubicaci\u00f3n por c\u00f3digo, o null. */
    public Location get(String code) {
        return byCode.get(code);
    }

    /** Hijos directos de un c\u00f3digo padre (departamentos -> distritos, distritos -> ciudades). */
    public List<Location> children(String parentCode) {
        List<Location> children = childrenByParent.get(parentCode);
        return children == null ? Collections.<Location>emptyList() : children;
    }

    /** Todos los departamentos (sin padre). */
    public List<Location> departments() {
        List<Location> result = new ArrayList<Location>();
        for (Location loc : byCode.values()) {
            if (loc.parent == null || loc.parent.isEmpty()) {
                result.add(loc);
            }
        }
        return result;
    }

    /** Una ubicaci\u00f3n del cat\u00e1logo SIFEN. */
    public static final class Location {
        public final String code;
        public final String description;
        public final String parent;

        public Location(String code, String description, String parent) {
            this.code = code;
            this.description = description;
            this.parent = parent;
        }
    }
}
