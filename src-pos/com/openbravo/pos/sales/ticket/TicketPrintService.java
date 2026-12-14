//    vendese - Touch Friendly Point Of Sale
//
//    This file is part of vendese (GPLv3). See LICENSE.md.
//
//    Pickup-id formatting extracted from JPanelTicket (PLAN-MEJORA-FASE-4-
//    CALIDAD, Fase B). The former printTicket/printReport/visorTicketLine
//    methods stay in the panel: they need Swing components, the device
//    display and the Jasper engine, and are moved only with a VM smoke test.
package com.openbravo.pos.sales.ticket;

import com.openbravo.pos.ticket.TicketInfo;

/**
 * Formatting of the ticket pickup id shown on printed tickets.
 */
public class TicketPrintService {

    /**
     * Pickup id zero-padded to the configured width.
     *
     * @param ticket ticket, may be null
     * @param pickupSize configured {@code till.pickupsize} width, may be null
     * @return {@code "0"} for a null ticket, otherwise the pickup id padded
     *         with leading zeros up to {@code pickupSize} when that width is
     *         at least the id length
     * @throws NumberFormatException when {@code pickupSize} is not numeric
     */
    public static String formatPickup(TicketInfo ticket, String pickupSize) {
        if (ticket == null) {
            return "0";
        }
        String tmpPickupId = Integer.toString(ticket.getPickupId());
        if (pickupSize != null && (Integer.parseInt(pickupSize) >= tmpPickupId.length())) {
            while (tmpPickupId.length() < (Integer.parseInt(pickupSize))) {
                tmpPickupId = "0" + tmpPickupId;
            }
        }
        return tmpPickupId;
    }
}
