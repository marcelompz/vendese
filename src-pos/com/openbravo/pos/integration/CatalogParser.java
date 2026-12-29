//    vendese - Touch Friendly Point Of Sale
//
//    This file is part of vendese (GPLv3). See LICENSE.md.
package com.openbravo.pos.integration;

import java.util.ArrayList;
import java.util.List;

/**
 * Extractor mínimo para la respuesta del feed de cambios de catálogo de
 * OrderFlow ({@code {"categories":[...],"products":[...],"taxes":[...]}}).
 * El classpath del POS no lleva librería JSON, así que escanea objetos
 * balanceados respetando strings/escapes y extrae campos planos por clave.
 * Es intencionalmente tolerante: fragmentos desconocidos o malformados
 * producen menos campos, nunca una excepción.
 */
public final class CatalogParser {

    private CatalogParser() {
    }

    public static List<CatalogItem> parseCatalogChanges(String json) {
        List<CatalogItem> items = new ArrayList<CatalogItem>();
        if (json == null) {
            return items;
        }

        // Categorías
        int catStart = json.indexOf("\"categories\"");
        if (catStart >= 0) {
            int open = json.indexOf('[', catStart);
            if (open >= 0) {
                for (String segment : objectSegments(json, open)) {
                    CatalogItem item = parseCategory(segment);
                    if (item != null && item.externalId != null) {
                        items.add(item);
                    }
                }
            }
        }

        // Productos
        int prodStart = json.indexOf("\"products\"");
        if (prodStart >= 0) {
            int open = json.indexOf('[', prodStart);
            if (open >= 0) {
                for (String segment : objectSegments(json, open)) {
                    CatalogItem item = parseProduct(segment);
                    if (item != null && item.externalId != null) {
                        items.add(item);
                    }
                }
            }
        }

        // Impuestos
        int taxStart = json.indexOf("\"taxes\"");
        if (taxStart >= 0) {
            int open = json.indexOf('[', taxStart);
            if (open >= 0) {
                for (String segment : objectSegments(json, open)) {
                    CatalogItem item = parseTax(segment);
                    if (item != null && item.externalId != null) {
                        items.add(item);
                    }
                }
            }
        }

        return items;
    }

    private static CatalogItem parseCategory(String segment) {
        String externalId = stringField(segment, "external_id");
        String name = stringField(segment, "name");
        String parentExternalId = stringField(segment, "parent_external_id");
        Integer catShowName = null;
        String csn = stringField(segment, "cat_show_name");
        if (csn != null) {
            try {
                catShowName = Integer.parseInt(csn);
            } catch (NumberFormatException ignored) {
            }
        }
        return new CatalogItem("CATEGORY", externalId, null, name, parentExternalId,
                null, null, null, null, null, catShowName, "SYNCED");
    }

    private static CatalogItem parseProduct(String segment) {
        String externalId = stringField(segment, "external_id");
        String name = stringField(segment, "name");
        String reference = stringField(segment, "reference");
        String code = stringField(segment, "code");
        String categoryExternalId = stringField(segment, "category_external_id");
        String taxExternalId = stringField(segment, "tax_external_id");
        Double priceBuy = numberField(segment, "price_buy");
        Double priceSell = numberField(segment, "price_sell");
        return new CatalogItem("PRODUCT", externalId, null, name, categoryExternalId,
                null, priceBuy, priceSell, reference, code, null, "SYNCED");
    }

    private static CatalogItem parseTax(String segment) {
        String externalId = stringField(segment, "external_id");
        String name = stringField(segment, "name");
        String taxCategoryExternalId = stringField(segment, "tax_category_external_id");
        Double rate = numberField(segment, "rate");
        return new CatalogItem("TAX", externalId, null, name, taxCategoryExternalId,
                rate, null, null, null, null, null, "SYNCED");
    }

    /**
     * Segmentos de objeto de nivel superior del array que empieza en {@code
     * open} (debe apuntar a '['). Respeta strings y escapes para que llaves
     * dentro de valores no dividan segmentos.
     */
    static List<String> objectSegments(String json, int open) {
        List<String> segments = new ArrayList<String>();
        int depth = 0;
        int start = -1;
        boolean inString = false;
        boolean escaped = false;
        for (int i = open; i < json.length(); i++) {
            char c = json.charAt(i);
            if (inString) {
                if (escaped) {
                    escaped = false;
                } else if (c == '\\') {
                    escaped = true;
                } else if (c == '"') {
                    inString = false;
                }
                continue;
            }
            if (c == '"') {
                inString = true;
            } else if (c == '{') {
                if (depth == 1) {
                    start = i;
                }
                depth++;
            } else if (c == '}') {
                depth--;
                if (depth == 1 && start >= 0) {
                    segments.add(json.substring(start, i + 1));
                    start = -1;
                } else if (depth <= 0) {
                    break;
                }
            } else if (c == '[') {
                depth++;
            } else if (c == ']') {
                depth--;
                if (depth <= 0) {
                    break;
                }
            }
        }
        return segments;
    }

    static String stringField(String segment, String key) {
        int valueAt = valueStart(segment, key);
        if (valueAt < 0 || valueAt >= segment.length() || segment.charAt(valueAt) != '"') {
            return null;
        }
        StringBuilder value = new StringBuilder();
        boolean escaped = false;
        for (int i = valueAt + 1; i < segment.length(); i++) {
            char c = segment.charAt(i);
            if (escaped) {
                value.append(unescape(c, segment, i));
                escaped = false;
                if (c == 'u' && i + 4 < segment.length()) {
                    i += 4;
                }
            } else if (c == '\\') {
                escaped = true;
            } else if (c == '"') {
                return value.toString();
            } else {
                value.append(c);
            }
        }
        return null;
    }

    private static char unescape(char c, String segment, int at) {
        switch (c) {
            case 'n':
                return '\n';
            case 't':
                return '\t';
            case 'r':
                return '\r';
            case 'b':
                return '\b';
            case 'f':
                return '\f';
            case 'u':
                try {
                    return (char) Integer.parseInt(segment.substring(at + 1, at + 5), 16);
                } catch (RuntimeException e) {
                    return 'u';
                }
            default:
                return c;
        }
    }

    static double numberField(String segment, String key) {
        int valueAt = valueStart(segment, key);
        if (valueAt < 0 || valueAt >= segment.length()) {
            return 0.0;
        }
        if (segment.charAt(valueAt) == '"') {
            String quoted = stringField(segment, key);
            if (quoted == null) {
                return 0.0;
            }
            try {
                return Double.parseDouble(quoted.trim());
            } catch (NumberFormatException e) {
                return 0.0;
            }
        }
        int end = valueAt;
        while (end < segment.length() && "-0123456789.eE+".indexOf(segment.charAt(end)) >= 0) {
            end++;
        }
        if (end == valueAt) {
            return 0.0;
        }
        try {
            return Double.parseDouble(segment.substring(valueAt, end));
        } catch (NumberFormatException e) {
            return 0.0;
        }
    }

    /** Índice del primer carácter de valor después de {@code "key":}, o -1. */
    private static int valueStart(String segment, String key) {
        String needle = "\"" + key + "\"";
        int at = segment.indexOf(needle);
        if (at < 0) {
            return -1;
        }
        int colon = segment.indexOf(':', at + needle.length());
        if (colon < 0) {
            return -1;
        }
        int i = colon + 1;
        while (i < segment.length() && Character.isWhitespace(segment.charAt(i))) {
            i++;
        }
        return i;
    }
}
