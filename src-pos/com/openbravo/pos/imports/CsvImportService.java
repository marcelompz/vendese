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

package com.openbravo.pos.imports;

import com.openbravo.pos.ticket.TaxInfo;
import com.csvreader.CsvReader;
import com.openbravo.basic.BasicException;
import com.openbravo.data.loader.Session;
import com.openbravo.data.user.SaveProvider;
import com.openbravo.pos.forms.DataLogicSales;
import com.openbravo.pos.forms.DataLogicSystem;
import com.openbravo.pos.sales.TaxesLogic;
import com.openbravo.pos.ticket.ProductInfoExt;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.logging.Level;
import java.util.logging.Logger;
import javax.imageio.ImageIO;
import org.apache.commons.lang.StringUtils;

public class CsvImportService {

    private static final Logger logger = Logger.getLogger(CsvImportService.class.getName());
    
    private static final String CATEGORY_DISABLE_TEXT = "[ USE DEFAULT CATEGORY ]";
    private static final String REJECT_BAD_CATEGORIES_TEXT = "[ REJECT ITEMS WITH BAD CATEGORIES ]";

    private final Session session;
    private final DataLogicSales dlSales;
    private final DataLogicSystem dlSystem;
    private TaxesLogic taxesLogic;
    private final SaveProvider saveProvider;
    private final Map<String, String> categoryMap = new HashMap<>();
    private final List<String> badCategories = new ArrayList<>();
    private final List<String> headers = new ArrayList<>();

    private int currentRecord = 0;
    private int rowCount = 0;
    private int newRecords = 0;
    private int invalidRecords = 0;
    private int priceUpdates = 0;
    private int missingData = 0;
    private int noChanges = 0;
    private int badPrice = 0;
    private int imageWarnings = 0;

    private String productReference;
    private String productBarcode;
    private String productName;
    private String category;
    private Double productBuyPrice;
    private Double productSellPrice;
    private Double originalTaxRate;
    private BufferedImage productImage = null;
    private String imageHeader = null;
    private Double taxRate;

    private final Map<String, String> recordTypeCache = new HashMap<>();
    private final Map<String, ProductInfoExt> productInfoCache = new HashMap<>();

    public CsvImportService(Session session) {
        this.session = session;
        this.dlSales = new DataLogicSales();
        this.dlSales.init(session);
        this.dlSystem = new DataLogicSystem();
        this.dlSystem.init(session);
        
        this.saveProvider = new SaveProvider(
            dlSales.getProductCatUpdate(),
            dlSales.getProductCatInsert(),
            dlSales.getProductCatDelete()
        );
    }

    public DataLogicSales getDlSales() {
        return dlSales;
    }

    public void initializeTaxesAndCategories() throws BasicException {
        taxesLogic = new TaxesLogic(dlSales.getTaxList().<TaxInfo>list());
        
        // Build category map
        categoryMap.clear();
        for (Object category : dlSales.getCategoriesList().list()) {
            categoryMap.put(category.toString(), category.toString());
        }
    }

    public CsvImportResult readHeaders(String csvFileName, char delimiter) throws IOException {
        File f = new File(csvFileName);
        if (!f.exists()) {
            return new CsvImportResult(false, "Unable to locate " + csvFileName, null);
        }

        CsvReader reader = new CsvReader(csvFileName);
        reader.setDelimiter(delimiter);
        reader.readHeaders();

        if (reader.getHeaderCount() < 5) {
            reader.close();
            return new CsvImportResult(false, "Insufficient headers found in file", null);
        }

        headers.clear();
        headers.add("");
        int headerCount = reader.getHeaderCount();
        String[] headerArray = new String[headerCount];
        for (int i = 0; i < headerCount; i++) {
            headerArray[i] = reader.getHeader(i);
            headers.add(headerArray[i]);
        }

        rowCount = 0;
        while (reader.readRecord()) {
            rowCount++;
        }
        reader.close();

        return new CsvImportResult(true, null, new HeaderInfo(headerArray, rowCount));
    }

    public CsvImportResult importCsv(String csvFileName, char delimiter, 
            String refHeader, String nameHeader, String barcodeHeader,
            String buyHeader, String sellHeader, String categoryHeader,
            String defaultCategoryId, boolean inCatalogue, boolean sellIncTax,
            String taxCategoryId) throws IOException {
        return importCsv(csvFileName, delimiter, refHeader, nameHeader, barcodeHeader,
                buyHeader, sellHeader, categoryHeader, defaultCategoryId,
                inCatalogue, sellIncTax, taxCategoryId, null);
    }

