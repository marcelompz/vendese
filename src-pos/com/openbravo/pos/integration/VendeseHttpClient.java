//    vendese - Touch Friendly Point Of Sale
//
//    This file is part of vendese (GPLv3). See LICENSE.md.
package com.openbravo.pos.integration;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.Charset;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

/**
 * Minimal HTTPS client for the OrderFlow receiver contract:
 * {@code Authorization: Bearer <apiKey>}, {@code X-Signature-256: sha256=<hex>}
 * (HMAC-SHA256 over the exact request bytes) and {@code X-Correlation-Id}.
 */
public final class VendeseHttpClient {

    private static final Charset UTF8 = Charset.forName("UTF-8");
    private static final int TIMEOUT_MS = 15000;

    private VendeseHttpClient() {
    }

    public static String computeSignature(String secret, byte[] body) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(secret.getBytes(UTF8), "HmacSHA256"));
            byte[] digest = mac.doFinal(body);
            StringBuilder hex = new StringBuilder("sha256=");
            for (byte b : digest) {
                hex.append(Character.forDigit((b >> 4) & 0xF, 16));
                hex.append(Character.forDigit(b & 0xF, 16));
            }
            return hex.toString();
        } catch (Exception e) {
            throw new IllegalStateException("HMAC-SHA256 unavailable", e);
        }
    }

    public static final class Response {
        public final int status;
        public final String body;

        public Response(int status, String body) {
            this.status = status;
            this.body = body;
        }
    }

    public static Response postEvent(IntegrationConfig config, String envelopeJson, String correlationId)
            throws IOException {
        byte[] body = envelopeJson.getBytes(UTF8);
        HttpURLConnection conn = (HttpURLConnection) new URL(config.eventsUrl()).openConnection();
        try {
            conn.setRequestMethod("POST");
            conn.setConnectTimeout(TIMEOUT_MS);
            conn.setReadTimeout(TIMEOUT_MS);
            conn.setDoOutput(true);
            conn.setRequestProperty("Content-Type", "application/json; charset=UTF-8");
            if (config.getApiKey() != null) {
                conn.setRequestProperty("Authorization", "Bearer " + config.getApiKey());
                // OrderFlow resuelve la API key del tenant desde x-api-key
                // (ApiKeyGuard), no desde Authorization.
                conn.setRequestProperty("x-api-key", config.getApiKey());
            }
            if (config.getWebhookSecret() != null) {
                conn.setRequestProperty("X-Signature-256", computeSignature(config.getWebhookSecret(), body));
            }
            if (correlationId != null) {
                conn.setRequestProperty("X-Correlation-Id", correlationId);
            }
            OutputStream out = conn.getOutputStream();
            try {
                out.write(body);
            } finally {
                out.close();
            }
            int status = conn.getResponseCode();
            InputStream in = status >= 400 ? conn.getErrorStream() : conn.getInputStream();
            return new Response(status, in == null ? "" : readAll(in));
        } finally {
            conn.disconnect();
        }
    }

    /**
     * GET tenant pre-accounts ({@code gastro/orders}). Same auth headers as
     * the event POST minus the signature: the receiver resolves the tenant
     * from {@code x-api-key} and authorizes with {@code integrations:read}.
     * Never carries a body, so there is nothing to HMAC-sign.
     */
    public static Response getGastroOrders(IntegrationConfig config) throws IOException {
        HttpURLConnection conn = (HttpURLConnection) new URL(config.gastroOrdersUrl()).openConnection();
        try {
            conn.setRequestMethod("GET");
            conn.setConnectTimeout(TIMEOUT_MS);
            conn.setReadTimeout(TIMEOUT_MS);
            conn.setRequestProperty("Accept", "application/json");
            if (config.getApiKey() != null) {
                conn.setRequestProperty("Authorization", "Bearer " + config.getApiKey());
                conn.setRequestProperty("x-api-key", config.getApiKey());
            }
            int status = conn.getResponseCode();
            InputStream in = status >= 400 ? conn.getErrorStream() : conn.getInputStream();
            return new Response(status, in == null ? "" : readAll(in));
        } finally {
            conn.disconnect();
        }
    }

    /**
     * GET catálogo incremental de cambios ({@code catalog/changes?since=...}).
     * Misma autenticación que {@link #getGastroOrders}: sin body, sin HMAC.
     */
    public static Response getCatalogChanges(IntegrationConfig config, String url) throws IOException {
        HttpURLConnection conn = (HttpURLConnection) new URL(url).openConnection();
        try {
            conn.setRequestMethod("GET");
            conn.setConnectTimeout(TIMEOUT_MS);
            conn.setReadTimeout(TIMEOUT_MS);
            conn.setRequestProperty("Accept", "application/json");
            if (config.getApiKey() != null) {
                conn.setRequestProperty("Authorization", "Bearer " + config.getApiKey());
                conn.setRequestProperty("x-api-key", config.getApiKey());
            }
            int status = conn.getResponseCode();
            InputStream in = status >= 400 ? conn.getErrorStream() : conn.getInputStream();
            return new Response(status, in == null ? "" : readAll(in));
        } finally {
            conn.disconnect();
        }
    }

    private static String readAll(InputStream in) throws IOException {
        ByteArrayOutputStream buffer = new ByteArrayOutputStream();
        byte[] chunk = new byte[4096];
        try {
            int read;
            while ((read = in.read(chunk)) >= 0) {
                buffer.write(chunk, 0, read);
            }
        } finally {
            in.close();
        }
        return new String(buffer.toByteArray(), UTF8);
    }
}
