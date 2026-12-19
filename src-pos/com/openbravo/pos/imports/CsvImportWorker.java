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

package com.openbravo.pos.imports;

import com.openbravo.data.loader.DatabaseExecutor;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.Future;
import java.util.logging.Level;
import java.util.logging.Logger;
import javax.swing.SwingWorker;

/**
 * Ejecuta la importacion CSV en un hilo de fondo para no bloquear la EDT de
 * Swing durante el procesamiento de archivos grandes.
 *
 * <p>El acceso a la base de datos se enruta por {@link DatabaseExecutor} para
 * serializarlo en el hilo unico de BD. El progreso se publica con
 * {@link #publish(Object)}/{@link #process(List)} y el resultado se entrega en
 * {@link #done()} (ambos en la EDT). La cancelacion es cooperativa: se comprueba
 * entre filas para poder hacer rollback de la transaccion en curso.</p>
 */
public class CsvImportWorker extends SwingWorker<CsvImportService.CsvImportResult, Integer> {

    private static final Logger logger = Logger.getLogger(CsvImportWorker.class.getName());

    private final CsvImportService csvImportService;
    private final String fileName;
    private final char delimiter;
    private final String referenceColumn;
    private final String nameColumn;
    private final String barcodeColumn;
    private final String buyColumn;
    private final String sellColumn;
    private final String categoryColumn;
    private final String defaultCategoryId;
    private final boolean inCatalogue;
    private final boolean sellIncTax;
    private final String taxCategoryId;
    private volatile boolean cancelRequested;

    private CsvImportWorker(CsvImportService csvImportService, String fileName, char delimiter,
            String referenceColumn, String nameColumn, String barcodeColumn,
            String buyColumn, String sellColumn, String categoryColumn,
            String defaultCategoryId, boolean inCatalogue, boolean sellIncTax,
            String taxCategoryId) {
        this.csvImportService = csvImportService;
        this.fileName = fileName;
        this.delimiter = delimiter;
        this.referenceColumn = referenceColumn;
        this.nameColumn = nameColumn;
        this.barcodeColumn = barcodeColumn;
        this.buyColumn = buyColumn;
        this.sellColumn = sellColumn;
        this.categoryColumn = categoryColumn;
        this.defaultCategoryId = defaultCategoryId;
        this.inCatalogue = inCatalogue;
        this.sellIncTax = sellIncTax;
        this.taxCategoryId = taxCategoryId;
    }

    /**
     * Crea un worker para importar un archivo CSV.
     */
    public static CsvImportWorker create(CsvImportService csvImportService, String fileName, char delimiter,
            String referenceColumn, String nameColumn, String barcodeColumn,
            String buyColumn, String sellColumn, String categoryColumn,
            String defaultCategoryId, boolean inCatalogue, boolean sellIncTax,
            String taxCategoryId) {
        return new CsvImportWorker(csvImportService, fileName, delimiter,
            referenceColumn, nameColumn, barcodeColumn, buyColumn, sellColumn,
            categoryColumn, defaultCategoryId, inCatalogue, sellIncTax, taxCategoryId);
    }

    /** Solicita cancelar la importacion en curso (rollback en la siguiente fila). */
    public void requestCancel() {
        cancelRequested = true;
    }

    public boolean isCancelRequested() {
        return cancelRequested;
    }

    @Override
    protected CsvImportService.CsvImportResult doInBackground() throws Exception {
        Future<CsvImportService.CsvImportResult> future = DatabaseExecutor.shared().submit(
            new Callable<CsvImportService.CsvImportResult>() {
                @Override
                public CsvImportService.CsvImportResult call() throws Exception {
                    CsvImportService.ImportProgress progress = new CsvImportService.ImportProgress() {
                        @Override
                        public boolean isCancelled() {
                            return cancelRequested || isCancelledWorker();
                        }

                        @Override
                        public void onProgress(int processed, int total, int percent) {
                            if (percent >= 0) {
                                publish(percent);
                            }
                        }
                    };
                    return csvImportService.importCsv(
                        fileName, delimiter,
                        referenceColumn, nameColumn, barcodeColumn,
                        buyColumn, sellColumn, categoryColumn,
                        defaultCategoryId, inCatalogue, sellIncTax, taxCategoryId,
                        progress
                    );
                }
            });
        try {
            return future.get();
        } catch (InterruptedException e) {
            future.cancel(true);
            Thread.currentThread().interrupt();
            throw e;
        } catch (ExecutionException e) {
            throw DatabaseExecutor.unwrap(e);
        }
    }

    private boolean isCancelledWorker() {
        return isCancelled();
    }

    @Override
    protected void process(List<Integer> chunks) {
        if (chunks != null && !chunks.isEmpty()) {
            int percent = chunks.get(chunks.size() - 1);
            if (percent >= 0 && percent <= 100) {
                setProgress(percent);
            }
        }
    }

    @Override
    protected void done() {
        try {
            CsvImportService.CsvImportResult result = get();
            if (result != null && result.data != null && result.data instanceof CsvImportService.ImportStats) {
                // Los listeners de UI se encargan de leer el resultado desde el evento de completado.
            }
        } catch (Exception e) {
            logger.log(Level.SEVERE, "Error en importación CSV en segundo plano", e);
        }
    }

    /**
     * Devuelve el resultado de la importación una vez completada. Puede lanzar
     * ExecutionException si falló en el hilo de fondo.
     */
    public CsvImportService.CsvImportResult getResult() throws Exception {
        return get();
    }
}
