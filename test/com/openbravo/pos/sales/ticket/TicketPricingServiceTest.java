package com.openbravo.pos.sales.ticket;

import static org.junit.Assert.assertEquals;
import org.junit.Test;

public class TicketPricingServiceTest {

    @Test
    public void setTempjPricePadsAndFormatsWithDecimal() {
        assertEquals("0.05", TicketPricingService.setTempjPrice("5"));
        assertEquals("0.12", TicketPricingService.setTempjPrice("12"));
        assertEquals("1.23", TicketPricingService.setTempjPrice("123"));
        assertEquals("12.34", TicketPricingService.setTempjPrice("1234"));
    }

    @Test
    public void setTempjPriceRemovesDotsBeforeFormatting() {
        assertEquals("0.01", TicketPricingService.setTempjPrice("0.1"));
        assertEquals("0.10", TicketPricingService.setTempjPrice("010"));
    }
}
