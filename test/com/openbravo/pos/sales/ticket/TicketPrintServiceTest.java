package com.openbravo.pos.sales.ticket;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.fail;

import com.openbravo.pos.ticket.TicketInfo;
import org.junit.Test;

/**
 * Characterization tests for {@link TicketPrintService#formatPickup},
 * extracted from {@code JPanelTicket.getPickupString} in Fase B of
 * PLAN-MEJORA-FASE-4-CALIDAD.
 */
public class TicketPrintServiceTest {

    private static TicketInfo ticketWithPickup(int pickupId) {
        TicketInfo ticket = new TicketInfo();
        ticket.setPickupId(pickupId);
        return ticket;
    }

    @Test
    public void nullTicketFormatsAsZero() {
        assertEquals("0", TicketPrintService.formatPickup(null, null));
        assertEquals("0", TicketPrintService.formatPickup(null, "4"));
    }

    @Test
    public void pickupIdWithoutConfiguredSizeIsNotPadded() {
        assertEquals("7", TicketPrintService.formatPickup(ticketWithPickup(7), null));
        assertEquals("123", TicketPrintService.formatPickup(ticketWithPickup(123), null));
    }

    @Test
    public void pickupIdIsZeroPaddedToTheConfiguredSize() {
        assertEquals("007", TicketPrintService.formatPickup(ticketWithPickup(7), "3"));
        assertEquals("0007", TicketPrintService.formatPickup(ticketWithPickup(7), "4"));
    }

    @Test
    public void pickupIdLongerThanTheSizeIsNotPadded() {
        assertEquals("12345", TicketPrintService.formatPickup(ticketWithPickup(12345), "3"));
        assertEquals("123", TicketPrintService.formatPickup(ticketWithPickup(123), "3"));
    }

    @Test
    public void nonNumericSizePropagatesNumberFormatException() {
        try {
            TicketPrintService.formatPickup(ticketWithPickup(7), "abc");
            fail("se esperaba NumberFormatException");
        } catch (NumberFormatException expected) {
            // same behaviour as the former JPanelTicket.getPickupString
        }
    }
}
