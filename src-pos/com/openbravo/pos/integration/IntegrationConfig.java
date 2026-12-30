//    vendese - Touch Friendly Point Of Sale
//
//    This file is part of vendese (GPLv3). See LICENSE.md.
//
//    OmniFlow integration configuration (PLAN-INTEGRACION-OMNIFLOW-ECOSYSTEM
//    Fase 1). Every setting is opt-in: with `omniflow.enabled` unset/false
//    (the default) the emitter stays completely inert and the POS behaves
//    exactly as before.
package com.openbravo.pos.integration;

import com.openbravo.pos.forms.AppProperties;
import com.openbravo.pos.util.AltEncrypter;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Configuration of the OmniFlow (OrderFlow) outbox emitter, read from the
 * usual POS properties:
 *
 * <ul>
 *   <li>{@code omniflow.enabled} — master switch (default false).</li>
 *   <li>{@code omniflow.api.url} — base URL, e.g. {@code https://sites.example.com}.</li>
 *   <li>{@code omniflow.tenant.id} — OrderFlow tenant UUID the terminal reports to.</li>
 *   <li>{@code omniflow.terminal.id} — optional; defaults to {@code machine.hostname}.</li>
 *   <li>{@code omniflow.api.key} — tenant API key, stored {@code crypt:}-prefixed.</li>
 *   <li>{@code omniflow.webhook.secret} — HMAC-SHA256 secret, stored {@code crypt:}-prefixed.</li>
 *   <li>{@code omniflow.poll.seconds} — dispatcher poll interval (default 30).</li>
 * </ul>
 *
 * Secrets follow the existing config convention: values starting with
 * {@code crypt:} are decrypted with {@link AltEncrypter} (AES-GCM v2 under
 * the hood) using the {@code "cypherkey" + tenantId} pass phrase, exactly
 * like {@code db.password}. Plain values are accepted for development.
 */
public final class IntegrationConfig {

    private static final Logger logger = Logger.getLogger("com.openbravo.pos.integration.IntegrationConfig");

    private static volatile IntegrationConfig current;

    private final boolean enabled;
    private final String apiUrl;
    private final String tenantId;
    private final String terminalId;
    private final String apiKey;
    private final String webhookSecret;
    private final int pollSeconds;

    private IntegrationConfig(boolean enabled, String apiUrl, String tenantId, String terminalId,
            String apiKey, String webhookSecret, int pollSeconds) {
        this.enabled = enabled;
        this.apiUrl = apiUrl;
        this.tenantId = tenantId;
        this.terminalId = terminalId;
        this.apiKey = apiKey;
        this.webhookSecret = webhookSecret;
        this.pollSeconds = pollSeconds;
    }

    /** Loads the configuration from POS properties. Never throws. */
    public static IntegrationConfig load(AppProperties props) {
        try {
            String tenantId = trim(props.getProperty("omniflow.tenant.id"));
            String secretPass = "cypherkey" + (tenantId == null ? "" : tenantId);
            return new IntegrationConfig(
                    Boolean.parseBoolean(props.getProperty("omniflow.enabled")),
                    trim(props.getProperty("omniflow.api.url")),
                    tenantId,
                    firstNonEmpty(trim(props.getProperty("omniflow.terminal.id")), props.getHost()),
                    decrypt(props.getProperty("omniflow.api.key"), secretPass),
                    decrypt(props.getProperty("omniflow.webhook.secret"), secretPass),
                    parseInt(props.getProperty("omniflow.poll.seconds"), 30));
        } catch (RuntimeException e) {
            logger.log(Level.WARNING, "Cannot read omniflow.* configuration; integration disabled", e);
            return new IntegrationConfig(false, null, null, null, null, null, 30);
        }
    }

    /** Installs the process-wide configuration used by the writer and dispatcher. */
    public static void activate(IntegrationConfig config) {
        current = config;
    }

    /** Loads, activates and (when enabled) starts the outbox dispatcher. Never throws. */
    public static void activateAndStart(AppProperties props) {
        try {
            IntegrationConfig config = load(props);
            activate(config);
            if (config.isEnabled()) {
                new OutboxDispatcher(props, config).start();
                new CatalogSyncDispatcher(props, config).start();
            }
        } catch (RuntimeException e) {
            logger.log(Level.WARNING, "OmniFlow integration unavailable", e);
        }
    }

    /** Current configuration, or null when the POS has not been initialised yet. */
    public static IntegrationConfig current() {
        return current;
    }

    public boolean isEnabled() {
        return enabled && apiUrl != null && tenantId != null
                && (apiUrl.toLowerCase().startsWith("https://")
                        || apiUrl.toLowerCase().startsWith("http://127.0.0.1")
                        || apiUrl.toLowerCase().startsWith("http://localhost"));
    }

    public String getApiUrl() {
        return apiUrl;
    }

    public String getTenantId() {
        return tenantId;
    }

    public String getTerminalId() {
        return terminalId;
    }

    public String getApiKey() {
        return apiKey;
    }

    public String getWebhookSecret() {
        return webhookSecret;
    }

    public int getPollSeconds() {
        return pollSeconds;
    }

    /** URL of the versioned event receiver in OrderFlow. */
    public String eventsUrl() {
        return baseUrl() + "/api/v1/integrations/vendese/events";
    }

    /** URL of the open gastro pre-accounts of this tenant in OrderFlow. */
    public String gastroOrdersUrl() {
        return baseUrl() + "/api/v1/integrations/vendese/gastro/orders?limit=100";
    }

    /** URL of the incremental catalog changes feed of this tenant in OrderFlow. */
    public String catalogChangesUrl(String since) {
        String value = (since == null) ? "" : since;
        return baseUrl() + "/api/v1/integrations/vendese/catalog/changes?since=" + value;
    }

    private String baseUrl() {
        String base = apiUrl;
        while (base.endsWith("/")) {
            base = base.substring(0, base.length() - 1);
        }
        return base;
    }

    private static String decrypt(String value, String passPhrase) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        if (trimmed.startsWith("crypt:")) {
            String plain = new AltEncrypter(passPhrase).decrypt(trimmed.substring(6));
            return plain == null || plain.isEmpty() ? null : plain;
        }
        return trimmed.isEmpty() ? null : trimmed;
    }

    private static String trim(String value) {
        return value == null || value.trim().isEmpty() ? null : value.trim();
    }

    private static String firstNonEmpty(String a, String b) {
        return a != null ? a : b;
    }

    private static int parseInt(String value, int fallback) {
        try {
            int parsed = Integer.parseInt(value);
            return parsed >= 1 ? parsed : fallback;
        } catch (RuntimeException e) {
            return fallback;
        }
    }
}
