//    vendese - Touch Friendly Point Of Sale
//
//    This file is part of vendese (GPLv3). See LICENSE.md.
//
//    Pricing helpers extracted from JPanelTicket (PLAN-MEJORA-FASE-4-CALIDAD,
//    Fase B). The static helpers are pure (no Swing, no database) so they can
//    be unit-tested; the instance methods only resolve the tax rate through
//    TaxesLogic. Behaviour is identical to the former private methods
//    includeTaxes/getInputValue/getPorValue/setTempjPrice of JPanelTicket.
package com.openbravo.pos.sales.ticket;

import com.openbravo.pos.customers.CustomerInfoExt;
import com.openbravo.pos.sales.TaxesLogic;
import com.openbravo.pos.ticket.TaxInfo;

/**
 * Tax conversion and keypad parsing for the ticket panel.
 *
 * <p>Prices on a ticket line are stored without tax. When the operator
 * enters a tax-included amount (the {@code +} toggle in {@code JPanelTicket})
 * it must be converted to its net value with {@code gross / (1 + rate)}.</p>
 */
public class TicketPricingService {

    private final TaxesLogic taxesLogic;

    public TicketPricingService(TaxesLogic taxesLogic) {
        this.taxesLogic = taxesLogic;
    }

    /**
     * Net (tax-exclusive) value of a tax-included amount.
     *
     * @param gross tax-included amount
     * @param rate tax rate as a fraction (0.21 for 21 %)
     * @return {@code gross / (1 + rate)}
     */
    public static double netFromTaxIncluded(double gross, double rate) {
        return gross / (1.0 + rate);
    }

    /**
     * Parses the amount typed on the ticket keypad.
     *
     * @param text keypad amount, may be null or empty
     * @return parsed value, or 0.0 when the text is not a number
     */
    public static double parseInputValue(String text) {
        if (text == null) {
            return 0.0;
        }
        try {
            return Double.parseDouble(text);
        } catch (NumberFormatException e) {
            return 0.0;
        }
    }

    /**
     * Parses a "por" (quantity/percentage) typed with its leading marker,
     * e.g. {@code "x2"}, {@code "%10"} or {@code "*3"}.
     *
     * @param text keypad text whose first character is the marker
     * @return parsed value without the marker, or 1.0 when absent/invalid
     */
    public static double parsePorValue(String text) {
        if (text == null || text.length() == 0) {
            return 1.0;
        }
        try {
            return Double.parseDouble(text.substring(1));
        } catch (NumberFormatException e) {
            return 1.0;
        } catch (StringIndexOutOfBoundsException e) {
            return 1.0;
        }
    }

    /**
     * Formats raw keypad digits as an amount with two decimal places:
     * {@code "5"} becomes {@code "0.05"}, {@code "12345"} becomes
     * {@code "123.45"}. Decimal points and leading zeros are removed first.
     *
     * @param jPrice raw digits typed on the keypad
     * @return amount formatted with a decimal point
     * @throws NumberFormatException when {@code jPrice} is not numeric
     */
    public static String formatTempPrice(String jPrice) {
        jPrice = jPrice.replace(".", "");
        long tempL = Long.parseLong(jPrice);
        jPrice = Long.toString(tempL);

        while (jPrice.length() < 3) {
            jPrice = "0" + jPrice;
        }
        return (jPrice.length() <= 2)
                ? jPrice
                : new StringBuffer(jPrice).insert(jPrice.length() - 2, ".").toString();
    }

    /**
     * Resolves the tax rate for a tax category and customer.
     *
     * @return the rate, or 0.0 when no tax applies
     */
    public double taxRate(String tcid, CustomerInfoExt customer) {
        TaxInfo tax = taxesLogic.getTaxInfo(tcid, customer);
        return tax == null ? 0.0 : tax.getRate();
    }

    /**
     * Former {@code JPanelTicket.includeTaxes}: converts a tax-included
     * amount to its net value only when the taxes-included toggle is on;
     * otherwise the amount is returned unchanged.
     */
    public double includeTaxes(String tcid, CustomerInfoExt customer, double dValue, boolean taxesIncluded) {
        if (taxesIncluded) {
            return netFromTaxIncluded(dValue, taxRate(tcid, customer));
        } else {
            return dValue;
        }
    }

    /**
     * Net value of a tax-included amount for a tax category, always
     * removing the tax. Replaces the inline
     * {@code amount / (1.0 + tax.getRate())} divisions that used to be
     * scattered over {@code JPanelTicket} (barcode/scale prices); unlike
     * those, a missing tax resolves to rate 0 instead of failing.
     */
    public double netValue(String tcid, CustomerInfoExt customer, double gross) {
        return netFromTaxIncluded(gross, taxRate(tcid, customer));
    }
}