    public CsvImportResult importCsv(String csvFileName, char delimiter,
            String refHeader, String nameHeader, String barcodeHeader,
            String buyHeader, String sellHeader, String categoryHeader,
            String defaultCategoryId, boolean inCatalogue, boolean sellIncTax,
            String taxCategoryId, ImportProgress progress) throws IOException {

        File f = new File(csvFileName);
        if (!f.exists()) {
            return new CsvImportResult(false, "Unable to locate " + csvFileName, null);
        }

        resetCounters();
        badCategories.clear();
        recordTypeCache.clear();
        productInfoCache.clear();
        productImage = null;
        
        CsvReader reader = new CsvReader(csvFileName);
        reader.setDelimiter(delimiter);
        reader.readHeaders();

        imageHeader = detectImageHeader();
        File baseDir = new File(csvFileName).getParentFile();

        try {
            session.begin();
        } catch (SQLException e) {
            logger.log(Level.SEVERE, "Unable to begin import transaction", e);
        }

        boolean cancelled = false;
        int total = rowCount;
        while (reader.readRecord()) {
            if (progress != null && progress.isCancelled()) {
                cancelled = true;
                break;
            }
            processRecord(reader, refHeader, nameHeader, barcodeHeader,
                buyHeader, sellHeader, categoryHeader,
                defaultCategoryId, inCatalogue, sellIncTax, taxCategoryId, baseDir);
            currentRecord++;
            if (progress != null && (currentRecord % 50 == 0 || (total > 0 && currentRecord >= total))) {
                int percent = total > 0 ? Math.min(100, (int) (currentRecord * 100L / total)) : -1;
                progress.onProgress(currentRecord, total, percent);
            }
        }

        try {
            reader.close();
        } catch (Exception e) {
            logger.log(Level.SEVERE, "Unable to close CSV reader", e);
        }

        if (cancelled) {
            try {
                session.rollback();
            } catch (SQLException e) {
                logger.log(Level.SEVERE, "Unable to rollback cancelled import transaction", e);
            }
            return CsvImportResult.error("Importación cancelada");
        }

        try {
            session.commit();
        } catch (SQLException e) {
            logger.log(Level.SEVERE, "Unable to commit import transaction", e);
            try {
                session.rollback();
            } catch (SQLException se) {
                logger.log(Level.SEVERE, "Unable to rollback import transaction", se);
            }
        }

        return new CsvImportResult(true, null, new ImportStats(
            newRecords, priceUpdates, invalidRecords, missingData, 
            noChanges, badPrice, badCategories.size(), imageWarnings
        ));
    }

    private void processRecord(CsvReader reader, String refHeader, String nameHeader, 
            String barcodeHeader, String buyHeader, String sellHeader,
            String categoryHeader, String defaultCategoryId, boolean inCatalogue,
            boolean sellIncTax, String taxCategoryId, File baseDir) throws IOException {

        productReference = reader.get(refHeader);
        productName = reader.get(nameHeader);
        productBarcode = reader.get(barcodeHeader);
        String buyPriceStr = reader.get(buyHeader);
        String sellPriceStr = reader.get(sellHeader);
        category = reader.get(categoryHeader);
        productImage = loadProductImage(reader.get(imageHeader), baseDir);

        buyPriceStr = StringUtils.replaceChars(buyPriceStr, "$", "");
        sellPriceStr = StringUtils.replaceChars(sellPriceStr, "$", "");

        String categoryId = getCategoryId(category, defaultCategoryId);

        if (validateNumber(buyPriceStr)) {
            productBuyPrice = Double.parseDouble(buyPriceStr);
        } else {
            productBuyPrice = null;
        }

        if (validateNumber(sellPriceStr)) {
            productSellPrice = getSellPrice(sellPriceStr, sellIncTax, taxCategoryId);
        } else {
            productSellPrice = null;
        }

        String errorMsg = "Missing data or Invalid number";
        if ("Bad Category".equals(categoryId)) {
            errorMsg = "Bad category details";
        }

        if (productReference.isEmpty() || productName.isEmpty() || productBarcode.isEmpty()
                || buyPriceStr.isEmpty() || sellPriceStr.isEmpty()
                || productBuyPrice == null || productSellPrice == null
                || "Bad Category".equals(categoryId)) {
            if (productBuyPrice == null || productSellPrice == null) {
                badPrice++;
            } else {
                missingData++;
            }
            createCSVEntry(errorMsg, null, null);
        } else {
            String recordType = getRecordType();
            switch (recordType) {
                case "new":
                    createProduct("new", inCatalogue, taxCategoryId);
                    newRecords++;
                    createCSVEntry("New product", null, null);
                    break;
                case "name error":
                case "barcode error":
                case "reference error":
                case "Duplicate Reference found.":
                case "Duplicate Barcode found.":
                case "Duplicate Description found.":
                case "Exception":
                    invalidRecords++;
                    createCSVEntry(recordType, null, null);
                    break;
                default:
                    updateRecord(recordType, inCatalogue, taxCategoryId);
                    break;
            }
        }
    }

