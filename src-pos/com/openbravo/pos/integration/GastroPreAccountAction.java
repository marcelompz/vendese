//    vendese - Touch Friendly Point Of Sale
//
//    This file is part of vendese (GPLv3). See LICENSE.md.
package com.openbravo.pos.integration;

import com.openbravo.data.gui.MessageInf;
import com.openbravo.pos.sales.JPanelTicket;
import java.awt.Component;
import java.awt.event.ActionEvent;
import java.io.IOException;
import java.util.List;
import java.util.logging.Level;
import java.util.logging.Logger;
import javax.swing.AbstractAction;
import javax.swing.JList;
import javax.swing.JOptionPane;
import javax.swing.JScrollPane;
import javax.swing.ListSelectionModel;
import javax.swing.SwingWorker;

/**
 * Ticket-panel action behind the OmniFlow button: fetches the open gastro
 * pre-accounts of the tenant, lets the cashier pick one and loads it into
 * the current ticket. The fetch runs on a worker thread; every failure is
 * reported in-panel and never disturbs the sale in progress.
 */
public final class GastroPreAccountAction extends AbstractAction {

    private static final Logger logger = Logger.getLogger("com.openbravo.pos.integration.GastroPreAccountAction");

    private final JPanelTicket host;

    public GastroPreAccountAction(JPanelTicket host) {
        super("OmniFlow");
        this.host = host;
    }

    @Override
    public void actionPerformed(ActionEvent evt) {
        final IntegrationConfig config = IntegrationConfig.current();
        if (config == null || !config.isEnabled()) {
            new MessageInf(MessageInf.SGN_WARNING,
                    "OmniFlow integration is not enabled (omniflow.enabled)").show(host);
            return;
        }
        if (host.getTicket() == null) {
            new MessageInf(MessageInf.SGN_WARNING, "No active ticket").show(host);
            return;
        }
        new SwingWorker<List<GastroOrder>, Void>() {
            private IOException failure;

            @Override
            protected List<GastroOrder> doInBackground() {
                try {
                    return GastroPreAccountLoader.fetchOpenOrders(config);
                } catch (IOException e) {
                    failure = e;
                    return null;
                }
            }

            @Override
            protected void done() {
                if (failure != null) {
                    logger.log(Level.WARNING, "Cannot load OmniFlow pre-accounts", failure);
                    new MessageInf(MessageInf.SGN_WARNING,
                            "Cannot load OmniFlow pre-accounts: " + failure.getMessage()).show(host);
                } else {
                    try {
                        showPicker(get());
                    } catch (Exception e) {
                        logger.log(Level.WARNING, "Cannot load OmniFlow pre-accounts", e);
                        new MessageInf(MessageInf.SGN_WARNING,
                                "Cannot load OmniFlow pre-accounts: " + e.getMessage()).show(host);
                    }
                }
            }
        }.execute();
    }

    private void showPicker(List<GastroOrder> orders) {
        if (orders == null || orders.isEmpty()) {
            new MessageInf(MessageInf.SGN_NOTICE, "No open OmniFlow pre-accounts").show(host);
            return;
        }
        JList<GastroOrder> list = new JList<GastroOrder>(orders.toArray(new GastroOrder[orders.size()]));
        list.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        list.setSelectedIndex(0);
        Component view = new JScrollPane(list);
        int option = JOptionPane.showConfirmDialog(host, view, "OmniFlow pre-account",
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
        GastroOrder selected = option == JOptionPane.OK_OPTION ? list.getSelectedValue() : null;
        if (selected == null) {
            return;
        }
        if (host.getTicket().getLinesCount() > 0) {
            int confirm = JOptionPane.showConfirmDialog(host,
                    "Append the pre-account lines to the current ticket?",
                    "OmniFlow pre-account", JOptionPane.YES_NO_OPTION, JOptionPane.QUESTION_MESSAGE);
            if (confirm != JOptionPane.YES_OPTION) {
                return;
            }
        }
        GastroPreAccountLoader.LoadResult result = GastroPreAccountLoader.applyToTicket(host, selected);
        host.refreshTicket();
        StringBuilder message = new StringBuilder();
        message.append(result.getAdded()).append(" line(s) loaded from OmniFlow pre-account");
        if (result.getSkipped() > 0) {
            message.append("; ").append(result.getSkipped()).append(" skipped (unknown local product)");
        }
        new MessageInf(MessageInf.SGN_SUCCESS, message.toString()).show(host);
    }
}
