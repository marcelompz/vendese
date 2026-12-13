package com.openbravo.pos.sales;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertSame;

import com.openbravo.pos.ticket.TaxInfo;
import com.openbravo.pos.ticket.TicketInfo;
import com.openbravo.pos.ticket.TicketLineInfo;
import org.junit.Test;

/**
 * Characterization tests for the ticket line model that backs the state
 * machine in {@code JPanelTicket}: line order, renumbering and cancellation.
 */
public class TicketStateMachineTest {

    private static final double DELTA = 0.0000001;

    private static TaxInfo tax() {
        return new TaxInfo("IVA21", "IVA 21%", "cat", null, null, 0.21, false, null);
    }

    private static TicketLineInfo line(String product, double multiply, double price) {
        return new TicketLineInfo(product, multiply, price, tax());
    }

    @Test
    public void addLineAssignsSequentialIndexes() {
        TicketInfo ticket = new TicketInfo();
        ticket.addLine(line("p1", 1.0, 10.0));
        ticket.addLine(line("p2", 1.0, 20.0));

        assertEquals(2, ticket.getLinesCount());
        assertEquals(0, ticket.getLine(0).getTicketLine());
        assertEquals(1, ticket.getLine(1).getTicketLine());
        assertEquals("p1", ticket.getLine(0).getProductID());
        assertEquals("p2", ticket.getLine(1).getProductID());
    }

    @Test
    public void insertLineShiftsFollowingLines() {
        TicketInfo ticket = new TicketInfo();
        ticket.addLine(line("p1", 1.0, 10.0));
        ticket.addLine(line("p3", 1.0, 30.0));
        ticket.insertLine(1, line("p2", 1.0, 20.0));

        assertEquals(3, ticket.getLinesCount());
        assertEquals("p1", ticket.getLine(0).getProductID());
        assertEquals("p2", ticket.getLine(1).getProductID());
        assertEquals("p3", ticket.getLine(2).getProductID());
        assertEquals(0, ticket.getLine(0).getTicketLine());
        assertEquals(1, ticket.getLine(1).getTicketLine());
        assertEquals(2, ticket.getLine(2).getTicketLine());
    }

    @Test
    public void removeLineRenumbersRemainingLines() {
        TicketInfo ticket = new TicketInfo();
        ticket.addLine(line("p1", 1.0, 10.0));
        ticket.addLine(line("p2", 1.0, 20.0));
        ticket.addLine(line("p3", 1.0, 30.0));

        ticket.removeLine(0);

        assertEquals(2, ticket.getLinesCount());
        assertEquals("p2", ticket.getLine(0).getProductID());
        assertEquals("p3", ticket.getLine(1).getProductID());
        assertEquals(0, ticket.getLine(0).getTicketLine());
        assertEquals(1, ticket.getLine(1).getTicketLine());
    }

    @Test
    public void setLineReplacesTheLineAtThatPosition() {
        TicketInfo ticket = new TicketInfo();
        ticket.addLine(line("p1", 1.0, 10.0));
        ticket.addLine(line("p2", 1.0, 20.0));

        TicketLineInfo replacement = line("p1", 2.0, 10.0);
        ticket.setLine(0, replacement);

        assertSame(replacement, ticket.getLine(0));
        assertEquals(2.0, ticket.getLine(0).getMultiply(), DELTA);
        assertEquals(0, ticket.getLine(0).getTicketLine());
    }

    @Test
    public void removingEveryLineLeavesAnEmptyTicket() {
        TicketInfo ticket = new TicketInfo();
        ticket.addLine(line("p1", 1.0, 10.0));
        ticket.addLine(line("p2", 2.0, 20.0));

        while (ticket.getLinesCount() > 0) {
            ticket.removeLine(0);
        }

        assertEquals(0, ticket.getLinesCount());
        assertEquals(0.0, ticket.getArticlesCount(), DELTA);
        assertEquals(0.0, ticket.getSubTotal(), DELTA);
        assertEquals(0.0, ticket.getTotal(), DELTA);
    }
}
