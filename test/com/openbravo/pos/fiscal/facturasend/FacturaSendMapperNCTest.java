package com.openbravo.pos.fiscal.facturasend;

import static org.junit.Assert.assertTrue;

import com.openbravo.pos.customers.CustomerInfoExt;
import com.openbravo.pos.ticket.TicketInfo;
import com.openbravo.pos.ticket.TicketLineInfo;
import com.openbravo.pos.ticket.TaxInfo;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.junit.Test;

/**
 * Tests for FacturaSendMapper: credit note (tipo 5) and cancellation payload.
 */
public class FacturaSendMapperNCTest {

    private static FacturaSendConfig testConfig() {
        Map<String, String> props = new HashMap<String, String>();
        props.put("facturasend.enabled", "true");
        props.put("facturasend.api.url", "https://api.test.com");
        props.put("facturasend.tenant.id", "tenant-test");
        props.put("facturasend.api.key", "test-key");
        props.put("facturasend.establishment", "1");
        props.put("facturasend.point", "002");
        return FacturaSendConfig.load(new StubProps(props));
    }

    private static TicketInfo buildTicket() {
        CustomerInfoExt customer = new CustomerInfoExt("C-001");
        customer.setTaxid("3203042-8");
        customer.setName("PESALLACCIA ZALDIVAR, MARCELO MARTIN");
        customer.setSifenCountryCode("PRY");
        customer.setSifenTaxpayerType(SifenConstants.TAXPAYER_TYPE_LEGAL);

        TicketInfo ticket = new TicketInfo();
        ticket.setDate(new java.util.Date());
        ticket.setTicketType(TicketInfo.RECEIPT_NORMAL);
        ticket.setCustomer(customer);

        TaxInfo tax10 = new TaxInfo("IVA10", "IVA 10%", "CAT-IVA", null, null, 0.10, false, 0);
        TicketLineInfo line = new TicketLineInfo("PROD-001", "Producto de prueba", "IVA10", 1.0, 100000.0, tax10);
        List<TicketLineInfo> lines = new ArrayList<TicketLineInfo>();
        lines.add(line);
        ticket.setLines(lines);

        return ticket;
    }

    @Test
    public void notaCreditoHasTipoDocumento5() {
        FacturaSendConfig config = testConfig();
        TicketInfo ticket = buildTicket();
        String json = FacturaSendMapper.mapTicketToNotaCredito(ticket, 1,
                config.getEstablishment(), config.getPoint(), config.getSeries(), config,
                "01801206405001002000000122026122718419366395",
                "001-002-0000001", "2026-12-27T21:54:28");
        assertTrue("Debe contener tipoDocumento 5", json.contains("\"tipoDocumento\":5"));
    }

    @Test
    public void notaCreditoHasDocumentoAsociado() {
        FacturaSendConfig config = testConfig();
        TicketInfo ticket = buildTicket();
        String json = FacturaSendMapper.mapTicketToNotaCredito(ticket, 1,
                config.getEstablishment(), config.getPoint(), config.getSeries(), config,
                "01801206405001002000000122026122718419366395",
                "001-002-0000001", "2026-12-27T21:54:28");
        assertTrue("Debe contener documentoAsociado", json.contains("\"documentoAsociado\""));
        assertTrue("Debe contener CDC de referencia",
                json.contains("01801206405001002000000122026122718419366395"));
        assertTrue("Debe contener formato 1", json.contains("\"formato\":1"));
    }

    @Test
    public void notaCreditoHasMotivoNumerico() {
        FacturaSendConfig config = testConfig();
        TicketInfo ticket = buildTicket();
        String json = FacturaSendMapper.mapTicketToNotaCredito(ticket, 1,
                config.getEstablishment(), config.getPoint(), config.getSeries(), config,
                "01801206405001002000000122026122718419366395",
                "001-002-0000001", "2026-12-27T21:54:28");
        assertTrue("Debe contener notaCreditoDebito", json.contains("\"notaCreditoDebito\""));
        assertTrue("Debe contener motivo numerico", json.contains("\"motivo\":2"));
    }

    @Test
    public void notaCreditoHasCliente() {
        FacturaSendConfig config = testConfig();
        TicketInfo ticket = buildTicket();
        String json = FacturaSendMapper.mapTicketToNotaCredito(ticket, 1,
                config.getEstablishment(), config.getPoint(), config.getSeries(), config,
                "01801206405001002000000122026122718419366395",
                "001-002-0000001", "2026-12-27T21:54:28");
        assertTrue("Debe contener cliente", json.contains("\"cliente\""));
        assertTrue("Debe contener razonSocial del cliente",
                json.contains("PESALLACCIA ZALDIVAR, MARCELO MARTIN"));
    }

    @Test
    public void notaCreditoHasItems() {
        FacturaSendConfig config = testConfig();
        TicketInfo ticket = buildTicket();
        String json = FacturaSendMapper.mapTicketToNotaCredito(ticket, 1,
                config.getEstablishment(), config.getPoint(), config.getSeries(), config,
                "01801206405001002000000122026122718419366395",
                "001-002-0000001", "2026-12-27T21:54:28");
        assertTrue("Debe contener items", json.contains("\"items\""));
        assertTrue("Debe contener codigo del item", json.contains("PROD-001"));
    }

    /** Minimal AppProperties stub. */
    static final class StubProps implements com.openbravo.pos.forms.AppProperties {
        private final Map<String, String> values;

        StubProps(Map<String, String> values) {
            this.values = values;
        }

        @Override
        public java.io.File getConfigFile() {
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
