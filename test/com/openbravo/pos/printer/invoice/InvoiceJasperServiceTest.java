package com.openbravo.pos.printer.invoice;

import static org.junit.Assert.*;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.junit.Test;

/**
 * Tests del relleno de filas en blanco de la factura Jasper.
 */
public class InvoiceJasperServiceTest {

    @Test
    public void padRowsFillsToMaxLinesWithEmptyStrings() {
        List<Map<String, ?>> rows = new ArrayList<Map<String, ?>>();
        InvoiceJasperService.padRows(rows);
        assertEquals(18, rows.size());
        for (Map<String, ?> row : rows) {
            assertEquals("", row.get("qty"));
            assertEquals("", row.get("description"));
            assertEquals("", row.get("unitPrice"));
            assertEquals("", row.get("amountExempt"));
            assertEquals("", row.get("amountTax5"));
            assertEquals("", row.get("amountTax10"));
        }
    }

    @Test
    public void padRowsKeepsExistingRows() {
        Map<String, Object> first = new HashMap<String, Object>();
        first.put("description", "Producto");
        List<Map<String, ?>> rows = new ArrayList<Map<String, ?>>();
        rows.add(first);
        InvoiceJasperService.padRows(rows);
        assertEquals(18, rows.size());
        assertSame(first, rows.get(0));
        assertEquals("Producto", rows.get(0).get("description"));
        assertEquals("", rows.get(1).get("description"));
    }
}
