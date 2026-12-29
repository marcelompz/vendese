//    vendese - Touch Friendly Point Of Sale
//
//    This file is part of vendese (GPLv3). See LICENSE.md.
package com.openbravo.data.loader;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;
import static org.junit.Assume.assumeTrue;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.Test;

/**
 * Pruebas unitarias de {@link ConnectionPool}: checkout/checkin, límite de
 * conexiones, validación de conexiones muertas y cierre ordenado.
 */
public class ConnectionPoolTest {

    private static ConnectionPool newPool(int max) throws SQLException {
        return new ConnectionPool("jdbc:sqlite::memory:", "", "", max, 5000);
    }

    @Test
    public void checkoutAndCheckinReusesConnection() throws Exception {
        ConnectionPool pool = newPool(3);
        try {
            Connection c1 = pool.checkout();
            assertNotNull(c1);
            pool.checkin(c1);
            Connection c2 = pool.checkout();
            assertNotNull(c2);
            // Con pool max=3 y una solo salida, no debería crear más de 1 conexión.
            assertEquals(1, pool.getCreatedCount());
        } finally {
            pool.shutdown();
        }
    }

    @Test
    public void maxConnectionsLimit() throws Exception {
        ConnectionPool pool = newPool(2);
        try {
            List<Connection> held = new ArrayList<Connection>();
            held.add(pool.checkout());
            held.add(pool.checkout());
            assertEquals(2, pool.getCreatedCount());
            // El tercer checkout debe bloquear y fallar por timeout (pool max=2).
            boolean threw = false;
            try {
                pool.checkout();
            } catch (SQLException e) {
                threw = true;
            }
            assertTrue("Se esperaba SQLException por pool agotado", threw);
        } finally {
            pool.shutdown();
        }
    }

    @Test
    public void checkoutAfterCheckinReusesSlot() throws Exception {
        ConnectionPool pool = newPool(2);
        try {
            Connection c1 = pool.checkout();
            pool.checkin(c1);
            Connection c2 = pool.checkout();
            assertNotNull(c2);
            // Se reutiliza la conexión devuelta: creado sigue en 1.
            assertEquals(1, pool.getCreatedCount());
        } finally {
            pool.shutdown();
        }
    }

    @Test
    public void shutdownClosesPool() throws Exception {
        ConnectionPool pool = newPool(2);
        Connection c = pool.checkout();
        pool.checkin(c);
        pool.shutdown();
        boolean threw = false;
        try {
            pool.checkout();
        } catch (SQLException e) {
            threw = true;
        }
        assertTrue("checkout tras shutdown debe fallar", threw);
    }

    @Test
    public void concurrentCheckoutRespectsMax() throws Exception {
        final int max = 3;
        final int threads = 8;
        ConnectionPool pool = newPool(max);
        try {
            final CountDownLatch start = new CountDownLatch(1);
            final CountDownLatch done = new CountDownLatch(threads);
            final List<Throwable> errors = new ArrayList<Throwable>();
            final AtomicInteger maxCreated = new AtomicInteger(0);

            for (int i = 0; i < threads; i++) {
                new Thread(new Runnable() {
                    @Override
                    public void run() {
                        try {
                            start.await();
                            Connection c = pool.checkout();
                            try {
                                Thread.sleep(15);
                                int created = pool.getCreatedCount();
                                maxCreated.accumulateAndGet(created, Math::max);
                            } finally {
                                pool.checkin(c);
                            }
                        } catch (Throwable t) {
                            errors.add(t);
                        } finally {
                            done.countDown();
                        }
                    }
                }).start();
            }
            start.countDown();
            done.await();

            assertTrue("No hubieron errores inesperados: " + errors, errors.isEmpty());
            assertTrue("El pool no excedio el max de " + max + " conexiones (llegó a " + maxCreated.get() + ")",
                    maxCreated.get() <= max);
        } finally {
            pool.shutdown();
        }
    }
}
