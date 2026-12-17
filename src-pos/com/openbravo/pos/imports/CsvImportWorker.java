//    uniCenta oPOS  - Touch Friendly Point Of Sale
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

import java.util.logging.Level;
import java.util.logging.Logger;
import javax.swing.SwingWorker;

/**
 * Ejecuta la importación CSV en un hilo de fondo para no bloquear la EDT de
 * Swing durante el procesamiento de archivos grandes. El resultado se entrega
 * en {@link #done()} para actualizar la UI de forma segura.
 */
public class CsvImportWorker extends SwingWorker<CsvImportService.CsvImportResult, Void> {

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

    @Override
    protected CsvImportService.CsvImportResult doInBackground() throws Exception {
        return csvImportService.importCsv(
            fileName, delimiter,
            referenceColumn, nameColumn, barcodeColumn,
            buyColumn, sellColumn, categoryColumn,
            defaultCategoryId, inCatalogue, sellIncTax, taxCategoryId
        );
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
