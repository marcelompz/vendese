package com.openbravo.pos.fiscal.facturasend;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import com.openbravo.pos.forms.AppProperties;
import com.openbravo.pos.util.AltEncrypter;
import java.io.File;
import java.util.HashMap;
import java.util.Map;
import org.junit.Test;

/**
 * Opt-in behaviour of the FacturaSend configuration: disabled unless
 * explicitly enabled with url + tenant + api key, secrets decrypted from the
 * usual {@code crypt:} storage convention, URL with/without tenant in path.
 */
public class FacturaSendConfigTest {

    private static Map<String, String> base() {
        Map<String, String> props = new HashMap<String, String>();
        props.put("machine.hostname", "CAJA-01");
        return props;
    }

    private static StubProps stub(Map<String, String> props) {
        return new StubProps(props);
    }

    @Test
    public void disabledByDefault() {
        FacturaSendConfig config = FacturaSendConfig.load(stub(base()));
        assertFalse(config.isEnabled());
        assertEquals("test", config.getEnvironment());
        assertTrue(config.isTest());
        assertEquals(1, config.getEstablishment());
        assertEquals("001", config.getPoint());
        assertEquals(30, config.getPollSeconds());
        assertEquals(10, config.getMaxAttempts());
        assertNull(config.getApiKey());
    }

    @Test
    public void enabledRequiresUrlTenantAndApiKey() {
        Map<String, String> props = base();
        props.put("facturasend.enabled", "true");
        assertFalse("enabled without url/tenant/api key must stay inert",
                FacturaSendConfig.load(stub(props)).isEnabled());

        props.put("facturasend.api.url", "https://api.facturasend.com.py");
        props.put("facturasend.tenant.id", "tenant-1");
        props.put("facturasend.api.key", "plain-key");
        FacturaSendConfig config = FacturaSendConfig.load(stub(props));
        assertTrue(config.isEnabled());
        assertEquals("tenant-1", config.getTenantId());
        assertEquals("plain-key", config.getApiKey());
    }

    @Test
    public void tenantInPathFalseDoesNotAppendTenant() {
        Map<String, String> props = base();
        props.put("facturasend.enabled", "true");
        props.put("facturasend.api.url", "http://174.138.49.55:85/api/crossnexioneastest_9085");
        props.put("facturasend.tenant.id", "tenant-1");
        props.put("facturasend.api.key", "plain-key");
        props.put("facturasend.tenant.inpath", "false");
        FacturaSendConfig config = FacturaSendConfig.load(stub(props));
        assertEquals("http://174.138.49.55:85/api/crossnexioneastest_9085", config.baseUrl());
    }

    @Test
    public void tenantInPathTrueAppendsTenant() {
        Map<String, String> props = base();
        props.put("facturasend.enabled", "true");
        props.put("facturasend.api.url", "https://api.facturasend.com.py");
        props.put("facturasend.tenant.id", "tenant-1");
        props.put("facturasend.api.key", "plain-key");
        props.put("facturasend.tenant.inpath", "true");
        FacturaSendConfig config = FacturaSendConfig.load(stub(props));
        assertEquals("https://api.facturasend.com.py/tenant-1", config.baseUrl());
    }

    @Test
    public void cryptSecretsAreDecryptedWithTenantPassPhrase() {
        String tenant = "tenant-abc";
        AltEncrypter cypher = new AltEncrypter("cypherkey" + tenant);
        Map<String, String> props = base();
        props.put("facturasend.enabled", "true");
        props.put("facturasend.api.url", "https://api.facturasend.com.py");
        props.put("facturasend.tenant.id", tenant);
        props.put("facturasend.api.key", "crypt:" + cypher.encrypt("api-key-123"));
        FacturaSendConfig config = FacturaSendConfig.load(stub(props));
        assertEquals("api-key-123", config.getApiKey());
    }

    @Test
    public void draftModeDefaultTrueAndEnvironmentProd() {
        Map<String, String> props = base();
        props.put("facturasend.environment", "prod");
        FacturaSendConfig config = FacturaSendConfig.load(stub(props));
        assertEquals("prod", config.getEnvironment());
        assertFalse(config.isTest());
        assertTrue(config.isDraftMode());
    }

    @Test
    public void establishmentPointPollAndMaxAttemptsParse() {
        Map<String, String> props = base();
        props.put("facturasend.establishment", "2");
        props.put("facturasend.point", "007");
        props.put("facturasend.poll.seconds", "60");
        props.put("facturasend.max.attempts", "5");
        FacturaSendConfig config = FacturaSendConfig.load(stub(props));
        assertEquals(2, config.getEstablishment());
        assertEquals("007", config.getPoint());
        assertEquals(60, config.getPollSeconds());
        assertEquals(5, config.getMaxAttempts());
    }

    @Test
    public void activateInstallsCurrent() {
        FacturaSendConfig config = FacturaSendConfig.load(stub(base()));
        FacturaSendConfig.activate(config);
        assertEquals(config, FacturaSendConfig.current());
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
