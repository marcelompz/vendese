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

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.Properties;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 *
 * @author adrianromero
 * Created on February 6, 2007, 4:06 PM
 *
 */
public final class Session {

    private static final Logger logger = Logger.getLogger("com.openbravo.data.loader.Session");
    
    private final String m_surl;
    private final String m_sappuser;
    private final String m_spassword;
    private final String m_tenantId;
    
    private Connection m_c;
    private boolean m_bInTransaction;
    
    /** Pool compartido de conexiones (puede ser null si no se usa pooling). */
    private static ConnectionPool sharedPool;
    private ConnectionPool m_pool; // pool asignado a esta sesion, o null

    /**
     *
     */
    public final SessionDB DB;
    
    /** Creates a new instance of Session
     * @param url
     * @param user
     * @param password
     * @throws java.sql.SQLException */
    public Session(String url, String user, String password) throws SQLException {
        this(url, user, password, TenantContext.getTenantId());
    }

    /**
     * Creates a new instance of Session with explicit tenant context.
     *
     * @param url      JDBC URL
     * @param user     database user (may be null)
     * @param password database password (may be null)
     * @param tenantId tenant identifier for multi-tenant isolation, or null for
     *                 single-terminal mode
     * @throws SQLException
     */
    public Session(String url, String user, String password, String tenantId) throws SQLException {
        m_surl = url;
        m_sappuser = user;
        m_spassword = password;
        m_tenantId = tenantId;
        
        m_c = null;
        m_bInTransaction = false;
        m_pool = sharedPool;
        
        connect(); // no lazy connection

        DB = getDiff();
    }

    /**
     * Asigna el pool compartido que usaran las nuevas sesiones.
     * @param pool pool de conexiones, o null para deshabilitar pooling
     */
    public static void setSharedPool(ConnectionPool pool) {
        sharedPool = pool;
    }

    /** Devuelve el pool compartido actual, o null si no hay pooling. */
    public static ConnectionPool getSharedPool() {
        return sharedPool;
    }

    /**
     * Devuelve el tenant_id de esta sesion, o null para modo terminal unico.
     *
     * @return tenant_id actual o null
     */
    public String getTenantId() {
        return m_tenantId;
    }

    /**
     * Indica si esta sesion opera en modo multi-tenant (tiene tenant_id asignado).
     *
     * @return true si hay tenant activo
     */
    public boolean isMultiTenant() {
        return m_tenantId != null;
    }
    

    /**
     * Configuracion JDBC de SQLite aplicada en cada conexion: fechas como
     * texto ISO, claves foraneas activas, WAL y espera de bloqueo. Los
     * valores pueden sobrescribirse con parametros en la URL.
     *
     * @return propiedades de conexion para sqlite-jdbc
     */
    private static Properties sqliteProperties() {
        Properties props = new Properties();
        props.setProperty("date_class", "TEXT");
        props.setProperty("date_string", "yyyy-MM-dd HH:mm:ss.SSS");
        props.setProperty("foreign_keys", "true");
        props.setProperty("busy_timeout", "5000");
        props.setProperty("synchronous", "NORMAL");
        props.setProperty("journal_mode", "WAL");
        return props;
    }

    /**
     *
     * @throws SQLException
     */
    public void connect() throws SQLException {
        
        // primero cerramos si no estabamos cerrados
        close();
        
        // creamos una nueva conexion.
        if (m_pool != null) {
            m_c = m_pool.checkout();
        } else if (m_surl != null && m_surl.startsWith("jdbc:sqlite:")) {
            m_c = DriverManager.getConnection(m_surl, sqliteProperties());
        } else {
            m_c = (m_sappuser == null && m_spassword == null)
            ? DriverManager.getConnection(m_surl)
            : DriverManager.getConnection(m_surl, m_sappuser, m_spassword);
        }
        m_c.setAutoCommit(true);
        m_bInTransaction = false;
    }     

    /**
     *
     */
    public void close() {
        
        if (m_c != null) {
            try {
                if (m_bInTransaction) {
                    m_bInTransaction = false; // lo primero salimos del estado
                    m_c.rollback();
                    m_c.setAutoCommit(true);  
                }            
                if (m_pool != null) {
                    // Devolvemos la conexion al pool en lugar de cerrarla definitivamente.
                    m_pool.checkin(m_c);
                } else {
                    m_c.close();
                }
            } catch (SQLException e) {
                logger.log(Level.WARNING, "Error while closing the database connection", e);
            } finally {
                m_c = null;
            }
        }
    }
    
    /**
     *
     * @return
     * @throws SQLException
     */
    public Connection getConnection() throws SQLException {
        
        if (!m_bInTransaction) {
            ensureConnection();
        }
        return m_c;
    }
    
    /**
     *
     * @throws SQLException
     */
    public void begin() throws SQLException {
        
        if (m_bInTransaction) {
            throw new SQLException("Already in transaction");
        } else {
            ensureConnection();
            m_c.setAutoCommit(false);
            m_bInTransaction = true;
        }
    }

    /**
     *
     * @throws SQLException
     */
    public void commit() throws SQLException {
        if (m_bInTransaction) {
            m_bInTransaction = false; // lo primero salimos del estado
            m_c.commit();
            m_c.setAutoCommit(true);          
        } else {
            throw new SQLException("Transaction not started");
        }
    }

    /**
     *
     * @throws SQLException
     */
    public void rollback() throws SQLException {
        if (m_bInTransaction) {
            m_bInTransaction = false; // lo primero salimos del estado
            m_c.rollback();
            m_c.setAutoCommit(true);            
        } else {
            throw new SQLException("Transaction not started");
        }
    }

    /**
     *
     * @return
     */
    public boolean isTransaction() {
        return m_bInTransaction;
    }
    
    private void ensureConnection() throws SQLException {
        // solo se invoca si isTransaction == false
        
        boolean bclosed;
        try {
            bclosed = m_c == null || m_c.isClosed();
        } catch (SQLException e) {
            bclosed = true;
        }

        // reconnect if closed
        if (bclosed) {
            connect();
        }
    }  

    /**
     *
     * @return
     * @throws SQLException
     */
    public String getURL() throws SQLException {
        return getConnection().getMetaData().getURL();
    }

    private SessionDB getDiff() throws SQLException {

        String sdbmanager = getConnection().getMetaData().getDatabaseProductName();
        switch (sdbmanager) {
            case "HSQL Database Engine":
                return new SessionDBHSQLDB();
            case "MySQL":
                return new SessionDBMySQL();
            case "PostgreSQL":
                return new SessionDBPostgreSQL();
            case "Oracle":
                return new SessionDBOracle();
            case "SQLite":
                return new SessionDBSQLite();
            default:
                return new SessionDBGeneric(sdbmanager);
        }
    }
}
