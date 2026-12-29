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

package com.openbravo.data.loader;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * Calcula la secuencia de scripts de esquema necesarios para llevar una base de
 * datos desde su version actual hasta la version de la aplicacion.
 *
 * <p>Cada script {@code <motor>-upgrade-<version>.sql} migra desde la version
 * indicada en su nombre. Antes de esta clase la aplicacion aplicaba solo el
 * script de la version actual, de modo que una base de datos con varias
 * versiones de retraso se saltaba los cambios intermedios. Ahora se aplican en
 * orden todos los scripts desde la version actual (exclusive) hasta la version
 * objetivo (exclusive), incluyendo siempre el script de la version actual.</p>
 *
 * <p>Las versiones anteriores a {@link #MIN_CHAIN_VERSION} conservan el
 * comportamiento heredado de aplicar un unico script.</p>
 */
public final class DatabaseUpgradePlan {

    /** Primera version con cadena de actualizacion ordenada. */
    public static final String MIN_CHAIN_VERSION = "3.70";

    /**
     * Versiones con script de actualizacion, en orden ascendente. Al publicar
     * una version nueva hay que anadir aqui la version de origen del script
     * {@code *-upgrade-<version>.sql} que se cree.
     */
    private static final List<String> CHAIN = Arrays.asList(
        "3.70",
        "3.80",
        "3.81",
        "3.82",
        "3.83.0",
        "3.83.1",
        "3.83.2",
        "3.83.3",
        "3.83.4",
        "3.83.5",
        "3.83.6",
        "3.83.7",
        "3.83.8",
        "3.83.9",
        "3.83.10",
        "3.83.11",
        "3.84.0",
        "3.85.0",
        "3.86.0",
        "3.86.1",
        "3.86.2",
        "3.86.3",
        "3.86.4",
        "3.87.0",
        "3.87.1",
        "3.87.2",
        "3.91.1",
        "3.92.0",
        "3.93.0",
        "3.94.0",
        "3.95.0",
        "3.96.0",
        "3.97.0"
    );

    private DatabaseUpgradePlan() {
    }

    /**
     * Devuelve las rutas de recurso de los scripts a ejecutar.
     *
     * @param currentVersion version actual de la base de datos, o {@code null}
     *        si la base de datos no existe
     * @param targetVersion version de la aplicacion
 * @param prefix ruta base de los scripts, por ejemplo
 *        {@code /com/openbravo/pos/scripts/SQLite}
     * @return lista ordenada de scripts; para una base nueva contiene solo el
     *         script de creacion
     */
    public static List<String> scripts(String currentVersion, String targetVersion, String prefix) {
        List<String> scripts = new ArrayList<String>();
        if (currentVersion == null) {
            scripts.add(prefix + "-create.sql");
            return scripts;
        }

        if (compare(currentVersion, targetVersion) >= 0
                || compare(currentVersion, MIN_CHAIN_VERSION) < 0) {
            // Sin actualizacion pendiente, version posterior o cadena heredada.
            scripts.add(prefix + "-upgrade-" + currentVersion + ".sql");
            return scripts;
        }

        scripts.add(prefix + "-upgrade-" + currentVersion + ".sql");
        for (String version : CHAIN) {
            if (compare(version, currentVersion) > 0 && compare(version, targetVersion) < 0) {
                scripts.add(prefix + "-upgrade-" + version + ".sql");
            }
        }
        return scripts;
    }

    /**
     * Compara dos versiones separadas por puntos. Los segmentos numericos se
     * comparan como enteros y los no numericos como texto.
     *
     * @param left primera version
     * @param right segunda version
     * @return negativo, cero o positivo segun el orden
     */
    public static int compare(String left, String right) {
        String[] leftParts = left.split("\\.");
        String[] rightParts = right.split("\\.");
        int length = Math.max(leftParts.length, rightParts.length);
        for (int i = 0; i < length; i++) {
            String a = i < leftParts.length ? leftParts[i] : "0";
            String b = i < rightParts.length ? rightParts[i] : "0";
            int result = comparePart(a, b);
            if (result != 0) {
                return result;
            }
        }
        return 0;
    }

    private static int comparePart(String left, String right) {
        if (isNumeric(left) && isNumeric(right)) {
            return Long.valueOf(left).compareTo(Long.valueOf(right));
        }
        return left.compareTo(right);
    }

    private static boolean isNumeric(String value) {
        return value.matches("[0-9]+");
    }
}
