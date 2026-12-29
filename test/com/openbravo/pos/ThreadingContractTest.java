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

package com.openbravo.pos;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

import com.openbravo.data.loader.DatabaseExecutor;
import com.openbravo.pos.imports.CsvImportWorker;
import java.awt.EventQueue;
import java.io.BufferedReader;
import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import javax.swing.SwingUtilities;
import javax.swing.SwingWorker;
import org.junit.Test;

/**
 * Contrato de hilos de la Fase D:
 * <ul>
 *   <li>las tareas de BD de fondo se serializan en un unico hilo daemon;</li>
 *   <li>ese hilo nunca es la EDT;</li>
 *   <li>la importacion CSV usa SwingWorker + DatabaseExecutor;</li>
 *   <li>las actualizaciones de UI de reportes/actualizaciones se publican en la EDT.</li>
 * </ul>
 */
public class ThreadingContractTest {

    private static final String[] SOURCE_ROOTS = {"src-pos", "src-data", "src-beans"};
    private static final String UPDATES_SERVICE =
            "src-pos/com/openbravo/pos/updates/UpdateService.java";
    private static final String OUTBOX_DISPATCHER =
            "src-pos/com/openbravo/pos/integration/OutboxDispatcher.java";
    private static final String DATABASE_EXECUTOR =
            "src-data/com/openbravo/data/loader/DatabaseExecutor.java";
    private static final String FISCAL_OUTBOX_DISPATCHER =
            "src-pos/com/openbravo/pos/fiscal/facturasend/FiscalOutboxDispatcher.java";
    private static final String CATALOG_SYNC_DISPATCHER =
            "src-pos/com/openbravo/pos/integration/CatalogSyncDispatcher.java";

    @Test
    public void databaseExecutorSerializesTasksOnSingleDaemonThreadOffEdt() throws Exception {
        final DatabaseExecutor executor = new DatabaseExecutor("test-database-thread");
        try {
            final List<Integer> order = Collections.synchronizedList(new ArrayList<Integer>());
            final Set<Long> threadIds = Collections.synchronizedSet(new HashSet<Long>());
            final AtomicBoolean ranOnEdt = new AtomicBoolean(false);
            final AtomicBoolean reportedDatabaseThread = new AtomicBoolean(false);

            Callable<Integer> first = new Callable<Integer>() {
                @Override
                public Integer call() {
                    order.add(1);
                    threadIds.add(Long.valueOf(Thread.currentThread().getId()));
                    ranOnEdt.set(EventQueue.isDispatchThread());
                    reportedDatabaseThread.set(executor.isDatabaseThread());
                    assertEquals("test-database-thread", Thread.currentThread().getName());
                    assertTrue(Thread.currentThread().isDaemon());
                    return Integer.valueOf(10);
                }
            };
            Callable<Integer> second = new Callable<Integer>() {
                @Override
                public Integer call() {
                    order.add(2);
                    threadIds.add(Long.valueOf(Thread.currentThread().getId()));
                    reportedDatabaseThread.set(reportedDatabaseThread.get()
                            && executor.isDatabaseThread());
                    return Integer.valueOf(20);
                }
            };

            Future<Integer> f1 = executor.submit(first);
            Future<Integer> f2 = executor.submit(second);
            assertEquals(Integer.valueOf(10), f1.get(5, TimeUnit.SECONDS));
            assertEquals(Integer.valueOf(20), f2.get(5, TimeUnit.SECONDS));

            assertEquals(Arrays.asList(1, 2), order);
            assertEquals(1, threadIds.size());
            assertFalse("DatabaseExecutor no debe ejecutar en la EDT", ranOnEdt.get());
            assertTrue(reportedDatabaseThread.get());
            assertFalse(executor.isDatabaseThread());
        } finally {
            executor.shutdown();
            assertTrue(executor.awaitTermination(5, TimeUnit.SECONDS));
        }
    }

    @Test
    public void databaseExecutorSubmittedFromEdtStillRunsOffEdt() throws Exception {
        final DatabaseExecutor executor = new DatabaseExecutor("test-edt-origin");
        try {
            final Future<Boolean>[] holder = new Future[1];
            SwingUtilities.invokeAndWait(new Runnable() {
                @Override
                public void run() {
                    holder[0] = executor.submit(new Callable<Boolean>() {
                        @Override
                        public Boolean call() {
                            return Boolean.valueOf(EventQueue.isDispatchThread());
                        }
                    });
                }
            });
            assertNotNull(holder[0]);
            assertFalse(holder[0].get(5, TimeUnit.SECONDS).booleanValue());
        } finally {
            executor.shutdown();
            executor.awaitTermination(5, TimeUnit.SECONDS);
        }
    }

    @Test
    public void databaseExecutorPropagatesFailuresAndStaysAlive() throws Exception {
        final DatabaseExecutor executor = new DatabaseExecutor("test-errors");
        try {
            Future<String> failed = executor.submit(new Callable<String>() {
                @Override
                public String call() throws Exception {
                    throw new SQLException("fallo de prueba");
                }
            });
            try {
                failed.get(5, TimeUnit.SECONDS);
                org.junit.Assert.fail("Debe propagar ExecutionException");
            } catch (ExecutionException e) {
                Exception cause = DatabaseExecutor.unwrap(e);
                assertTrue(cause instanceof SQLException);
                assertEquals("fallo de prueba", cause.getMessage());
            }

            final AtomicInteger ran = new AtomicInteger();
            Future<?> runnable = executor.execute(new Runnable() {
                @Override
                public void run() {
                    ran.incrementAndGet();
                    throw new RuntimeException("error de runnable");
                }
            });
            runnable.get(5, TimeUnit.SECONDS);
            Future<Integer> next = executor.submit(new Callable<Integer>() {
                @Override
                public Integer call() {
                    ran.incrementAndGet();
                    return Integer.valueOf(1);
                }
            });
            assertEquals(Integer.valueOf(1), next.get(5, TimeUnit.SECONDS));
            assertEquals(2, ran.get());
        } finally {
            executor.shutdown();
            executor.awaitTermination(5, TimeUnit.SECONDS);
        }
    }

