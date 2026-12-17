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
//    along with uniCenta oPOS.  If not, see <http://www.gnu.org/licenses/>.

package com.openbravo.pos.inventory;

/**
 * Pure business logic for product price, margin, tax and gross profit
 * calculations. Extracted from {@link ProductsEditor} to make the pricing
 * rules testable independently of the UI.
 */
public class ProductPricingCalculator {

    /**
     * Calculates the margin percentage: (priceSell / priceBuy) - 1.
     *
     * @param priceBuy buy price (may be null)
     * @param priceSell sell price (may be null)
     * @return margin percentage as a decimal (e.g. 0.25 for 25%), or null if
     *         either input is null
     */
    public Double calculateMargin(Double priceBuy, Double priceSell) {
        if (priceBuy == null || priceSell == null) {
            return null;
        }
        return priceSell / priceBuy - 1.0;
    }

    /**
     * Calculates the sell price including tax: priceSell * (1 + taxRate).
     *
     * @param priceSell sell price before tax (may be null)
     * @param taxRate tax rate as a decimal (e.g. 0.21 for 21%)
     * @return sell price including tax, or null if priceSell is null
     */
    public Double calculatePriceSellTax(Double priceSell, Double taxRate) {
        if (priceSell == null) {
            return null;
        }
        return priceSell * (1.0 + taxRate);
    }

    /**
     * Calculates the gross profit percentage: (priceSell - priceBuy) / priceSell.
     *
     * @param priceBuy buy price (may be null)
     * @param priceSell sell price (may be null)
     * @return gross profit as a decimal (e.g. 0.25 for 25%), or null if either
     *         input is null
     */
    public Double calculateGrossProfit(Double priceBuy, Double priceSell) {
        if (priceBuy == null || priceSell == null) {
            return null;
        }
        return (priceSell - priceBuy) / priceSell;
    }

    /**
     * Calculates the sell price from a margin: priceBuy * (1 + margin).
     *
     * @param priceBuy buy price (may be null)
     * @param margin margin as a decimal (e.g. 0.25 for 25%) (may be null)
     * @return sell price, or null if either input is null
     */
    public Double calculatePriceSellFromMargin(Double priceBuy, Double margin) {
        if (priceBuy == null || margin == null) {
            return null;
        }
        return priceBuy * (1.0 + margin);
    }

    /**
     * Calculates the sell price from a price-including-tax: priceSellTax / (1 + taxRate).
     *
     * @param priceSellTax sell price including tax (may be null)
     * @param taxRate tax rate as a decimal (e.g. 0.21 for 21%)
     * @return sell price before tax, or null if priceSellTax is null
     */
    public Double calculatePriceSellFromPST(Double priceSellTax, Double taxRate) {
        if (priceSellTax == null) {
            return null;
        }
        return priceSellTax / (1.0 + taxRate);
    }
}