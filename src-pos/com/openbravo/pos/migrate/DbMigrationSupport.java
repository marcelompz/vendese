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

package com.openbravo.pos.migrate;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.ResultSetMetaData;
import java.sql.SQLException;
import java.sql.Types;

/**
 * Utilidades de apoyo para la copia de datos entre motores durante la
 * migracion. Mantiene el codigo de {@link DbMigrationService} dentro del
 * presupuesto de lineas del proyecto.
 */
final class DbMigrationSupport {

    private DbMigrationSupport() {
    }

    /**
     * Deja una secuencia de tabla SQLite (INTEGER PRIMARY KEY AUTOINCREMENT)
     * con el siguiente valor a entregar igual a {@code value}. Se actualiza
     * tanto la fila visible como sqlite_sequence porque SequenceForSQLite
     * borra la fila antes de pedir last_insert_rowid().
     *
     * @param con conexion destino SQLite
     * @param table tabla de secuencia validada
     * @param value siguiente valor deseado
     * @throws SQLException si falla el DML
     */
    static void writeSQLiteSequence(Connection con, String table, long value) throws SQLException {
        try (PreparedStatement del = con.prepareStatement("DELETE FROM " + table)) {
            del.executeUpdate();
        }
        long rowId = value - 1;
        if (rowId < 0) {
            rowId = 0;
        }
        try (PreparedStatement ins = con.prepareStatement("INSERT INTO " + table + " (ID) VALUES (?)")) {
            ins.setLong(1, rowId);
            ins.executeUpdate();
        }
        try (PreparedStatement upd = con.prepareStatement(
                "UPDATE sqlite_sequence SET seq = ? WHERE name = ?")) {
            upd.setLong(1, rowId);
            upd.setString(2, table);
            if (upd.executeUpdate() == 0) {
                try (PreparedStatement insSeq = con.prepareStatement(
                        "INSERT INTO sqlite_sequence(name, seq) VALUES (?, ?)")) {
                    insSeq.setString(1, table);
                    insSeq.setLong(2, rowId);
                    insSeq.executeUpdate();
                }
            }
        }
    }

    /**
     * Resuelve el ID del producto generico de origen o destino, aceptando tanto
     * la convencion Derby ({@code xxx999_999xxx_x9x9x9}) como la legacy SQLite
     * ({@code xxx999}).
     *
     * @param con conexion a consultar
     * @return ID existente o el canonico como respaldo
     * @throws SQLException si falla la consulta
     */
    static String findGenericProductID(Connection con) throws SQLException {
        String sql = "SELECT ID FROM PRODUCTS WHERE ID IN ('xxx999_999xxx_x9x9x9', 'xxx999') "
                + "ORDER BY CASE WHEN ID = 'xxx999_999xxx_x9x9x9' THEN 0 ELSE 1 END";
        try (PreparedStatement ps = con.prepareStatement(sql);
                ResultSet rs = ps.executeQuery()) {
            if (rs.next()) {
                return rs.getString(1);
            }
        }
        return "xxx999_999xxx_x9x9x9";
    }

    static String mapProductID(String id, String sourceGeneric, String destGeneric) {
        if (id != null && id.equals(sourceGeneric)) {
            return destGeneric;
        }
        return id;
    }

    static boolean hasColumn(ResultSet rs, String column) throws SQLException {
        ResultSetMetaData meta = rs.getMetaData();
        for (int i = 1; i <= meta.getColumnCount(); i++) {
            if (column.equalsIgnoreCase(meta.getColumnLabel(i))) {
                return true;
            }
        }
        return false;
    }

    static void setNullableInt(PreparedStatement ps, int index, ResultSet rs, String column)
            throws SQLException {
        if (column == null || !hasColumn(rs, column)) {
            ps.setNull(index, Types.INTEGER);
            return;
        }
        int value = rs.getInt(column);
        if (rs.wasNull()) {
            ps.setNull(index, Types.INTEGER);
        } else {
            ps.setInt(index, value);
        }
    }
}
