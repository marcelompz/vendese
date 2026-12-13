package com.openbravo.pos.integration;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import java.nio.charset.Charset;
import org.junit.Test;

/**
 * HMAC-SHA256 signature contract shared with the OrderFlow receiver
 * ({@code X-Signature-256: sha256=<hex>} over the exact body bytes).
 */
public class VendeseHttpClientTest {

    private static final Charset UTF8 = Charset.forName("UTF-8");

    @Test
    public void signatureMatchesRfc4231TestCase2() {
        // RFC 4231 HMAC-SHA-256 test case 2: key "Jefe".
        String signature = VendeseHttpClient.computeSignature(
                "Jefe", "what do ya want for nothing?".getBytes(UTF8));
        assertEquals("sha256=5bdcc146bf60754e6a042426089575c75a003f089d2739839dec58b964ec3843", signature);
    }

    @Test
    public void signatureDependsOnBodyAndSecret() {
        String a = VendeseHttpClient.computeSignature("s1", "{\"a\":1}".getBytes(UTF8));
        String b = VendeseHttpClient.computeSignature("s1", "{\"a\":2}".getBytes(UTF8));
        String c = VendeseHttpClient.computeSignature("s2", "{\"a\":1}".getBytes(UTF8));
        assertFalse(a.equals(b));
        assertFalse(a.equals(c));
        assertTrue(a.startsWith("sha256="));
        assertEquals("sha256=".length() + 64, a.length());
    }
}
