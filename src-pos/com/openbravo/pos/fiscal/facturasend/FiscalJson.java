//    vendese - Touch Friendly Point Of Sale
//
//    This file is part of vendese (GPLv3). See LICENSE.md.
//
//    Minimal JSON writer/parser used by FacturaSend mapping. The POS
//    classpath carries no general JSON library, so documents are built and
//    scanned by hand exactly like {@link com.openbravo.pos.integration.IntegrationEventFactory}
//    and {@link com.openbravo.pos.integration.GastroOrderParser}. Escaping,
//    Unicode and numeric formatting are covered by unit tests.
package com.openbravo.pos.fiscal.facturasend;

import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.util.Locale;

/**
 * Utilidad JSON m\u00ednima sin dependencias externas: escapa cadenas,
 * n\u00fameros (redondeo PYG sin decimales) y construye objetos/arrays planos.
 * Toda la serializaci\u00f3n es determinista y apta para firmar o auditar.
 */
public final class FiscalJson {

    private static final DecimalFormat PYG_FORMAT;
    private static final DecimalFormat RATE_FORMAT;

    static {
        DecimalFormatSymbols symbols = new DecimalFormatSymbols(Locale.ROOT);
        symbols.setDecimalSeparator('.');
        symbols.setGroupingSeparator(',');
        PYG_FORMAT = new DecimalFormat("#,##0", symbols);
        PYG_FORMAT.setGroupingUsed(false);
        RATE_FORMAT = new DecimalFormat("0.##", symbols);
        RATE_FORMAT.setGroupingUsed(false);
    }

    private FiscalJson() {
    }

    /** Escapa una cadena para incluirla como valor de cadena JSON. */
    public static String escape(String value) {
        if (value == null) {
            return "null";
        }
        StringBuilder sb = new StringBuilder(value.length());
        for (int i = 0; i < value.length(); i++) {
            char c = value.charAt(i);
            switch (c) {
                case '"': sb.append("\\\""); break;
                case '\\': sb.append("\\\\"); break;
                case '\n': sb.append("\\n"); break;
                case '\r': sb.append("\\r"); break;
                case '\t': sb.append("\\t"); break;
                case '\b': sb.append("\\b"); break;
                case '\f': sb.append("\\f"); break;
                default:
                    if (c < 0x20) {
                        sb.append(String.format("\\u%04x", (int) c));
                    } else {
                        sb.append(c);
                    }
            }
        }
        return '"' + sb.toString() + '"';
    }

    /** Clave:valor de cadena. {@code first} controla la coma separadora. */
    public static void stringField(StringBuilder sb, String key, String value, boolean first) {
        if (!first) {
            sb.append(',');
        }
        sb.append('"').append(escapeKey(key)).append("\":");
        if (value == null) {
            sb.append("null");
        } else {
            sb.append(escape(value));
        }
    }

    /** Clave:valor booleano. */
    public static void boolField(StringBuilder sb, String key, boolean value, boolean first) {
        if (!first) {
            sb.append(',');
        }
        sb.append('"').append(escapeKey(key)).append("\":").append(value);
    }

    /** Clave:valor entero. */
    public static void intField(StringBuilder sb, String key, int value, boolean first) {
        if (!first) {
            sb.append(',');
        }
        sb.append('"').append(escapeKey(key)).append("\":").append(value);
    }

    /** Clave:valor n\u00famero decimal (forma PYG para importes, punto para tasas). */
    public static void numberField(StringBuilder sb, String key, double value, boolean first, boolean pyg) {
        if (!first) {
            sb.append(',');
        }
        sb.append('"').append(escapeKey(key)).append("\":");
        sb.append(pyg ? PYG_FORMAT.format(value) : RATE_FORMAT.format(value));
    }

    /** Abre un objeto JSON. */
    public static void objectOpen(StringBuilder sb, boolean first) {
        if (!first) {
            sb.append(',');
        }
        sb.append('{');
    }

    /** Cierra un objeto JSON. */
    public static void objectClose(StringBuilder sb) {
        sb.append('}');
    }

    /** Abre un array JSON. */
    public static void arrayOpen(StringBuilder sb, boolean first) {
        if (!first) {
            sb.append(',');
        }
        sb.append('[');
    }

    /** Cierra un array JSON. */
    public static void arrayClose(StringBuilder sb) {
        sb.append(']');
    }

    /** Formatea un importe en guaran\u00edes sin decimales ni separadores de miles. */
    public static String pygAmount(double amount) {
        return PYG_FORMAT.format(amount);
    }

    /** Formatea una tasa de IVA (0, 5 o 10) sin decimales innecesarios. */
    public static String ivaRate(double rate) {
        return RATE_FORMAT.format(rate * 100.0);
    }

    private static String escapeKey(String key) {
        StringBuilder sb = new StringBuilder(key.length());
        for (int i = 0; i < key.length(); i++) {
            char c = key.charAt(i);
            if (c == '"' || c == '\\' || c < 0x20) {
                sb.append(escape(String.valueOf(c)).substring(1, escape(String.valueOf(c)).length() - 1));
            } else {
                sb.append(c);
            }
        }
        return sb.toString();
    }
}