    private String detectImageHeader() {
        for (String h : headers) {
            if (h == null) continue;
            String low = h.toLowerCase();
            if (low.contains("image") || low.contains("imagen") || low.contains("foto")
                    || low.contains("photo") || low.contains("path") || low.contains("ruta")) {
                return h;
            }
        }
        return null;
    }

    private BufferedImage loadProductImage(String imagePath, File baseDir) {
        if (imagePath == null || imagePath.trim().isEmpty()) {
            return null;
        }
        File imgFile = new File(imagePath.trim());
        if (!imgFile.exists() && baseDir != null) {
            imgFile = new File(baseDir, imagePath.trim());
        }
        if (!imgFile.exists()) {
            imageWarnings++;
            return null;
        }
        try {
            BufferedImage img = ImageIO.read(imgFile);
            if (img == null) {
                imageWarnings++;
            }
            return img;
        } catch (Exception ex) {
            imageWarnings++;
            return null;
        }
    }

    private boolean validateNumber(String testString) {
        try {
            Double.parseDouble(testString);
            return true;
        } catch (NumberFormatException e) {
            return false;
        }
    }

    private String getCategoryId(String category, String defaultCategoryId) {
        if (!CATEGORY_DISABLE_TEXT.equals(category)) {
            String cat = categoryMap.get(category);
            if (cat != null) {
                return cat;
            }
        }

        if (!badCategories.contains(category)) {
            badCategories.add(category.trim());
        }
        return REJECT_BAD_CATEGORIES_TEXT.equals(defaultCategoryId) ? "Bad Category" : defaultCategoryId;
    }

    private Double getSellPrice(String pSellPrice, boolean sellIncTax, String taxCategoryId) {
        if (sellIncTax) {
            taxRate = taxesLogic.getTaxRate(taxCategoryId);
            return (Double.parseDouble(pSellPrice) / (1 + taxRate));
        } else {
            return Double.parseDouble(pSellPrice);
        }
    }

    private void updateRecord(String pID, boolean inCatalogue, String taxCategoryId) {
        try {
            ProductInfoExt prodInfo = productInfoCache.get(pID);
            if (prodInfo == null) {
                prodInfo = dlSales.getProductInfo(pID);
                productInfoCache.put(pID, prodInfo);
            }
            originalTaxRate = taxesLogic.getTaxRate(prodInfo.getTaxCategoryID());
            Double oldBuyPrice = prodInfo.getPriceBuy();
            Double oldSellPrice = prodInfo.getPriceSell();
            Double priceSellTaxIncluded = productSellPrice * (1 + originalTaxRate);

            if (!Objects.equals(oldBuyPrice, productBuyPrice) || !Objects.equals(oldSellPrice, priceSellTaxIncluded)) {
                createCSVEntry("Updated Price Details", oldBuyPrice, priceSellTaxIncluded);
                createProduct("update", inCatalogue, taxCategoryId);
                priceUpdates++;
            } else {
                noChanges++;
            }
        } catch (BasicException ex) {
            logger.log(Level.SEVERE, null, ex);
        }
    }

