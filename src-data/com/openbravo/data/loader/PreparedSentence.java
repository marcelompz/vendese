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

package com.openbravo.data.loader;

import com.openbravo.basic.BasicException;
import java.sql.*;
import java.util.HashSet;
import java.util.Set;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 *
 * @author  adrianromero
 */
public class PreparedSentence extends JDBCSentence {

    private static final Logger logger = Logger.getLogger("com.openbravo.data.loader.PreparedSentence");

    private static final Set<String> TENANT_TABLES = new HashSet<String>();
    static {
        TENANT_TABLES.add("APPLICATIONS");
        TENANT_TABLES.add("PEOPLE");
        TENANT_TABLES.add("ROLES");
        TENANT_TABLES.add("CATEGORIES");
        TENANT_TABLES.add("TAXES");
        TENANT_TABLES.add("PRODUCTS");
        TENANT_TABLES.add("LOCATIONS");
        TENANT_TABLES.add("STOCKDIARY");
        TENANT_TABLES.add("TICKETS");
        TENANT_TABLES.add("TICKETLINES");
        TENANT_TABLES.add("CLOSEDCASH");
        TENANT_TABLES.add("PAYMENTS");
        TENANT_TABLES.add("RECEIPTS");
        TENANT_TABLES.add("FE_OUTBOX");
        TENANT_TABLES.add("FE_NUMBERING");
        TENANT_TABLES.add("INTEGRATION_OUTBOX");
        TENANT_TABLES.add("EXTERNAL_ENTITY_MAP");
    }

    private String m_sentence;

    /**
     *
     */
    protected SerializerWrite m_SerWrite = null;

    /**
     *
     */
    protected SerializerRead m_SerRead = null;
    
    // Estado
    private PreparedStatement m_Stmt;
    
    /**
     *
     * @param s
     * @param sentence
     * @param serwrite
     * @param serread
     */
    public PreparedSentence(Session s, String sentence, SerializerWrite serwrite, SerializerRead serread) {         
        super(s);
        m_sentence = sentence;        
        m_SerWrite = serwrite;
        m_SerRead = serread;
        m_Stmt = null;
    }

    /**
     *
     * @param s
     * @param sentence
     * @param serwrite
     */
    public PreparedSentence(Session s, String sentence, SerializerWrite serwrite) {         
        this(s, sentence, serwrite, null);
    }

    /**
     *
     * @param s
     * @param sentence
     */
    public PreparedSentence(Session s, String sentence) {         
        this(s, sentence, null, null);
    }
    
    private static final class PreparedSentencePars implements DataWrite {

        private PreparedStatement m_ps;
        private int m_paramOffset;

        /** Creates a new instance of SQLParameter */
        PreparedSentencePars(PreparedStatement ps) {
            this(ps, 0);
        }

        PreparedSentencePars(PreparedStatement ps, int paramOffset) {
            m_ps = ps;
            m_paramOffset = paramOffset;
        }

        @Override
        public void setInt(int paramIndex, Integer iValue) throws BasicException {
            try {
                m_ps.setObject(paramIndex + m_paramOffset, iValue, Types.INTEGER);
            } catch (SQLException eSQL) {
                throw new BasicException(eSQL);
            }
        }
        @Override
        public void setString(int paramIndex, String sValue) throws BasicException {
            try {
                m_ps.setString(paramIndex + m_paramOffset, sValue);
            } catch (SQLException eSQL) {
                throw new BasicException(eSQL);
            }
        }
        @Override
        public void setDouble(int paramIndex, Double dValue) throws BasicException {
            try {
                m_ps.setObject(paramIndex + m_paramOffset, dValue, Types.DOUBLE);
            } catch (SQLException eSQL) {
                throw new BasicException(eSQL);
            }
        }   
        @Override
        public void setBoolean(int paramIndex, Boolean bValue) throws BasicException {
            try {
                if (bValue == null) {
                    m_ps.setObject(paramIndex + m_paramOffset, null);
                } else {
                    m_ps.setBoolean(paramIndex + m_paramOffset, bValue.booleanValue());
                }
                // m_ps.setObject(paramIndex, bValue, Types.BOOLEAN);
            } catch (SQLException eSQL) {
                throw new BasicException(eSQL);
            }
        }   
        @Override
        public void setTimestamp(int paramIndex, java.util.Date dValue) throws BasicException {        
            try {
                m_ps.setObject(paramIndex + m_paramOffset, dValue == null ? null : new Timestamp(dValue.getTime()), Types.TIMESTAMP);
            } catch (SQLException eSQL) {
                throw new BasicException(eSQL);
            }
        }       
//        public void setBinaryStream(int paramIndex, java.io.InputStream in, int length) throws DataException {
//            try {
//                m_ps.setBinaryStream(paramIndex, in, length);
//            } catch (SQLException eSQL) {
//                throw new DataException(eSQL);
//            }
//        }
        @Override
        public void setBytes(int paramIndex, byte[] value) throws BasicException {
            try {
                m_ps.setBytes(paramIndex + m_paramOffset, value);
            } catch (SQLException eSQL) {
                throw new BasicException(eSQL);
            }
        }
        @Override
        public void setObject(int paramIndex, Object value) throws BasicException {
            try {
                m_ps.setObject(paramIndex + m_paramOffset, value);
            } catch (SQLException eSQL) {
                throw new BasicException(eSQL);
            }
        }
    }

