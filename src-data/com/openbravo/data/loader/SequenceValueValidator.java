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

/**
 * Valida y normaliza los valores numericos de secuencia que algunos motores
 * (PostgreSQL, Oracle) deben incrustar en {@code ALTER SEQUENCE ... RESTART WITH}
 * porque ese literal no admite parametros enlazados.
 *
 * <p>Solo se aceptan digitos decimales sin signo. Cualquier otro contenido se
 * rechaza para evitar inyeccion SQL a traves del valor leido de la base de
 * datos de origen.</p>
 */
public final class SequenceValueValidator {

    private SequenceValueValidator() {
    }

    /**
     * Convierte un valor de secuencia a {@code long} verificando que solo
     * contenga digitos.
     *
     * @param value valor leido de la base de datos
     * @return el valor numerico
     * @throws IllegalArgumentException si el valor esta vacio, no es decimal o
     *         excede el rango de {@code long}
     */
    public static long parse(String value) {
        if (value == null) {
            throw new IllegalArgumentException("Sequence value is null");
        }
        String trimmed = value.trim();
        if (trimmed.length() == 0 || !trimmed.matches("[0-9]+")) {
            throw new IllegalArgumentException("Sequence value not allowed: " + value);
        }
        try {
            return Long.parseLong(trimmed);
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("Sequence value out of range: " + value, e);
        }
    }
}
