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

import java.util.Arrays;
import java.util.List;

/**
 * Validador de nombres de secuencia para evitar inyeccion SQL mediante
 * identificadores no permitidos.
 *
 * Los nombres de secuencia usados en la aplicacion son fijos y conocidos:
 * PICKUP_NUMBER, TICKETSNUM, TICKETSNUM_REFUND, TICKETSNUM_PAYMENT. Cualquier
 * otro nombre es rechazado.
 */
public final class SequenceNameValidator {

    private static final List<String> ALLOWED_SEQUENCES = Arrays.asList(
        "PICKUP_NUMBER",
        "TICKETSNUM",
        "TICKETSNUM_REFUND",
        "TICKETSNUM_PAYMENT"
    );

    private SequenceNameValidator() {
    }

    /**
     * Valida que un nombre de secuencia este en la lista blanca.
     *
     * @param sequence nombre de secuencia a validar
     * @throws IllegalArgumentException si el nombre no esta permitido
     */
    public static void validate(String sequence) {
        if (sequence == null || !ALLOWED_SEQUENCES.contains(sequence.toUpperCase())) {
            throw new IllegalArgumentException("Sequence name not allowed: " + sequence);
        }
    }
}
