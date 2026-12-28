//    vendese - Touch Friendly Point Of Sale
//
//    This file is part of vendese (GPLv3). See LICENSE.md.
//
//    Minimal HTTP client for FacturaSend (SIFEN). Java 7, HttpURLConnection,
//    Authorization: Bearer <apiKey>, Content-Type: application/json; charset=utf-8,
//    Accept: application/json. Timeout de conexi\u00f3n/lectura 10 s. Nunca
//    loguea la API key ni el cuerpo de las peticiones.
//    La URL se construye como: baseUrl sin barra final + (/<tenantId> si tenantInPath) + ruta.
package com.openbravo.pos.fiscal.facturasend;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.Charset;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Cliente HTTP m\u00ednimo para FacturaSend. Soporta los endpoints:
 * {@code GET /test}, {@code POST /lote/create}, {@code GET /de/estado/{cdc}},
 * {@code GET /de/xml/{cdc}}, {@code GET /de/kude/{cdc}},
 * {@code GET /de/consultar/{cdc}} y {@code POST /evento/cancelacion}.
 *
 * <p>Todas las peticiones llevan {@code Authorization: Bearer <apiKey>}.
 * La URL se construye a partir de {@link FacturaSendConfig#getBaseUrl()},
 * que ya incorpora {@code /<tenantId>} cuando {@code tenantInPath} es true.</p>
 */
public final class FacturaSendClient {

    private static final Logger logger = Logger.getLogger("com.openbravo.pos.fiscal.facturasend.FacturaSendClient");

    private static final Charset UTF8 = Charset.forName("UTF-8");
    private static final int TIMEOUT_MS = 10000;

    private FacturaSendClient() {
    }

    /** Respuesta HTTP: c\u00f3digo de estado y cuerpo como cadena UTF-8. */
    public static final class Response {
        public final int status;
        public final String body;

        public Response(int status, String body) {
            this.status = status;
            this.body = body;
        }
    }

    /** GET {@code /test} para probar conectividad. */
    public static Response getTest(FacturaSendConfig config) throws IOException {
        URL url = new URL(config.baseUrl() + "/test");
        return request(config, url, "GET", null);
    }

    /** POST {@code /lote/create?draft=&xml=&qr=&tax=} con un array JSON {@code [de]} como cuerpo. */
    public static Response postLoteCreate(FacturaSendConfig config, boolean draft, String bodyJson) throws IOException {
        String query = "?draft=" + (draft ? "true" : "false") + "&xml=true&qr=true&tax=true";
        URL url = new URL(config.baseUrl() + "/lote/create" + query);
        return request(config, url, "POST", bodyJson);
    }

    /** Emite un DE: POST /lote/create en modo borrador segun la configuracion. */
    public static Response emit(FacturaSendConfig config, String bodyJson) throws IOException {
        return postLoteCreate(config, config.isDraftMode(), bodyJson);
    }

    /** Cancela un DE: POST /evento/cancelacion. */
    public static Response cancel(FacturaSendConfig config, String bodyJson) throws IOException {
        return postEventoCancelacion(config, bodyJson);
    }

    /** Sondia estado SIFEN: GET /de/estado/{cdc}. */
    public static Response pollStatus(FacturaSendConfig config, String cdc) throws IOException {
        return getDeEstado(config, cdc);
    }

    /** GET {@code /de/estado/{cdc}} para sondear el estado SIFEN. */
    public static Response getDeEstado(FacturaSendConfig config, String cdc) throws IOException {
        URL url = new URL(config.baseUrl() + "/de/estado/" + cdc);
        return request(config, url, "GET", null);
    }

    /** GET {@code /de/xml/{cdc}} para obtener el XML del DE. */
    public static Response getDeXml(FacturaSendConfig config, String cdc) throws IOException {
        URL url = new URL(config.baseUrl() + "/de/xml/" + cdc);
        return request(config, url, "GET", null);
    }

    /** GET {@code /de/kude/{cdc}} para obtener el KuDE. */
    public static Response getDeKude(FacturaSendConfig config, String cdc) throws IOException {
        URL url = new URL(config.baseUrl() + "/de/kude/" + cdc);
        return request(config, url, "GET", null);
    }

    /** GET {@code /de/consultar/{cdc}} para consultar el detalle del DE. */
    public static Response getDeConsultar(FacturaSendConfig config, String cdc) throws IOException {
        URL url = new URL(config.baseUrl() + "/de/consultar/" + cdc);
        return request(config, url, "GET", null);
    }

    /** POST {@code /evento/cancelacion} con el evento de cancelaci\u00f3n como cuerpo JSON. */
    public static Response postEventoCancelacion(FacturaSendConfig config, String bodyJson) throws IOException {
        URL url = new URL(config.baseUrl() + "/evento/cancelacion");
        return request(config, url, "POST", bodyJson);
    }

    /** Ejecuta una petici\u00f3n HTTP con autenticación Bearer y lectura segura del cuerpo. */
    private static Response request(FacturaSendConfig config, URL url, String method, String bodyJson) throws IOException {
        HttpURLConnection conn = (HttpURLConnection) url.openConnection();
        try {
            conn.setRequestMethod(method);
            conn.setConnectTimeout(TIMEOUT_MS);
            conn.setReadTimeout(TIMEOUT_MS);
            conn.setRequestProperty("Accept", "application/json");
            conn.setRequestProperty("Authorization", "Bearer " + config.getApiKey());
            if (method.equals("POST") && bodyJson != null) {
                conn.setDoOutput(true);
                conn.setRequestProperty("Content-Type", "application/json; charset=utf-8");
                byte[] body = bodyJson.getBytes(UTF8);
                OutputStream out = conn.getOutputStream();
                try {
                    out.write(body);
                } finally {
                    out.close();
                }
            }
            int status = conn.getResponseCode();
            InputStream in = status >= 400 ? conn.getErrorStream() : conn.getInputStream();
            String body = readAll(in);
            logger.log(Level.FINE, "FacturaSend {0} {1} -> HTTP {2} (body length {3})",
                    new Object[]{method, url.getPath(), status, body == null ? 0 : body.length()});
            return new Response(status, body);
        } finally {
            conn.disconnect();
        }
    }

    private static String readAll(InputStream in) throws IOException {
        if (in == null) {
            return "";
        }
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
