//    vendese - Touch Friendly Point Of Sale
//
//    This file is part of vendese (GPLv3). See LICENSE.md.
package com.openbravo.pos.integration;

import java.util.ArrayList;
import java.util.List;

/**
 * Minimal extractor for the OrderFlow {@code gastro/orders} response
 * ({@code {"orders":[{...,"lines":[{...}]}]}}). The POS classpath carries no
 * JSON library (see {@link IntegrationEventFactory}), so this scans balanced
 * objects respecting strings/escapes and pulls flat fields by key. It is
 * intentionally tolerant: unknown or malformed fragments yield fewer fields,
 * never an exception.
 */
public final class GastroOrderParser {

    private GastroOrderParser() {
    }

    public static List<GastroOrder> parseOrders(String json) {
        List<GastroOrder> orders = new ArrayList<GastroOrder>();
        if (json == null) {
            return orders;
        }
        int arrayStart = json.indexOf("\"orders\"");
        if (arrayStart < 0) {
            return orders;
        }
        int open = json.indexOf('[', arrayStart);
        if (open < 0) {
            return orders;
        }
        for (String segment : objectSegments(json, open)) {
            GastroOrder order = parseOrder(segment);
            if (order != null && order.getId() != null) {
                orders.add(order);
            }
        }
        return orders;
    }

    private static GastroOrder parseOrder(String segment) {
        List<GastroOrder.Line> lines = new ArrayList<GastroOrder.Line>();
        int linesAt = segment.indexOf("\"lines\"");
        if (linesAt >= 0) {
            int open = segment.indexOf('[', linesAt);
            if (open >= 0) {
                for (String lineSegment : objectSegments(segment, open)) {
                    String productId = stringField(lineSegment, "product_id");
                    if (productId != null) {
                        lines.add(new GastroOrder.Line(productId,
                                numberField(lineSegment, "quantity"),
                                numberField(lineSegment, "price_at_sale"),
                                numberField(lineSegment, "tax_amount")));
                    }
                }
            }
        }
        return new GastroOrder(
                stringField(segment, "id"),
                stringField(segment, "bill_id"),
                stringField(segment, "status"),
                stringField(segment, "table_id"),
                numberField(segment, "total"),
                lines);
    }

    /**
     * Balanced top-level object segments of the array starting at {@code open}
     * (which must point at '['). Strings and escapes are respected so braces
     * inside values do not split segments.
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

    /** Index of the first value character after {@code "key":}, or -1. */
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
