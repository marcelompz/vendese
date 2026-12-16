package com.openbravo.pos.integration;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import java.util.List;
import org.junit.Test;

/**
 * Parser checks against the exact OrderFlow {@code gastro/orders} shape
 * (vendese.service {@code getGastroOrders} mapping). No HTTP needed.
 */
public class GastroOrderParserTest {

    private static final String SAMPLE =
            "{\"orders\":["
            + "{\"id\":\"44444444-4444-4444-8444-444444444444\",\"status\":\"READY\","
            + "\"total\":42000.5,\"currency\":\"PYG\",\"table_id\":\"table-7\","
            + "\"pos_session_id\":null,\"guest_count\":2,"
            + "\"updated_at\":\"2026-12-15T12:00:00.000Z\",\"lines\":["
            + "{\"id\":\"l1\",\"product_id\":\"prod-1\",\"quantity\":2,\"price_at_sale\":15000,\"subtotal\":30000,\"tax_amount\":2727},"
            + "{\"id\":\"l2\",\"product_id\":\"prod-2\",\"quantity\":1,\"price_at_sale\":12000.5,\"subtotal\":12000.5,\"tax_amount\":1091}"
            + "]},"
            + "{\"id\":\"55555555-5555-4555-8555-555555555555\",\"bill_id\":\"33333333-3333-4333-8333-333333333333\","
            + "\"status\":\"CONFIRMED\",\"total\":9000,\"currency\":\"PYG\",\"table_id\":null,"
            + "\"pos_session_id\":null,\"guest_count\":null,"
            + "\"updated_at\":\"2026-12-15T12:05:00.000Z\",\"lines\":[]}"
            + "]}";

    @Test
    public void parsesOrdersAndLines() {
        List<GastroOrder> orders = GastroOrderParser.parseOrders(SAMPLE);
        assertEquals(2, orders.size());

        GastroOrder first = orders.get(0);
        assertEquals("44444444-4444-4444-8444-444444444444", first.getId());
        assertEquals("READY", first.getStatus());
        assertEquals("table-7", first.getTableId());
        assertEquals(42000.5, first.getTotal(), 0.001);
        assertNull(first.getBillId());
        assertEquals(2, first.getLines().size());
        assertEquals("prod-1", first.getLines().get(0).getProductId());
        assertEquals(2.0, first.getLines().get(0).getQuantity(), 0.001);
        assertEquals(15000.0, first.getLines().get(0).getPriceAtSale(), 0.001);
        assertEquals(2727.0, first.getLines().get(0).getTaxAmount(), 0.001);
        assertEquals(12000.5, first.getLines().get(1).getPriceAtSale(), 0.001);
        assertTrue(first.toString().contains("table-7"));

        GastroOrder second = orders.get(1);
        assertEquals("33333333-3333-4333-8333-333333333333", second.getBillId());
        assertNull(second.getTableId());
        assertEquals(0, second.getLines().size());
    }

    @Test
    public void bracesInsideStringsDoNotSplitOrders() {
        String json = "{\"orders\":[{\"id\":\"a\",\"status\":\"READY\",\"total\":1,"
                + "\"table_id\":\"mesa } loca\",\"lines\":[{\"product_id\":\"p{1}\","
                + "\"quantity\":1,\"price_at_sale\":1,\"tax_amount\":0}]}]}";
        List<GastroOrder> orders = GastroOrderParser.parseOrders(json);
        assertEquals(1, orders.size());
        assertEquals("mesa } loca", orders.get(0).getTableId());
        assertEquals("p{1}", orders.get(0).getLines().get(0).getProductId());
    }

    @Test
    public void quotedNumbersAreAccepted() {
        String json = "{\"orders\":[{\"id\":\"a\",\"status\":\"READY\",\"total\":\"10.5\","
                + "\"table_id\":null,\"lines\":[{\"product_id\":\"p\",\"quantity\":\"3\","
                + "\"price_at_sale\":\"2.5\",\"tax_amount\":null}]}]}";
        List<GastroOrder> orders = GastroOrderParser.parseOrders(json);
        assertEquals(10.5, orders.get(0).getTotal(), 0.001);
        assertEquals(3.0, orders.get(0).getLines().get(0).getQuantity(), 0.001);
        assertEquals(2.5, orders.get(0).getLines().get(0).getPriceAtSale(), 0.001);
        assertEquals(0.0, orders.get(0).getLines().get(0).getTaxAmount(), 0.001);
    }

    @Test
    public void missingOrMalformedPayloadYieldsNoOrders() {
        assertEquals(0, GastroOrderParser.parseOrders(null).size());
        assertEquals(0, GastroOrderParser.parseOrders("{}").size());
        assertEquals(0, GastroOrderParser.parseOrders("{\"orders\":[]}").size());
        assertEquals(0, GastroOrderParser.parseOrders("not json").size());
    }
}