    private String getRecordType() {
        try {
            String key = productReference + "|" + productBarcode + "|" + productName;
            String cached = recordTypeCache.get(key);
            if (cached != null) {
                return cached;
            }
            Object[] params = new Object[3];
            params[0] = productReference;
            params[1] = productBarcode;
            params[2] = productName;
            String type = dlSystem.getProductRecordType(params);
            recordTypeCache.put(key, type);
            return type;
        } catch (BasicException ex) {
            logger.log(Level.SEVERE, null, ex);
        }
        return "Exception";
    }

    private void createProduct(String pType, boolean inCatalogue, String taxCategoryId) {
        Object[] myprod = new Object[25];
        myprod[0] = UUID.randomUUID().toString();
        myprod[1] = productReference;
        myprod[2] = productBarcode;
        myprod[3] = productName;
        myprod[4] = false;
        myprod[5] = false;
        myprod[6] = productBuyPrice;
        myprod[7] = productSellPrice;
        myprod[8] = getCategoryId(category, taxCategoryId);
        myprod[9] = taxCategoryId;
        myprod[10] = null;
        myprod[11] = productImage;
        myprod[12] = null;
        myprod[13] = null;
        myprod[14] = inCatalogue;
        myprod[15] = null;
        myprod[16] = null;
        myprod[17] = false;
        myprod[18] = false;
        myprod[19] = "<HTML>" + productName;
        myprod[20] = false;
        myprod[21] = false;
        myprod[22] = productName;
        myprod[23] = false;
        myprod[24] = 0.0;

        try {
            if ("new".equals(pType)) {
                saveProvider.insertData(myprod);
            } else {
                saveProvider.updateData(myprod);
            }
        } catch (BasicException ex) {
            logger.log(Level.SEVERE, null, ex);
        }
    }

    private void createCSVEntry(String csvError, Double previousBuy, Double previousSell) {
        Object[] myprod = new Object[11];
        myprod[0] = UUID.randomUUID().toString();
        myprod[1] = Integer.toString(currentRecord);
        myprod[2] = csvError;
        myprod[3] = productReference;
        myprod[4] = productBarcode;
        myprod[5] = productName;
        myprod[6] = productBuyPrice;
        myprod[7] = productSellPrice;
        myprod[8] = previousBuy;
        myprod[9] = previousSell;
        myprod[10] = category;
        try {
            dlSystem.execAddCSVEntry(myprod);
        } catch (BasicException ex) {
            logger.log(Level.SEVERE, null, ex);
        }
    }

    private void resetCounters() {
        currentRecord = 0;
        newRecords = 0;
        invalidRecords = 0;
        priceUpdates = 0;
        missingData = 0;
        noChanges = 0;
        badPrice = 0;
        imageWarnings = 0;
    }

    /**
     * Callback para operaciones largas: permite cancelar entre filas y
     * notificar el progreso al hilo de fondo (nunca toca Swing directamente).
     */
    public interface ImportProgress {
        boolean isCancelled();
        void onProgress(int processed, int total, int percent);
    }

    public static class HeaderInfo {
        public final String[] headers;
        public final int rowCount;

        public HeaderInfo(String[] headers, int rowCount) {
            this.headers = headers;
            this.rowCount = rowCount;
        }
    }

    public static class ImportStats {
        public final int newRecords;
        public final int priceUpdates;
        public final int invalidRecords;
        public final int missingData;
        public final int noChanges;
        public final int badPrice;
        public final int badCategories;
        public final int imageWarnings;

        public ImportStats(int newRecords, int priceUpdates, int invalidRecords, 
                int missingData, int noChanges, int badPrice, int badCategories, int imageWarnings) {
            this.newRecords = newRecords;
            this.priceUpdates = priceUpdates;
            this.invalidRecords = invalidRecords;
            this.missingData = missingData;
            this.noChanges = noChanges;
            this.badPrice = badPrice;
            this.badCategories = badCategories;
            this.imageWarnings = imageWarnings;
        }
    }

    public static class CsvImportResult {
        public final boolean success;
        public final String errorMessage;
        public final Object data;

        private CsvImportResult(boolean success, String errorMessage, Object data) {
            this.success = success;
            this.errorMessage = errorMessage;
            this.data = data;
        }

        public static CsvImportResult success(Object data) {
            return new CsvImportResult(true, null, data);
        }

        public static CsvImportResult error(String errorMessage) {
            return new CsvImportResult(false, errorMessage, null);
        }
    }
}