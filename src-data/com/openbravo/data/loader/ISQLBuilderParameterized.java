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

import com.openbravo.basic.BasicException;

/**
 * Extiende {@link ISQLBuilderStatic} para admitir parametrización de sentencias SQL
 * mediante placeholders {@code ?}. Las clases que implementen esta interfaz devuelven
 * una sentencia con {@code ?} en lugar de valores literales concatenados, junto con
 * los valores de parámetro separados. Esto permite usar {@link PreparedStatement} y
 * evitar inyección SQL en consultas dinámicas (QBF).
 */
public interface ISQLBuilderParameterized extends ISQLBuilderStatic {

    /**
     * Devuelve los valores de parámetro para la sentencia SQL con placeholders.
     * Los índices del array corresponden a las apariciones de {@code ?} en el SQL
     * devuelto por {@link #getSQL(SerializerWrite, Object)}.
     *
     * @param sw   serializador para convertir valores a formato SQL (si es necesario)
     * @param params parámetros de entrada (puede ser null)
     * @return array de valores de parámetro, o null si no hay parámetros
     * @throws BasicException si hay un error serializando un valor
     */
    Object[] getParameters(SerializerWrite sw, Object params) throws BasicException;
}
