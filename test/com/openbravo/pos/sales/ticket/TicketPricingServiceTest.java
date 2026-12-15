package com.openbravo.pos.sales.ticket;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.fail;

import com.openbravo.pos.sales.TaxesLogic;
import com.openbravo.pos.ticket.TaxInfo;
import java.util.Arrays;
import org.junit.Test;

/**
 * Characterization tests for {@link TicketPricingService}, extracted from
 * {@code JPanelTicket} in Fase B of PLAN-MEJORA-FASE-4-CALIDAD. No Swing or
 * database is involved: the tax lookup runs over a real {@link TaxesLogic}.
 */
public class TicketPricingServiceTest {

    private static final double DELTA = 0.0000001;

    private static TicketPricingService serviceWithRate(double rate) {
        TaxInfo tax = new TaxInfo("t1", "IVA", "cat1", null, null, rate, false, null);
        return new TicketPricingService(new TaxesLogic(Arrays.asList(tax)));
    }

    @Test
    public void netFromTaxIncludedRemovesTheTax() {
        assertEquals(10.0, TicketPricingService.netFromTaxIncluded(12.1, 0.21), DELTA);
        assertEquals(10.0, TicketPricingService.netFromTaxIncluded(11.0, 0.10), DELTA);
    }

    @Test
    public void netFromTaxIncludedWithZeroRateIsTheIdentity() {
        assertEquals(12.1, TicketPricingService.netFromTaxIncluded(12.1, 0.0), DELTA);
        assertEquals(0.0, TicketPricingService.netFromTaxIncluded(0.0, 0.21), DELTA);
    }

    @Test
    public void netFromTaxIncludedKeepsTheSignOfRefunds() {
        assertEquals(-10.0, TicketPricingService.netFromTaxIncluded(-12.1, 0.21), DELTA);
    }

    @Test
    public void parseInputValueReadsKeypadAmounts() {
        assertEquals(12.5, TicketPricingService.parseInputValue("12.5"), DELTA);
        assertEquals(-3.0, TicketPricingService.parseInputValue("-3"), DELTA);
        assertEquals(0.0, TicketPricingService.parseInputValue("0"), DELTA);
    }

    @Test
    public void parseInputValueDefaultsToZeroWhenNotNumeric() {
        assertEquals(0.0, TicketPricingService.parseInputValue(""), DELTA);
        assertEquals(0.0, TicketPricingService.parseInputValue("abc"), DELTA);
        assertEquals(0.0, TicketPricingService.parseInputValue(null), DELTA);
    }

    @Test
    public void parsePorValueSkipsTheLeadingMarker() {
        assertEquals(2.0, TicketPricingService.parsePorValue("x2"), DELTA);
        assertEquals(0.5, TicketPricingService.parsePorValue("%0.5"), DELTA);
        assertEquals(3.0, TicketPricingService.parsePorValue("*3"), DELTA);
    }

    @Test
    public void parsePorValueDefaultsToOneWhenAbsentOrInvalid() {
        assertEquals(1.0, TicketPricingService.parsePorValue(""), DELTA);
        assertEquals(1.0, TicketPricingService.parsePorValue("x"), DELTA);
        assertEquals(1.0, TicketPricingService.parsePorValue("xy"), DELTA);
        assertEquals(1.0, TicketPricingService.parsePorValue(null), DELTA);
    }

    @Test
    public void formatTempPriceFormatsTwoDecimalPlaces() {
        assertEquals("0.05", TicketPricingService.formatTempPrice("5"));
        assertEquals("0.50", TicketPricingService.formatTempPrice("50"));
        assertEquals("1.23", TicketPricingService.formatTempPrice("123"));
        assertEquals("123.45", TicketPricingService.formatTempPrice("12345"));
    }

    @Test
    public void formatTempPriceStripsPointsAndLeadingZeros() {
        assertEquals("1.23", TicketPricingService.formatTempPrice("00123"));
        assertEquals("0.15", TicketPricingService.formatTempPrice("1.5"));
        assertEquals("0.00", TicketPricingService.formatTempPrice("000"));
    }

    @Test
    public void formatTempPriceRejectsNonNumericInput() {
        try {
            TicketPricingService.formatTempPrice("abc");
            fail("se esperaba NumberFormatException");
        } catch (NumberFormatException expected) {
            // same behaviour as the former JPanelTicket.setTempjPrice
        }
    }

    @Test
    public void taxRateResolvesTheCategoryRate() {
        TicketPricingService service = serviceWithRate(0.21);
        assertEquals(0.21, service.taxRate("cat1", null), DELTA);
    }

    @Test
    public void taxRateIsZeroForUnknownCategories() {
        TicketPricingService service = serviceWithRate(0.21);
        assertEquals(0.0, service.taxRate("unknown", null), DELTA);
    }

    @Test
    public void includeTaxesConvertsOnlyWhenTheToggleIsOn() {
        TicketPricingService service = serviceWithRate(0.21);
        assertEquals(10.0, service.includeTaxes("cat1", null, 12.1, true), DELTA);
        assertEquals(12.1, service.includeTaxes("cat1", null, 12.1, false), DELTA);
    }

    @Test
    public void netValueAlwaysRemovesTheTaxOfTheCategory() {
        TicketPricingService service = serviceWithRate(0.21);
        assertEquals(10.0, service.netValue("cat1", null, 12.1), DELTA);
        assertEquals(-10.0, service.netValue("cat1", null, -12.1), DELTA);
    }

    @Test
    public void netValueWithUnknownCategoryLeavesTheAmountUnchanged() {
        // The inline divisions this replaces dereferenced tax.getRate()
        // unguarded; a missing tax must resolve to rate 0, not fail.
        TicketPricingService service = serviceWithRate(0.21);
        assertEquals(12.1, service.netValue("unknown", null, 12.1), DELTA);
    }
}
