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
public class StaticSentence extends JDBCSentence {

    private static final Logger logger = Logger.getLogger("com.openbravo.data.loader.StaticSentence");
    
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

    private ISQLBuilderStatic m_sentence;

    /**
     *
     */
    protected SerializerWrite m_SerWrite = null;

    /**
     *
     */
    protected SerializerRead m_SerRead = null;

    // Estado
    private Statement m_Stmt;
    
    /** Creates a new instance of StaticSentence
     * @param s
     * @param sentence
     * @param serread
     * @param serwrite */
    public StaticSentence(Session s, ISQLBuilderStatic sentence, SerializerWrite serwrite, SerializerRead serread) {
        super(s);
        m_sentence = sentence;
        m_SerWrite = serwrite;
        m_SerRead = serread;
        m_Stmt = null;
    }    
    /** Creates a new instance of StaticSentence
     * @param s
     * @param sentence */
    public StaticSentence(Session s, ISQLBuilderStatic sentence) {
        this(s, sentence, null, null);
    }     
    /** Creates a new instance of StaticSentence
     * @param s
     * @param sentence
     * @param serwrite */
    public StaticSentence(Session s, ISQLBuilderStatic sentence, SerializerWrite serwrite) {
        this(s, sentence, serwrite, null);
    }     
    /** Creates a new instance of StaticSentence
     * @param s
     * @param sentence
     * @param serread
     * @param serwrite */
    public StaticSentence(Session s, String sentence, SerializerWrite serwrite, SerializerRead serread) {
        this(s, new NormalBuilder(sentence), serwrite, serread);
    }
    /** Creates a new instance of StaticSentence
     * @param s
     * @param sentence
     * @param serwrite */
    public StaticSentence(Session s, String sentence, SerializerWrite serwrite) {
        this(s, new NormalBuilder(sentence), serwrite, null);
    }
    /** Creates a new instance of StaticSentence
     * @param s
     * @param sentence */
    public StaticSentence(Session s, String sentence) {
        this(s, new NormalBuilder(sentence), null, null);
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
            String sentence = m_sentence.getSQL(m_SerWrite, params);
            Object[] parameters = null;
            
            if (m_sentence instanceof ISQLBuilderParameterized) {
                parameters = ((ISQLBuilderParameterized) m_sentence).getParameters(m_SerWrite, params);
            }

            if (m_s != null && m_s.isMultiTenant() && isSelectWithTenantTable(sentence)) {
                sentence = appendTenantWhere(sentence);
                if (parameters != null) {
                    Object[] newParams = new Object[parameters.length + 1];
                    newParams[0] = m_s.getTenantId();
                    System.arraycopy(parameters, 0, newParams, 1, parameters.length);
                    parameters = newParams;
                } else {
                    parameters = new Object[] { m_s.getTenantId() };
                }
            }
          
           // SQL can contain customer data: keep it out of the default log level.
           logger.log(Level.FINE, "Executing static SQL: {0}", sentence);

            if (parameters != null && parameters.length > 0) {
                PreparedStatement pstmt = m_s.getConnection().prepareStatement(sentence);
                for (int i = 0; i < parameters.length; i++) {
                    setPreparedStatementParameter(pstmt, i + 1, parameters[i]);
                }
                m_Stmt = pstmt;
                if (pstmt.execute()) {
                    return new JDBCDataResultSet(pstmt.getResultSet(), m_SerRead);
                } else { 
                    int iUC = pstmt.getUpdateCount();
                    if (iUC < 0) {
                        return null;
                    } else {
                        return new SentenceUpdateResultSet(iUC);
                    }
                }
            } else {
                m_Stmt = m_s.getConnection().createStatement();

                if (m_Stmt.execute(sentence)) {
                    return new JDBCDataResultSet(m_Stmt.getResultSet(), m_SerRead);
                } else { 
                    int iUC = m_Stmt.getUpdateCount();
                    if (iUC < 0) {
                        return null;
                    } else {
                        return new SentenceUpdateResultSet(iUC);
                    }
                }
            }
        } catch (SQLException eSQL) {
            throw new BasicException(eSQL);
        }
    }

    /**
     * Asigna un valor de parámetro a un PreparedStatement según su tipo Java.
     * Soporta String, Integer, Long, Double, Boolean, java.util.Date, byte[] y Object.
     */
    private static void setPreparedStatementParameter(PreparedStatement pstmt, int parameterIndex, Object value)
            throws SQLException {
        if (value == null) {
            pstmt.setObject(parameterIndex, null);
        } else if (value instanceof String) {
            pstmt.setString(parameterIndex, (String) value);
        } else if (value instanceof Integer) {
            pstmt.setInt(parameterIndex, (Integer) value);
        } else if (value instanceof Long) {
            pstmt.setLong(parameterIndex, (Long) value);
        } else if (value instanceof Double) {
            pstmt.setDouble(parameterIndex, (Double) value);
        } else if (value instanceof Boolean) {
            pstmt.setBoolean(parameterIndex, (Boolean) value);
        } else if (value instanceof java.util.Date) {
            pstmt.setTimestamp(parameterIndex, new java.sql.Timestamp(((java.util.Date) value).getTime()));
        } else if (value instanceof byte[]) {
            pstmt.setBytes(parameterIndex, (byte[]) value);
        } else {
            pstmt.setObject(parameterIndex, value);
        }
    }
    
    /**
     *
     * @throws BasicException
     */
    @Override
    public void closeExec() throws BasicException {
        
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
     *
     * @return
     * @throws BasicException
     */
    @Override
    public DataResultSet moreResults() throws BasicException {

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
     * Agrega la clausula de filtrado por tenant_id a una sentencia SELECT.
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
