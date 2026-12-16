//    vendese - Touch Friendly Point Of Sale
//
//    This file is part of vendese (GPLv3). See LICENSE.md.
package com.openbravo.pos.integration;

import com.openbravo.pos.forms.Payments;
import com.openbravo.pos.payment.PaymentInfo;
import com.openbravo.pos.ticket.TicketInfo;
import com.openbravo.pos.ticket.TicketLineInfo;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.TimeZone;
import java.util.UUID;

/**
 * Builds contract v1.0 event envelopes (see OrderFlow
 * {@code vendese-event.validator.ts}) without any JSON library: the POS
 * classpath has none, and the generated documents are small and flat.
 *
 * <p>Money always travels in integer cents ({@code *_cents}) to avoid
 * decimal drift between the POS, OmniLedger and OmniBI. Bill/order
 * references of OrderFlow are optional ticket properties
 * ({@code omniflow.bill_id}, {@code omniflow.order_id}); when present the
 * receiver applies its gastro effect, otherwise it records the fact with
 * {@code pos_effect=skipped}.</p>
 */
public final class IntegrationEventFactory {

    public static final String SCHEMA_VERSION = "1.0";
    public static final String SALE_COMPLETED = "sale.completed";
    public static final String SALE_VOIDED = "sale.voided";
    public static final String SHIFT_OPENED = "shift.opened";
    public static final String SHIFT_CLOSED = "shift.closed";

    private IntegrationEventFactory() {
    }

    public static String saleCompleted(TicketInfo ticket, IntegrationConfig config) {
        return envelope(ticket, config, SALE_COMPLETED);
    }

    public static String saleVoided(TicketInfo ticket, IntegrationConfig config) {
        return envelope(ticket, config, SALE_VOIDED);
    }

    public static String shiftOpened(String posSessionId, String host, Date openedAt, IntegrationConfig config) {
        StringBuilder payload = new StringBuilder();
        payload.append('{');
        stringField(payload, "pos_session_id", posSessionId, true);
        stringField(payload, "host", host, false);
        stringField(payload, "opened_at", iso8601(openedAt), false);
        payload.append('}');
        return envelope(config, SHIFT_OPENED, payload.toString(), openedAt);
    }

    public static String shiftClosed(String posSessionId, String host, Date closedAt, IntegrationConfig config) {
        StringBuilder payload = new StringBuilder();
        payload.append('{');
        stringField(payload, "pos_session_id", posSessionId, true);
        stringField(payload, "host", host, false);
        stringField(payload, "closed_at", iso8601(closedAt), false);
        payload.append('}');
        return envelope(config, SHIFT_CLOSED, payload.toString(), closedAt);
    }

    private static String envelope(TicketInfo ticket, IntegrationConfig config, String eventType) {
        return envelope(config, eventType, salePayload(ticket), ticket.getDate());
    }

    private static String envelope(IntegrationConfig config, String eventType, String payloadJson, Date occurredAt) {
        String eventId = UUID.randomUUID().toString();
        StringBuilder sb = new StringBuilder();
        sb.append('{');
        stringField(sb, "schema_version", SCHEMA_VERSION, true);
        stringField(sb, "event_id", eventId, false);
        stringField(sb, "idempotency_key", "vendese:" + config.getTerminalId() + ":" + eventId, false);
        stringField(sb, "tenant_id", config.getTenantId(), false);
        stringField(sb, "terminal_id", config.getTerminalId(), false);
        stringField(sb, "event_type", eventType, false);
        stringField(sb, "occurred_at", iso8601(occurredAt), false);
        stringField(sb, "correlation_id", eventId, false);
        sb.append(",\"payload\":").append(payloadJson);
        sb.append('}');
        return sb.toString();
    }

