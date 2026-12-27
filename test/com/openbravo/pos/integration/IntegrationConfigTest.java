package com.openbravo.pos.integration;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import com.openbravo.pos.util.AltEncrypter;
import java.util.HashMap;
import java.util.Map;
import org.junit.Test;

/**
 * Opt-in behaviour of the OmniFlow emitter configuration: disabled unless
 * explicitly enabled with url + tenant, secrets decrypted from the usual
 * {@code crypt:} storage convention.
 */
public class IntegrationConfigTest {

    private static Map<String, String> base() {
        Map<String, String> props = new HashMap<String, String>();
        props.put("machine.hostname", "CAJA-01");
        return props;
    }

    @Test
    public void disabledByDefault() {
        IntegrationConfig config = IntegrationConfig.load(new IntegrationEventFactoryTest.StubProps(base()));
        assertFalse(config.isEnabled());
        assertEquals("CAJA-01", config.getTerminalId());
        assertEquals(30, config.getPollSeconds());
    }

    @Test
    public void enabledRequiresUrlAndTenant() {
        Map<String, String> props = base();
        props.put("omniflow.enabled", "true");
        assertFalse("enabled without url/tenant must stay inert",
                IntegrationConfig.load(new IntegrationEventFactoryTest.StubProps(props)).isEnabled());

        props.put("omniflow.api.url", "https://erp.example.com/");
        props.put("omniflow.tenant.id", "11111111-1111-4111-8111-111111111111");
        IntegrationConfig config = IntegrationConfig.load(new IntegrationEventFactoryTest.StubProps(props));
        assertTrue(config.isEnabled());
        assertEquals("https://erp.example.com/api/v1/integrations/vendese/events", config.eventsUrl());
        assertEquals("https://erp.example.com/api/v1/integrations/vendese/gastro/orders?limit=100", config.gastroOrdersUrl());
    }

    @Test
    public void httpUrlsAreRejected() {
        Map<String, String> props = base();
        props.put("omniflow.enabled", "true");
        props.put("omniflow.api.url", "http://erp.example.com/api/v1/integrations/vendese/events");
        props.put("omniflow.tenant.id", "11111111-1111-4111-8111-111111111111");
        assertFalse("plain http must be rejected",
                IntegrationConfig.load(new IntegrationEventFactoryTest.StubProps(props)).isEnabled());
    }

    @Test
    public void cryptSecretsAreDecryptedWithTenantPassPhrase() {
        String tenant = "11111111-1111-4111-8111-111111111111";
        AltEncrypter cypher = new AltEncrypter("cypherkey" + tenant);
        Map<String, String> props = base();
        props.put("omniflow.enabled", "true");
        props.put("omniflow.api.url", "https://erp.example.com");
        props.put("omniflow.tenant.id", tenant);
        props.put("omniflow.api.key", "crypt:" + cypher.encrypt("api-key-123"));
        props.put("omniflow.webhook.secret", "crypt:" + cypher.encrypt("whsec-456"));
        IntegrationConfig config = IntegrationConfig.load(new IntegrationEventFactoryTest.StubProps(props));
        assertEquals("api-key-123", config.getApiKey());
        assertEquals("whsec-456", config.getWebhookSecret());
    }

    @Test
    public void plainSecretsAreAcceptedForDevelopment() {
        Map<String, String> props = base();
        props.put("omniflow.tenant.id", "t1");
        props.put("omniflow.webhook.secret", "plain-secret");
        IntegrationConfig config = IntegrationConfig.load(new IntegrationEventFactoryTest.StubProps(props));
        assertEquals("plain-secret", config.getWebhookSecret());
        assertNull(config.getApiKey());
    }
}