    @Test
    public void csvImportWorkerUsesSwingWorkerAndDatabaseExecutor() throws Exception {
        assertTrue(SwingWorker.class.isAssignableFrom(CsvImportWorker.class));
        String source = read("src-pos/com/openbravo/pos/imports/CsvImportWorker.java");
        assertTrue("El worker debe enrutar la BD por DatabaseExecutor",
                source.contains("DatabaseExecutor.shared().submit"));
        assertTrue("El worker debe publicar progreso en segundo plano",
                source.contains("publish(percent)"));
        assertTrue("El worker debe procesar progreso en la EDT",
                source.contains("protected void process("));
        String view = read("src-pos/com/openbravo/pos/imports/JPanelCSVImport.java");
        assertTrue(view.contains("SwingWorker.StateValue.DONE"));
        assertTrue(view.contains("requestCancel"));
    }

    @Test
    public void swingWorkerPublishesDoneOnEdt() throws Exception {
        final CountDownLatch done = new CountDownLatch(1);
        final AtomicBoolean backgroundWasEdt = new AtomicBoolean(true);
        final AtomicBoolean doneWasEdt = new AtomicBoolean(false);
        new SwingWorker<Boolean, Void>() {
            @Override
            protected Boolean doInBackground() {
                backgroundWasEdt.set(EventQueue.isDispatchThread());
                return Boolean.TRUE;
            }

            @Override
            protected void done() {
                try {
                    get();
                    doneWasEdt.set(EventQueue.isDispatchThread());
                } catch (Exception e) {
                    doneWasEdt.set(false);
                } finally {
                    done.countDown();
                }
            }
        }.execute();
        assertTrue("done() no se ejecuto a tiempo", done.await(5, TimeUnit.SECONDS));
        assertFalse(backgroundWasEdt.get());
        assertTrue("done() debe ejecutarse en la EDT", doneWasEdt.get());
    }

    @Test
    public void reportLoadingDoesNotTouchSessionInBackground() throws Exception {
        String source = read("src-pos/com/openbravo/pos/reports/JPanelReport.java");
        assertTrue(source.contains("new SwingWorker<JasperReport, Void>()"));
        int start = source.indexOf("private void loadReportAsync()");
        int end = source.indexOf("}.execute();", start);
        assertTrue(start >= 0 && end > start);
        String block = source.substring(start, end);
        assertTrue(block.contains("JasperReportLoader.load"));
        assertFalse("El fondo del informe no debe consultar Session",
                block.contains("getSentence("));
        assertFalse("El fondo del informe no debe usar la conexion",
                block.contains("getConnection("));
        assertFalse("El fondo del informe no debe tocar componentes Swing",
                block.contains(".setText("));
    }

    @Test
    public void onlyDocumentedDaemonThreadsAreCreatedDirectly() throws Exception {
        List<String> directThreads = new ArrayList<String>();
        for (String path : allJavaSources()) {
            String code = stripComments(read(path));
            if (code.matches("(?s).*\\bnew\\s+Thread\\s*\\(.*")) {
                directThreads.add(path.replace('\\', '/'));
            }
        }
        Collections.sort(directThreads);
        List<String> expected = Arrays.asList(DATABASE_EXECUTOR, OUTBOX_DISPATCHER, UPDATES_SERVICE, FISCAL_OUTBOX_DISPATCHER, CATALOG_SYNC_DISPATCHER);
        Collections.sort(expected);
        assertEquals("Solo los hilos daemon documentados pueden usar new Thread directamente",
                expected, directThreads);
        for (String path : expected) {
            assertTrue(path + " debe marcar su hilo como daemon",
                    stripComments(read(path)).matches("(?s).*setDaemon\\s*\\(\\s*true\\s*\\).*"));
        }
    }

    private static String read(String path) throws IOException {
        File file = new File(path);
        assertTrue("Falta archivo fuente esperado: " + path, file.isFile());
        BufferedReader reader = new BufferedReader(
                new InputStreamReader(new FileInputStream(file), "UTF-8"));
        try {
            StringBuilder builder = new StringBuilder();
            String line;
            while ((line = reader.readLine()) != null) {
                builder.append(line).append('\n');
            }
            return builder.toString();
        } finally {
            reader.close();
        }
    }

    private static String stripComments(String source) {
        StringBuilder out = new StringBuilder(source.length());
        String noBlocks = source.replaceAll("(?s)/\\*.*?\\*/", "");
        String[] lines = noBlocks.split("\n");
        for (String line : lines) {
            int idx = line.indexOf("//");
            out.append(idx >= 0 ? line.substring(0, idx) : line).append('\n');
        }
        return out.toString();
    }

    private static List<String> allJavaSources() {
        List<String> result = new ArrayList<String>();
        for (String root : SOURCE_ROOTS) {
            collect(new File(root), result);
        }
        return result;
    }

    private static void collect(File file, List<String> result) {
        File[] children = file.listFiles();
        if (children == null) {
            return;
        }
        for (File child : children) {
            if (child.isDirectory()) {
                collect(child, result);
            } else if (child.getName().endsWith(".java")) {
                result.add(child.getPath().replace('\\', '/'));
            }
        }
    }
}
