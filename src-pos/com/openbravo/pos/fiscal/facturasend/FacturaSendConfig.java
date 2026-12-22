//    vendese - Touch Friendly Point Of Sale
//
//    This file is part of vendese (GPLv3). See LICENSE.md.
//
//    FacturaSend configuration (PLAN-FACTURACION-ELECTRONICA-FACTURASEND,
//    Fase 1). Every setting is opt-in: with {@code facturasend.enabled}
//    unset/false (the default) the emitter stays completely inert and the
//    POS behaves exactly as before.
//
//    Secrets follow the existing config convention: values starting with
//    {@code crypt:} are decrypted with {@link AltEncrypter} (AES-GCM v2)
//    using the {@code "cypherkey" + tenantId} pass phrase, exactly like
//    {@code db.password}. Plain values are accepted for development.
package com.openbravo.pos.fiscal.facturasend;

import com.openbravo.pos.forms.AppProperties;
import com.openbravo.pos.util.AltEncrypter;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Configuration of FacturaSend (SIFEN) electronic invoicing, read from the
 * usual POS properties:
 *
 * <ul>
 *   <li>{@code facturasend.enabled} — master switch (default false).</li>
 *   <li>{@code facturasend.environment} — {@code test} or {@code prod}</li>
 *   <li>{@code facturasend.api.url} — base URL (test URL already contains tenant path).</li>
 *   <li>{@code facturasend.tenant.id} — tenant identifier; also the encryption salt.</li>
 *   <li>{@code facturasend.tenant.inpath} — whether to append {@code /<tenantId>} to the URL.</li>
 *   <li>{@code facturasend.api.key} — API key, stored {@code crypt:}-prefixed.</li>
 *   <li>{@code facturasend.draft.mode} — draft mode (default true in test).</li>
 *   <li>{@code facturasend.establishment} — SIFEN establishment number.</li>
 *   <li>{@code facturasend.point} — SIFEN point of exposure (e.g. {@code 001}).</li>
 *   <li>{@code facturasend.series} — optional series.</li>
 *   <li>{@code facturasend.poll.seconds} — dispatcher poll interval (default 30).</li>
 *   <li>{@code facturasend.max.attempts} — max transient retries (default 10).</li>
 *   <li>{@code facturasend.issuer.*} — issuer data for KuDE.</li>
 *   <li>{@code facturasend.responsible.*} — responsible user data.</li>
 *   <li>{@code facturasend.iva.rate|type|proportion} — default IVA fallback.</li>
 * </ul>
 */
public final class FacturaSendConfig {

    private static final Logger logger = Logger.getLogger("com.openbravo.pos.fiscal.facturasend.FacturaSendConfig");

    private static volatile FacturaSendConfig current;

    private final boolean enabled;
    private final String environment;
    private final String apiUrl;
    private final String tenantId;
    private final boolean tenantInPath;
    private final String apiKey;
    private final boolean draftMode;
    private final int establishment;
    private final String point;
    private final String series;
    private final int pollSeconds;
    private final int maxAttempts;

    private FacturaSendConfig(boolean enabled, String environment, String apiUrl, String tenantId,
            boolean tenantInPath, String apiKey, boolean draftMode, int establishment,
            String point, String series, int pollSeconds, int maxAttempts) {
        this.enabled = enabled;
        this.environment = environment;
        this.apiUrl = apiUrl;
        this.tenantId = tenantId;
        this.tenantInPath = tenantInPath;
        this.apiKey = apiKey;
        this.draftMode = draftMode;
        this.establishment = establishment;
        this.point = point;
        this.series = series;
        this.pollSeconds = pollSeconds;
        this.maxAttempts = maxAttempts;
    }

    /** Loads the configuration from POS properties. Never throws. */
    public static FacturaSendConfig load(AppProperties props) {
        try {
            String tenantId = trim(props.getProperty("facturasend.tenant.id"));
            String secretPass = "cypherkey" + (tenantId == null ? "" : tenantId);
            String environment = trim(props.getProperty("facturasend.environment"));
            if (environment == null) {
                environment = "test";
            }
            String establishmentStr = firstNonEmpty(props.getProperty("facturasend.establishment"), "1");
            String pointStr = firstNonEmpty(props.getProperty("facturasend.point"), "001");
            String pollStr = firstNonEmpty(props.getProperty("facturasend.poll.seconds"), "30");
            String maxStr = firstNonEmpty(props.getProperty("facturasend.max.attempts"), "10");
            String draftStr = firstNonEmpty(props.getProperty("facturasend.draft.mode"), "true");
            String inpathStr = firstNonEmpty(props.getProperty("facturasend.tenant.inpath"), "true");
            return new FacturaSendConfig(
                    Boolean.parseBoolean(props.getProperty("facturasend.enabled")),
                    environment,
                    trim(props.getProperty("facturasend.api.url")),
                    tenantId,
                    Boolean.parseBoolean(inpathStr),
                    decrypt(props.getProperty("facturasend.api.key"), secretPass),
                    Boolean.parseBoolean(draftStr),
                    parseInt(establishmentStr, 1),
                    pointStr,
                    trim(props.getProperty("facturasend.series")),
                    parseInt(pollStr, 30),
                    parseInt(maxStr, 10));
        } catch (RuntimeException e) {
            logger.log(Level.WARNING, "Cannot read facturasend.* configuration; FacturaSend disabled", e);
            return new FacturaSendConfig(false, "test", null, null, true, null, true, 1, "001", null, 30, 10);
        }
    }

    /** Installs the process-wide configuration used by the writer and dispatcher. */
    public static void activate(FacturaSendConfig config) {
        current = config;
    }

    /** Loads and activates the configuration. Never throws. */
    public static void activate(AppProperties props) {
        activate(load(props));
    }

    /** Current configuration, or null when the POS has not been initialised yet. */
    public static FacturaSendConfig current() {
        return current;
    }

    public boolean isEnabled() {
        return enabled && apiUrl != null && tenantId != null && apiKey != null;
    }

    public String getEnvironment() {
        return environment;
    }

    public boolean isTest() {
        return "test".equalsIgnoreCase(environment);
    }

    public String getApiUrl() {
        return apiUrl;
    }

    public String getTenantId() {
        return tenantId;
    }

    public boolean isTenantInPath() {
        return tenantInPath;
    }

    public String getApiKey() {
        return apiKey;
    }

    public boolean isDraftMode() {
        return draftMode;
    }

    public int getEstablishment() {
        return establishment;
    }

    public String getPoint() {
        return point;
    }

    public String getSeries() {
        return series;
    }

    public int getPollSeconds() {
        return pollSeconds;
    }

    public int getMaxAttempts() {
        return maxAttempts;
    }

    /** Builds the base URL for a request, appending {@code /<tenantId>} when {@code tenantInPath} is true. */
    public String baseUrl() {
        String base = apiUrl;
        while (base.endsWith("/")) {
            base = base.substring(0, base.length() - 1);
        }
        if (tenantInPath && tenantId != null && !tenantId.isEmpty()) {
            base = base + "/" + tenantId;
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

    private static int parseInt(String value, int fallback) {
        try {
            int parsed = Integer.parseInt(value);
            return parsed >= 1 ? parsed : fallback;
        } catch (RuntimeException e) {
            return fallback;
        }
    }

    private static String firstNonEmpty(String a, String fallback) {
        return a != null && !a.trim().isEmpty() ? a.trim() : fallback;
    }
}
