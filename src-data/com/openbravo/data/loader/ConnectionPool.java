//    vendese - Touch Friendly Point Of Sale
//
//    This file is part of vendese (GPLv3). See LICENSE.md.
package com.openbravo.data.loader;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.LinkedList;
import java.util.Queue;
import java.util.concurrent.TimeUnit;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Pool de conexiones JDBC simple y thread-safe para uso SaaS/multi-terminal.
 *
 * <p>Mantiene un conjunto de conexiones abiertas listas para reutilizar, evitando
 * el costo de abrir una nueva conexi&oacute;n por cada transacci&oacute;n. Cuando el
 * pool est&aacute; agotado, {@code checkout()} bloquea hasta {@code checkoutTimeoutMs}
 * esperando una conexi&oacute;n liberada.</p>
 *
 * <p>El pool es propiedad compartida: varias instancias de {@link Session} pueden
 * sacar y devolver conexiones del mismo pool. {@link Session#close()} devuelve la
 * conexi&oacute;n al pool en lugar de cerrarla definitivamente.</p>
 */
public final class ConnectionPool {

    private static final Logger logger = Logger.getLogger(ConnectionPool.class.getName());

    private final String url;
    private final String user;
    private final String password;
    private final int maxConnections;
    private final long checkoutTimeoutMs;

    private final Queue<Connection> idle = new LinkedList<Connection>();
    private int created = 0;
    private boolean shutdown = false;

    /**
     * Crea un pool de conexiones.
     *
     * @param url              URL JDBC
     * @param user             usuario de BD (puede ser {@code null})
     * @param password         contraseña de BD (puede ser {@code null})
     * @param maxConnections   n&uacute;mero m&aacute;ximo de conexiones simultáneas
     * @param checkoutTimeoutMs m&aacute;ximo tiempo de espera (ms) por una conexión libre
     * @throws SQLException si no se puede crear la primera conexión
     */
    public ConnectionPool(String url, String user, String password,
            int maxConnections, long checkoutTimeoutMs) throws SQLException {
        this.url = url;
        this.user = user;
        this.password = password;
        this.maxConnections = maxConnections;
        this.checkoutTimeoutMs = checkoutTimeoutMs;
        // Valida que se pueda conectar creando y cerrando una conexión de prueba.
        Connection test = newConnection();
        test.close();
    }

    /** Devuelve una conexión del pool o espera hasta agotar el timeout. */
    public synchronized Connection checkout() throws SQLException {
        if (shutdown) {
            throw new SQLException("Connection pool is shut down");
        }
        long deadline = System.currentTimeMillis() + checkoutTimeoutMs;
        while (true) {
            Connection c = idle.poll();
            if (c != null) {
                try {
                    if (c.isValid(2)) {
                        return c;
                    }
                    c.close();
                    created--;
                } catch (SQLException e) {
                    created--;
                }
            }
            if (created < maxConnections) {
                created++;
                return newConnection();
            }
            long remaining = deadline - System.currentTimeMillis();
            if (remaining <= 0) {
                throw new SQLException("Connection pool exhausted after " + checkoutTimeoutMs + " ms");
            }
            try {
                wait(remaining);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                throw new SQLException("Interrupted while waiting for connection", e);
            }
        }
    }

    /** Devuelve una conexión al pool para ser reutilizada. */
    public synchronized void checkin(Connection c) {
        if (c == null || shutdown) {
            try {
                if (c != null) {
                    c.close();
                }
            } catch (SQLException e) {
                logger.log(Level.WARNING, "Error closing connection on checkin", e);
            }
            return;
        }
        try {
            if (!c.getAutoCommit()) {
                c.rollback();
                c.setAutoCommit(true);
            }
            if (c.isValid(2)) {
                idle.offer(c);
                notifyAll();
                return; // conexion reutilizable: created se mantiene
            }
            // conexion invalida: se descarta y se reduce el contador
            c.close();
            created--;
        } catch (SQLException e) {
            logger.log(Level.WARNING, "Error checking connection back into pool", e);
            try {
                c.close();
            } catch (SQLException ignored) {
            }
            created--;
        }
    }

    /** Cierra todas las conexiones del pool. */
    public synchronized void shutdown() {
        shutdown = true;
        Connection c;
        while ((c = idle.poll()) != null) {
            try {
                c.close();
            } catch (SQLException e) {
                logger.log(Level.WARNING, "Error closing pooled connection", e);
            }
        }
        created = 0;
        notifyAll();
    }

    private Connection newConnection() throws SQLException {
        if (user == null || user.isEmpty()) {
            return java.sql.DriverManager.getConnection(url);
        }
        return java.sql.DriverManager.getConnection(url, user, password);
    }

    /** N&uacute;mero de conexiones creadas (activas + idle). */
    public synchronized int getCreatedCount() {
        return created;
    }

    /** N&uacute;mero de conexiones idle disponibles. */
    public synchronized int getIdleCount() {
        return idle.size();
    }
}