    /**
     *
     * @param params
     * @return
     * @throws BasicException
     */
    @Override
    public DataResultSet openExec(Object params) throws BasicException {
        // true -> un resultset
        // false -> un updatecount (si -1 entonces se acabo)
        
        closeExec();

        try {

            // SQL can contain customer data: keep it out of the default log level.
            logger.log(Level.FINE, "Executing prepared SQL: {0}", m_sentence);

            String sql = m_sentence;
            int paramOffset = 0;

            if (m_s != null && m_s.isMultiTenant() && isSelectWithTenantTable(sql)) {
                sql = appendTenantWhere(sql);
                paramOffset = 1;
            }

            m_Stmt = m_s.getConnection().prepareStatement(sql);
  
            if (paramOffset == 1) {
                // Inyecta tenant_id como primer parametro
                try {
                    m_Stmt.setString(1, m_s.getTenantId());
                } catch (SQLException eSQL) {
                    throw new BasicException(eSQL);
                }
            }

            if (m_SerWrite != null) {
                // si m_SerWrite fuera null deberiamos cascar.
                m_SerWrite.writeValues(new PreparedSentencePars(m_Stmt, paramOffset), params);
            }

            if (m_Stmt.execute()) {
                return new JDBCDataResultSet(m_Stmt.getResultSet(), m_SerRead);
            } else { 
                int iUC = m_Stmt.getUpdateCount();
                if (iUC < 0) {
                    return null;
                } else {
                    return new SentenceUpdateResultSet(iUC);
                }
            }
        } catch (SQLException eSQL) {
            throw new BasicException(eSQL);
        }
    }
    
    /**
     *
     * @return
     * @throws BasicException
     */
    @Override
    public final DataResultSet moreResults() throws BasicException {
        // true -> un resultset
        // false -> un updatecount (si -1 entonces se acabo)
        
        try {
            if (m_Stmt.getMoreResults()){
                // tenemos resultset
                return new JDBCDataResultSet(m_Stmt.getResultSet(), m_SerRead);
            } else {
                // tenemos updatecount o si devuelve -1 ya no hay mas
                int iUC = m_Stmt.getUpdateCount();
                if (iUC < 0) {
                    return null;
                } else {
                    return new SentenceUpdateResultSet(iUC);
                }
            }
        } catch (SQLException eSQL) {
            throw new BasicException(eSQL);
        }
    }

    /**
     *
     * @throws BasicException
     */
    @Override
    public final void closeExec() throws BasicException {
        
        if (m_Stmt != null) {
            try {
                m_Stmt.close();
           } catch (SQLException eSQL) {
                throw new BasicException(eSQL);
            } finally {
                m_Stmt = null;
            }
        }
     }      

    /**
     * Agrega la clausula de filtrado por tenant_id a una sentencia SELECT.
     * Si el SQL ya tiene WHERE, agrega AND tenant_id = ?; si no, agrega WHERE tenant_id = ?.
     */
    private static String appendTenantWhere(String sql) {
        String trimmed = sql.trim();
        boolean hasWhere = trimmed.toUpperCase().contains(" WHERE ");
        if (hasWhere) {
            return sql + " AND tenant_id = ?";
        } else {
            return sql + " WHERE tenant_id = ?";
        }
    }

    /**
     * Indica si el SQL es un SELECT que referencia alguna tabla con columna tenant_id.
     */
    private static boolean isSelectWithTenantTable(String sql) {
        String upper = sql.toUpperCase();
        if (!upper.startsWith("SELECT") && !upper.startsWith("  SELECT")) {
            return false;
        }
        for (String table : TENANT_TABLES) {
            if (upper.contains(" FROM " + table) || upper.contains(" JOIN " + table)
                    || upper.contains(" FROM " + table + " ") || upper.contains(" JOIN " + table + " ")) {
                return true;
            }
        }
        return false;
    }
}
