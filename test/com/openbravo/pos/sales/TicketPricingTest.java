package com.openbravo.pos.sales;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;

import com.openbravo.pos.ticket.TaxInfo;
import com.openbravo.pos.ticket.TicketInfo;
import com.openbravo.pos.ticket.TicketLineInfo;
import org.junit.Test;

/**
 * Characterization tests for the arithmetic used by the ticket state machine:
 * prices are stored without tax, tax is added per line and totals aggregate the
 * lines. These tests do not need a database or a Swing window.
 */
public class TicketPricingTest {

    private static final double DELTA = 0.0000001;

    private static TaxInfo tax(String id, double rate) {
        return new TaxInfo(id, "Tax " + id, "cat", null, null, rate, false, null);
    }

    private static TicketLineInfo line(double multiply, double price, TaxInfo tax) {
        return new TicketLineInfo("product", multiply, price, tax);
    }

    @Test
    public void aLineAddsTaxOnTopOfTheExclusivePrice() {
        TicketLineInfo line = line(2.0, 10.0, tax("IVA21", 0.21));
        assertEquals(20.0, line.getSubValue(), DELTA);
        assertEquals(4.2, line.getTax(), DELTA);
        assertEquals(24.2, line.getValue(), DELTA);
    }

    @Test
    public void aLineWithoutTaxHasNoTax() {
        TicketLineInfo line = line(1.0, 15.0, null);
        assertEquals(15.0, line.getSubValue(), DELTA);
        assertEquals(0.0, line.getTax(), DELTA);
        assertEquals(15.0, line.getValue(), DELTA);
    }

    @Test
    public void aRefundLineKeepsTheSign() {
        TicketLineInfo line = line(-3.0, 10.0, tax("IVA10", 0.10));
        assertEquals(-30.0, line.getSubValue(), DELTA);
        assertEquals(-3.0, line.getTax(), DELTA);
        assertEquals(-33.0, line.getValue(), DELTA);
    }

    @Test
    public void ticketTotalsAggregateLinesAndMixedTaxes() {
        TicketInfo ticket = new TicketInfo();
        ticket.addLine(line(1.0, 10.0, tax("IVA10", 0.10)));
        ticket.addLine(line(2.0, 10.0, tax("IVA21", 0.21)));

        assertEquals(2, ticket.getLinesCount());
        assertEquals(3.0, ticket.getArticlesCount(), DELTA);
        assertEquals(30.0, ticket.getSubTotal(), DELTA);
        assertEquals(5.2, ticket.getTax(), DELTA);
        assertEquals(35.2, ticket.getTotal(), DELTA);
    }

    @Test
    public void taxInclusiveConversionRoundTripsThroughTheLine() {
        // includeTaxes(): gross / (1 + rate) keeps the displayed gross price.
        double gross = 12.1;
        double rate = 0.21;
        double net = gross / (1.0 + rate);

        assertEquals(10.0, net, DELTA);
        assertEquals(gross, line(1.0, net, tax("IVA21", rate)).getValue(), DELTA);
    }

    @Test
    public void copyTicketKeepsTotalsAndLines() {
        TicketInfo ticket = new TicketInfo();
        ticket.addLine(line(2.0, 10.0, tax("IVA21", 0.21)));

        TicketInfo copy = ticket.copyTicket();

        assertEquals(ticket.getLinesCount(), copy.getLinesCount());
        assertEquals(ticket.getSubTotal(), copy.getSubTotal(), DELTA);
        assertEquals(ticket.getTax(), copy.getTax(), DELTA);
        assertEquals(ticket.getTotal(), copy.getTotal(), DELTA);
        assertFalse(ticket.getId().equals(copy.getId()));
    }

    @Test
    public void anEmptyTicketHasZeroTotals() {
        TicketInfo ticket = new TicketInfo();
        assertEquals(0, ticket.getLinesCount());
        assertEquals(0.0, ticket.getArticlesCount(), DELTA);
        assertEquals(0.0, ticket.getSubTotal(), DELTA);
        assertEquals(0.0, ticket.getTax(), DELTA);
        assertEquals(0.0, ticket.getTotal(), DELTA);
    }
}
