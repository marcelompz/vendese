package com.openbravo.pos.fiscal.facturasend;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

/**
 * Escaping, serializacion y formato de numeros de {@link FiscalJson}.
 */
public class FiscalJsonTest {

    @Test
    public void escapeHandlesQuotesAndSlashes() {
        assertEquals("\"a\\\\b\\\"c\"", FiscalJson.escape("a\\b\"c"));
    }

    @Test
    public void escapeHandlesControlChars() {
        assertEquals("\"line1\\nline2\\ttab\"", FiscalJson.escape("line1\nline2\ttab"));
    }

    @Test
    public void escapeHandlesUnicode() {
        assertEquals("\"caf\u00e9\"", FiscalJson.escape("caf\u00e9"));
    }

    @Test
    public void escapeNullReturnsNullLiteral() {
        assertEquals("null", FiscalJson.escape(null));
    }

    @Test
    public void stringFieldWritesFirstWithoutComma() {
        StringBuilder sb = new StringBuilder();
        FiscalJson.stringField(sb, "key", "value", true);
        assertEquals("\"key\":\"value\"", sb.toString());
    }

    @Test
    public void stringFieldWritesCommaWhenNotFirst() {
        StringBuilder sb = new StringBuilder();
        FiscalJson.stringField(sb, "k1", "v1", true);
        FiscalJson.stringField(sb, "k2", "v2", false);
        assertEquals("\"k1\":\"v1\",\"k2\":\"v2\"", sb.toString());
    }

    @Test
    public void stringFieldNullWritesNull() {
        StringBuilder sb = new StringBuilder();
        FiscalJson.stringField(sb, "key", null, true);
        assertEquals("\"key\":null", sb.toString());
    }

    @Test
    public void intFieldWritesInteger() {
        StringBuilder sb = new StringBuilder();
        FiscalJson.intField(sb, "n", 42, true);
        assertEquals("\"n\":42", sb.toString());
    }

    @Test
    public void boolFieldWritesBoolean() {
        StringBuilder sb = new StringBuilder();
        FiscalJson.boolField(sb, "b", true, true);
        assertEquals("\"b\":true", sb.toString());
    }

    @Test
    public void pygAmountFormatsWithoutDecimals() {
        assertEquals("10000", FiscalJson.pygAmount(10000.0));
        assertEquals("0", FiscalJson.pygAmount(0.0));
        assertEquals("5", FiscalJson.pygAmount(5.0));
    }

    @Test
    public void ivaRateFormatsAsPercentage() {
        assertEquals("0", FiscalJson.ivaRate(SifenConstants.IVA_RATE_0));
        assertEquals("5", FiscalJson.ivaRate(SifenConstants.IVA_RATE_5));
        assertEquals("10", FiscalJson.ivaRate(SifenConstants.IVA_RATE_10));
    }

    @Test
    public void numberFieldPygFormatsAmount() {
        StringBuilder sb = new StringBuilder();
        FiscalJson.numberField(sb, "total", 12500.0, true, true);
        assertEquals("\"total\":12500", sb.toString());
    }

    @Test
    public void numberFieldRateFormatsDecimal() {
        StringBuilder sb = new StringBuilder();
        FiscalJson.numberField(sb, "rate", 0.10, true, false);
        assertEquals("\"rate\":0.1", sb.toString());
    }

    @Test
    public void objectAndArrayHelpers() {
        StringBuilder sb = new StringBuilder();
        FiscalJson.objectOpen(sb, true);
        FiscalJson.stringField(sb, "key", "val", true);
        FiscalJson.objectClose(sb);
        assertEquals("{\"key\":\"val\"}", sb.toString());

        StringBuilder sb2 = new StringBuilder();
        FiscalJson.arrayOpen(sb2, true);
        FiscalJson.intField(sb2, "n", 1, true);
        FiscalJson.arrayClose(sb2);
        assertEquals("[\"n\":1]", sb2.toString());
    }
}
