//    vendese - Touch Friendly Point Of Sale
//
//    This file is part of vendese (GPLv3). See LICENSE.md.
package com.openbravo.pos.integration;

import com.openbravo.basic.BasicException;
import com.openbravo.pos.sales.JPanelTicket;
import com.openbravo.pos.ticket.ProductInfoExt;
import java.io.IOException;
import java.util.List;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Loads an open OmniGastro pre-account into the current POS ticket: local
 * catalog lines are appended through the ticket state machine (same tax and
 * price-break rules as scanning a product) and the ticket carries
 * {@code omniflow.order_id} (plus {@code omniflow.bill_id} when known), so
 * the {@code sale.completed} outbox event settles the OrderFlow bill/order
 * instead of being recorded with {@code pos_effect=skipped}.
 */
public final class GastroPreAccountLoader {

    private static final Logger logger = Logger.getLogger("com.openbravo.pos.integration.GastroPreAccountLoader");

    private GastroPreAccountLoader() {
    }

    /** Outcome of applying one pre-account to a ticket. */
    public static final class LoadResult {

        private final int added;
        private final int skipped;

        LoadResult(int added, int skipped) {
            this.added = added;
            this.skipped = skipped;
        }

        public int getAdded() {
            return added;
        }

        public int getSkipped() {
            return skipped;
        }
    }

    public static List<GastroOrder> fetchOpenOrders(IntegrationConfig config) throws IOException {
        VendeseHttpClient.Response response = VendeseHttpClient.getGastroOrders(config);
        if (response.status < 200 || response.status >= 300) {
            throw new IOException("gastro/orders HTTP " + response.status);
        }
        return GastroOrderParser.parseOrders(response.body);
    }

    public static LoadResult applyToTicket(JPanelTicket panel, GastroOrder order) {
        int added = 0;
        int skipped = 0;
        if (panel.getTicket() != null && order != null) {
            for (GastroOrder.Line line : order.getLines()) {
                try {
                    ProductInfoExt product = panel.getDlSales().getProductInfo(line.getProductId());
                    if (product == null) {
                        skipped++;
                        logger.log(Level.WARNING, "OmniFlow pre-account line skipped, unknown local product {0}",
                                line.getProductId());
                    } else {
                        panel.getStateMachine().addTicketLine(product, line.getQuantity(), line.getPriceAtSale());
                        added++;
                    }
                } catch (BasicException e) {
                    skipped++;
                    logger.log(Level.WARNING, "OmniFlow pre-account line failed for product " + line.getProductId(), e);
                }
            }
            panel.getTicket().setProperty("omniflow.order_id", order.getId());
            if (order.getBillId() != null) {
                panel.getTicket().setProperty("omniflow.bill_id", order.getBillId());
            }
        }
        return new LoadResult(added, skipped);
    }
}