    private static String salePayload(TicketInfo ticket) {
        StringBuilder p = new StringBuilder();
        p.append('{');
        stringField(p, "pos_ticket_id", ticket.getId(), true);
        longField(p, "pos_ticket_number", ticket.getTicketId(), false);
        stringField(p, "pos_session_id", ticket.getActiveCash(), false);
        stringFieldIfPresent(p, "bill_id", ticket.getProperty("omniflow.bill_id"));
        stringFieldIfPresent(p, "order_id", ticket.getProperty("omniflow.order_id"));
        longField(p, "total_cents", toCents(ticket.getTotal()), false);
        longField(p, "tax_cents", toCents(ticket.getTax()), false);
        p.append(",\"payments\":[");
        appendPayments(p, ticket);
        p.append(']');
        p.append(",\"lines\":[");
        appendLines(p, ticket);
        p.append(']');
        p.append('}');
        return p.toString();
    }

    /** Aggregates payments by method, mirroring DataLogicSales.saveTicket. */
    private static void appendPayments(StringBuilder p, TicketInfo ticket) {
        Payments payments = new Payments();
        for (PaymentInfo payment : ticket.getPayments()) {
            payments.addPayment(payment.getName(), payment.getTotal(), payment.getPaid(), ticket.getReturnMessage());
        }
        boolean first = true;
        while (payments.getSize() >= 1) {
            String name = payments.getFirstElement();
            Double paid = payments.getPaidAmount(name);
            if (!first) {
                p.append(',');
            }
            first = false;
            p.append('{');
            stringField(p, "method", name, true);
            longField(p, "amount_cents", toCents(paid == null ? 0.0 : paid.doubleValue()), false);
            p.append('}');
            payments.removeFirst(name);
        }
    }

    private static void appendLines(StringBuilder p, TicketInfo ticket) {
        boolean first = true;
        for (TicketLineInfo line : ticket.getLines()) {
            if (!first) {
                p.append(',');
            }
            first = false;
            p.append('{');
            stringField(p, "pos_product_id", line.getProductID(), true);
            stringField(p, "name", line.getProductName(), false);
            numberField(p, "units", line.getMultiply(), false);
            longField(p, "price_cents", toCents(line.getPrice()), false);
            p.append('}');
        }
    }

    static long toCents(double amount) {
        return Math.round(amount * 100.0);
    }

    static String iso8601(Date date) {
        SimpleDateFormat format = new SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'");
        format.setTimeZone(TimeZone.getTimeZone("UTC"));
        return format.format(date == null ? new Date() : date);
    }

    private static void stringFieldIfPresent(StringBuilder sb, String key, String value) {
        if (value != null && !value.trim().isEmpty()) {
            // stringField with first=true: the comma is appended here only.
            // (false would append a second comma — ",," — whenever an
            // optional bill_id/order_id reference is present.)
            sb.append(',');
            stringField(sb, key, value.trim(), true);
        }
    }

    private static void stringField(StringBuilder sb, String key, String value, boolean first) {
        if (!first) {
            sb.append(',');
        }
        sb.append('"').append(escape(key)).append("\":");
        if (value == null) {
            sb.append("null");
        } else {
            sb.append('"').append(escape(value)).append('"');
        }
    }

    private static void longField(StringBuilder sb, String key, long value, boolean first) {
        if (!first) {
            sb.append(',');
        }
        sb.append('"').append(escape(key)).append("\":").append(value);
    }

    private static void numberField(StringBuilder sb, String key, double value, boolean first) {
        if (!first) {
            sb.append(',');
        }
        sb.append('"').append(escape(key)).append("\":").append(value);
    }

    static String escape(String value) {
        StringBuilder sb = new StringBuilder(value.length());
        for (int i = 0; i < value.length(); i++) {
            char c = value.charAt(i);
            switch (c) {
                case '"':
                    sb.append("\\\"");
                    break;
                case '\\':
                    sb.append("\\\\");
                    break;
                case '\n':
                    sb.append("\\n");
                    break;
                case '\r':
                    sb.append("\\r");
                    break;
                case '\t':
                    sb.append("\\t");
                    break;
                default:
                    if (c < 0x20) {
                        sb.append(String.format("\\u%04x", (int) c));
                    } else {
                        sb.append(c);
                    }
            }
        }
        return sb.toString();
    }
}
