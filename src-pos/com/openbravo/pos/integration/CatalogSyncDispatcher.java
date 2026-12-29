//    vendese - Touch Friendly Point Of Sale
//
//    This file is part of vendese (GPLv3). See LICENSE.md.
package com.openbravo.pos.integration;

import com.openbravo.basic.BasicException;
import com.openbravo.data.loader.Session;
import com.openbravo.pos.forms.AppProperties;
import com.openbravo.pos.forms.AppViewConnection;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Dispatcher de sincronización incremental de catálogo (Fase 3).
 * Ejecuta en su propio hilo daemon, consulta {@code GET /catalog/changes}
 * en cada ciclo y aplica cambios a CATEGORIES/PRODUCTS/TAXES locales.
 * Nunca bloquea la venta ni la UI: cualquier falla solo registra un warning.
 */
public final class CatalogSyncDispatcher implements Runnable {

    private static final Logger logger = Logger.getLogger("com.openbravo.pos.integration.CatalogSyncDispatcher");

    private final AppProperties props;
    private final IntegrationConfig config;
    private volatile boolean running;
    private Thread thread;
    private volatile String lastSyncSince;

    public CatalogSyncDispatcher(AppProperties props, IntegrationConfig config) {
        this.props = props;
        this.config = config;
    }

    public void start() {
        if (running) {
            return;
        }
        running = true;
        thread = new Thread(this, "vendese-catalog-sync");
        thread.setDaemon(true);
        thread.start();
        logger.info("OmniFlow catalog sync dispatcher started (poll every " + config.getPollSeconds() + "s)");
    }

    public void stop() {
        running = false;
        if (thread != null) {
            thread.interrupt();
        }
    }

    @Override
    public void run() {
        while (running) {
            try {
                com.openbravo.data.loader.Session session = AppViewConnection.createSession(props);
                try {
                    pollOnce(session);
                } finally {
                    session.close();
                }
            } catch (Exception e) {
                logger.log(Level.WARNING, "Error in catalog sync cycle", e);
            }
            try {
                Thread.sleep(config.getPollSeconds() * 1000L);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                running = false;
            }
        }
    }

    private void pollOnce(Session session) throws BasicException {
        String cursor = lastSyncSince;
        int total = 0;
        int pages = 0;
        while (true) {
            CatalogSync.SyncResult result = CatalogSync.sync(session, cursor);
            if (result.count < 0) {
                break;
            }
            total += result.count;
            cursor = result.nextCursor;
            pages++;
            if (!result.hasMore || pages >= 50) {
                break;
            }
        }
        if (cursor != null) {
            lastSyncSince = cursor;
        }
        if (total > 0) {
            logger.info("Catalog sync: " + total + " ítems sincronizados");
        }
    }
}
