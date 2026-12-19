//    uniCenta oPOS  -  Touch Friendly Point Of Sale
//    Copyright (c) 2026-2027 @vendese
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

import java.util.concurrent.Callable;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.ThreadFactory;
import java.util.concurrent.TimeUnit;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Serializa las operaciones de base de datos de fondo en un unico hilo.
 *
 * <p>La aplicacion comparte una unica instancia ({@link #shared()}) para que
 * dos tareas de fondo nunca usen la misma {@link Session} a la vez. Las tareas
 * se ejecutan en orden FIFO en un hilo daemon identificado; este hilo nunca
 * debe tocar componentes Swing (las actualizaciones de UI se publican desde el
 * llamador mediante {@code EventQueue.invokeLater} o {@code SwingWorker}).</p>
 */
public final class DatabaseExecutor {

    private static final Logger logger = Logger.getLogger("com.openbravo.data.loader.DatabaseExecutor");

    private static final String THREAD_NAME = "vendese-database";

    private static final class SharedHolder {
        static final DatabaseExecutor INSTANCE = new DatabaseExecutor(THREAD_NAME);
    }

    private final ExecutorService executor;
    private final ThreadLocal<Boolean> databaseThread = new ThreadLocal<Boolean>();

    /** Crea un ejecutor de un solo hilo daemon con el nombre indicado. */
    public DatabaseExecutor(final String threadName) {
        executor = Executors.newSingleThreadExecutor(new ThreadFactory() {
            @Override
            public Thread newThread(Runnable runnable) {
                Thread thread = new Thread(runnable, threadName);
                thread.setDaemon(true);
                return thread;
            }
        });
    }

    /** Instancia compartida por toda la aplicacion. */
    public static DatabaseExecutor shared() {
        return SharedHolder.INSTANCE;
    }

    /**
     * Encola una tarea con resultado. El {@link Future} devuelto puede
     * esperarse desde un hilo de fondo (nunca desde la EDT).
     */
    public <T> Future<T> submit(final Callable<T> task) {
        return executor.submit(new Callable<T>() {
            @Override
            public T call() throws Exception {
                return runInDatabaseThread(task);
            }
        });
    }

    /** Encola una tarea sin resultado. */
    public Future<?> execute(final Runnable task) {
        return executor.submit(new Runnable() {
            @Override
            public void run() {
                try {
                    runInDatabaseThread(new Callable<Void>() {
                        @Override
                        public Void call() throws Exception {
                            task.run();
                            return null;
                        }
                    });
                } catch (Exception e) {
                    logger.log(Level.SEVERE, "Error en tarea de base de datos", e);
                }
            }
        });
    }

    /** Indica si el hilo actual esta ejecutando una tarea de este ejecutor. */
    public boolean isDatabaseThread() {
        return Boolean.TRUE.equals(databaseThread.get());
    }

    public void shutdown() {
        executor.shutdown();
    }

    public boolean awaitTermination(long timeout, TimeUnit unit) throws InterruptedException {
        return executor.awaitTermination(timeout, unit);
    }

    private <T> T runInDatabaseThread(Callable<T> task) throws Exception {
        databaseThread.set(Boolean.TRUE);
        try {
            return task.call();
        } finally {
            databaseThread.remove();
        }
    }

    /** Utilidad para propagar la causa real de un {@link ExecutionException}. */
    public static Exception unwrap(ExecutionException e) {
        Throwable cause = e.getCause();
        if (cause instanceof Exception) {
            return (Exception) cause;
        }
        if (cause instanceof Error) {
            throw (Error) cause;
        }
        return new RuntimeException(cause);
    }
}
