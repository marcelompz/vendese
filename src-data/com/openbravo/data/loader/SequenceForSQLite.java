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
 *
 * @author JG uniCenta
 */
public class SequenceForSQLite extends BaseSentence {

    private BaseSentence sent1;
    private BaseSentence sent2;
    private BaseSentence sent3;
    private BaseSentence sentReset;

    /** Creates a new instance of SequenceForSQLite
     * @param s
     * @param sSeqTable */
    public SequenceForSQLite(Session s, String sSeqTable) {
        this(s, sSeqTable, false);
    }

    /**
     * Crea la sentencia de secuencia; en modo reset reinicia el contador de
     * AUTOINCREMENT para que la siguiente lectura vuelva a empezar en 1.
     *
     * @param s sesion JDBC
     * @param sSeqTable tabla de secuencia validada
     * @param reset true para reiniciar sqlite_sequence antes de insertar
     */
    public SequenceForSQLite(Session s, String sSeqTable, boolean reset) {
        sent1 = new StaticSentence(s, "DELETE FROM " + sSeqTable);
        sentReset = reset
                ? new StaticSentence(s, "UPDATE sqlite_sequence SET seq = 0 WHERE name = '"
                        + sSeqTable + "'")
                : null;
        sent2 = new StaticSentence(s, "INSERT INTO " + sSeqTable + " VALUES (NULL)");
        sent3 = new StaticSentence(s, "SELECT last_insert_rowid()", null, SerializerReadInteger.INSTANCE);
    }

       
    // Funciones de bajo nivel

    /**
     *
     * @param params
     * @return
     * @throws BasicException
     */
        @Override
    public DataResultSet openExec(Object params) throws BasicException {
        sent1.exec();
        if (sentReset != null) {
            sentReset.exec();
        }
        sent2.exec();
        return sent3.openExec(null);
    }

    /**
     *
     * @return
     * @throws BasicException
     */
    @Override
    public DataResultSet moreResults() throws BasicException {
        return sent3.moreResults();
    }

    /**
     *
     * @throws BasicException
     */
    @Override
    public void closeExec() throws BasicException {
        sent3.closeExec();
    }
}
