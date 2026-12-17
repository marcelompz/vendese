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
//    along with uniCenta oPOS.  If not, see <http://www.gnu.org/licenses/>

package com.openbravo.pos.imports;

import static org.junit.Assert.*;
import org.junit.Test;
import com.openbravo.pos.imports.CsvImportService.CsvImportResult;
import com.openbravo.pos.imports.CsvImportService.HeaderInfo;
import com.openbravo.pos.imports.CsvImportService.ImportStats;

/**
 * Tests for the data result classes of CsvImportService.
 * Estas clases no dependen de Session ni de DataLogic*, por lo que pueden
 * probarse sin mocks.
 */
public class CsvImportServiceTest {

    @Test
    public void csvImportResultSuccess() {
        Object data = new Object();
        CsvImportResult r = CsvImportResult.success(data);
        assertTrue(r.success);
        assertNull(r.errorMessage);
        assertSame(data, r.data);
    }

    @Test
    public void csvImportResultError() {
        CsvImportResult r = CsvImportResult.error("fallo de importacion");
        assertFalse(r.success);
        assertEquals("fallo de importacion", r.errorMessage);
        assertNull(r.data);
    }

    @Test
    public void headerInfoStoresValues() {
        String[] headers = {"ref", "name", "price"};
        HeaderInfo hi = new HeaderInfo(headers, 42);
        assertSame(headers, hi.headers);
        assertEquals(42, hi.rowCount);
    }

    @Test
    public void importStatsStoresValues() {
        ImportStats s = new ImportStats(10, 5, 2, 1, 0, 3, 0, 0);
        assertEquals(10, s.newRecords);
        assertEquals(5, s.priceUpdates);
        assertEquals(2, s.invalidRecords);
        assertEquals(1, s.missingData);
        assertEquals(0, s.noChanges);
        assertEquals(3, s.badPrice);
        assertEquals(0, s.badCategories);
        assertEquals(0, s.imageWarnings);
    }
}
