package com.openbravo.pos.integration;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import com.openbravo.pos.forms.AppProperties;
import com.openbravo.pos.payment.PaymentInfoCash;
import com.openbravo.pos.payment.PaymentInfo;
import com.openbravo.pos.ticket.TaxInfo;
import com.openbravo.pos.ticket.TicketInfo;
import com.openbravo.pos.ticket.TicketLineInfo;
import java.io.File;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.junit.Test;

/**
 * Contract v1.0 envelope checks for the OmniFlow emitter. No database or
 * Swing window needed: TicketInfo fixtures are built in memory.
 */
public class IntegrationEventFactoryTest {

    private static IntegrationConfig config() {
        Map<String, String> props = new HashMap<String, String>();
        props.put("omniflow.enabled", "true");
        props.put("omniflow.api.url", "https://erp.example.com/");
        props.put("omniflow.tenant.id", "11111111-1111-4111-8111-111111111111");
        props.put("omniflow.terminal.id", "CAJA-01");
        return IntegrationConfig.load(new StubProps(props));
    }

    private static TicketInfo ticket() {
        TicketInfo ticket = new TicketInfo();
        ticket.setDate(new Date(1700000000000L));
        ticket.setActiveCash("session-1");
        TaxInfo tax = new TaxInfo("IVA10", "IVA 10%", "cat", null, null, 0.10, false, null);
        List<TicketLineInfo> lines = new ArrayList<TicketLineInfo>();
        lines.add(new TicketLineInfo("prod-1", "Coffee \"Special\"", "cat", 2.0, 10.0, tax));
        ticket.setLines(lines);
        List<PaymentInfo> payments = new ArrayList<PaymentInfo>();
        payments.add(new PaymentInfoCash(22.0, 22.0, 25.0));
        ticket.setPayments(payments);
        return ticket;
    }

    @Test
    public void saleCompletedBuildsVersionedEnvelopeWithCents() {
        String json = IntegrationEventFactory.saleCompleted(ticket(), config());
        assertTrue(json.contains("\"schema_version\":\"1.0\""));
        assertTrue(json.contains("\"event_type\":\"sale.completed\""));
        assertTrue(json.contains("\"tenant_id\":\"11111111-1111-4111-8111-111111111111\""));
        assertTrue(json.contains("\"terminal_id\":\"CAJA-01\""));
        assertTrue(json.contains("\"total_cents\":2200"));
        assertTrue(json.contains("\"tax_cents\":200"));
        assertTrue(json.contains("\"method\":\"cash\""));
        assertTrue(json.contains("\"amount_cents\":2200"));
        assertTrue(json.contains("\"pos_session_id\":\"session-1\""));
        // JSON escaping of the product name quotes.
        assertTrue(json.contains("Coffee \\\"Special\\\""));
        // occurred_at comes from the ticket date (1700000000000 ms = 2023-11-14T22:13:20Z).
        assertTrue(json.contains("\"occurred_at\":\"2023-11-14T22:13:20.000Z\""));
    }

    @Test
    public void saleCompletedIncludesGastroReferencesOnlyWhenPresent() {
        TicketInfo ticket = ticket();
        String without = IntegrationEventFactory.saleCompleted(ticket, config());
        assertFalse(without.contains("\"bill_id\""));
        assertFalse(without.contains(",,"));

        // Only order_id (the gastro/orders case: the receiver returns no
        // bill_id) must still produce valid single-comma JSON.
        ticket.setProperty("omniflow.order_id", "44444444-4444-4444-8444-444444444444");
        String orderOnly = IntegrationEventFactory.saleCompleted(ticket, config());
        assertTrue(orderOnly.contains("\"order_id\":\"44444444-4444-4444-8444-444444444444\""));
        assertFalse(orderOnly.contains(",,"));

        ticket.setProperty("omniflow.bill_id", "33333333-3333-4333-8333-333333333333");
        String with = IntegrationEventFactory.saleCompleted(ticket, config());
        assertTrue(with.contains("\"bill_id\":\"33333333-3333-4333-8333-333333333333\""));
        assertTrue(with.contains("\"order_id\":\"44444444-4444-4444-8444-444444444444\""));
        assertFalse(with.contains(",,"));
    }

    @Test
    public void saleVoidedAndShiftClosedUseTheirEventTypes() {
        String voided = IntegrationEventFactory.saleVoided(ticket(), config());
        assertTrue(voided.contains("\"event_type\":\"sale.voided\""));

        String shift = IntegrationEventFactory.shiftClosed("session-1", "CAJA-01", new Date(1700000000000L), config());
        assertTrue(shift.contains("\"event_type\":\"shift.closed\""));
        assertTrue(shift.contains("\"pos_session_id\":\"session-1\""));
        assertTrue(shift.contains("\"closed_at\":\"2023-11-14T22:13:20.000Z\""));

        String opened = IntegrationEventFactory.shiftOpened("session-1", "CAJA-01", new Date(1700000000000L), config());
        assertTrue(opened.contains("\"event_type\":\"shift.opened\""));
        assertTrue(opened.contains("\"pos_session_id\":\"session-1\""));
        assertTrue(opened.contains("\"opened_at\":\"2023-11-14T22:13:20.000Z\""));
        assertFalse(opened.contains(",,"));
    }

    @Test
    public void centsRoundingUsesHalfUp() {
        assertEquals(2200L, IntegrationEventFactory.toCents(22.0));
        assertEquals(1L, IntegrationEventFactory.toCents(0.005));
        assertEquals(0L, IntegrationEventFactory.toCents(0.004));
    }

    /** Minimal AppProperties stub backed by a map. */
    static final class StubProps implements AppProperties {
        private final Map<String, String> values;

        StubProps(Map<String, String> values) {
            this.values = values;
        }

        @Override
        public File getConfigFile() {
            return null;
        }

        @Override
        public String getHost() {
            return values.get("machine.hostname");
        }

        @Override
        public String getProperty(String key) {
            return values.get(key);
        }
    }
}
