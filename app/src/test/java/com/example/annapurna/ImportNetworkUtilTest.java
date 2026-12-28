// Copyright (c) 2026 Shashank Singh
// SPDX-License-Identifier: MIT

package com.example.annapurna;

import org.junit.Test;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.zip.GZIPOutputStream;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

public class ImportNetworkUtilTest {

    @Test
    public void ssrfGuardsBlockPrivateAndSpecialHosts() {
        assertFalse(ImportNetworkUtil.isAllowedRemoteUrl("http://127.0.0.1/recipe"));
        assertFalse(ImportNetworkUtil.isAllowedRemoteUrl("http://localhost:8080/test"));
        assertFalse(ImportNetworkUtil.isAllowedRemoteUrl("http://10.0.0.1/internal"));
        assertFalse(ImportNetworkUtil.isAllowedRemoteUrl("http://192.168.1.5/admin"));
        assertFalse(ImportNetworkUtil.isAllowedRemoteUrl("http://169.254.169.254/latest/meta-data/"));
        assertFalse(ImportNetworkUtil.isAllowedRemoteUrl("http://[::1]/recipe"));
        assertFalse(ImportNetworkUtil.isAllowedRemoteUrl("https://user:pass@example.com/recipe"));
        assertFalse(ImportNetworkUtil.isAllowedRemoteUrl("https://example.com:8443/recipe"));
        assertFalse(ImportNetworkUtil.isAllowedRemoteUrl("file:///etc/passwd"));
        assertFalse(ImportNetworkUtil.isAllowedRemoteUrl("https://metadata.google.internal/"));
        assertTrue(ImportNetworkUtil.isAllowedRemoteUrl("https://www.youtube.com/watch?v=dQw4w9WgXcQ"));
    }

    @Test
    public void blocksHttpsToHttpRedirectDowngrade() {
        assertTrue(ImportNetworkUtil.isRedirectDowngrade(
                "https://example.com/recipe", "http://example.com/recipe"));
        assertFalse(ImportNetworkUtil.isRedirectDowngrade(
                "http://example.com/recipe", "https://example.com/recipe"));
        assertFalse(ImportNetworkUtil.isRedirectDowngrade(
                "https://a.com/x", "https://b.com/y"));
    }

    @Test
    public void buildAcceptLanguageRespectsAppLocale() {
        assertTrue(ImportNetworkUtil.buildAcceptLanguageHeader("hi").startsWith("hi-IN"));
        assertTrue(ImportNetworkUtil.buildAcceptLanguageHeader("mr").startsWith("mr-IN"));
        assertTrue(ImportNetworkUtil.buildAcceptLanguageHeader("gu").startsWith("gu-IN"));
        assertTrue(ImportNetworkUtil.buildAcceptLanguageHeader("ta").startsWith("ta-IN"));
        assertTrue(ImportNetworkUtil.buildAcceptLanguageHeader("bn").startsWith("bn-IN"));
        assertTrue(ImportNetworkUtil.buildAcceptLanguageHeader("en").startsWith("en-US"));
    }

    @Test
    public void parsesRetryAfterHeaderSecondsAndZero() {
        assertEquals(15_000L, ImportNetworkUtil.parseRetryAfterMillis("15", 1000L));
        assertEquals(0L, ImportNetworkUtil.parseRetryAfterMillis("0", 1000L));
        assertEquals(0L, ImportNetworkUtil.parseRetryAfterMillis("invalid", 1000L));
        assertEquals(300_000L, ImportNetworkUtil.parseRetryAfterMillis("9999", 1000L));
    }

    @Test
    public void detectsImageMagicBytesAndRejectsHtml() {
        byte[] jpeg = new byte[]{(byte) 0xFF, (byte) 0xD8, (byte) 0xFF, (byte) 0xE0, 0, 0, 0, 0};
        byte[] png = new byte[]{(byte) 0x89, 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A};
        byte[] gif = "GIF89a......".getBytes(StandardCharsets.US_ASCII);
        byte[] webp = "RIFF1234WEBP".getBytes(StandardCharsets.US_ASCII);
        byte[] html = "<html><body>Access denied</body></html>".getBytes(StandardCharsets.UTF_8);

        assertEquals(".jpg", ImportNetworkUtil.detectExtensionFromMagicBytes(jpeg, jpeg.length));
        assertEquals(".png", ImportNetworkUtil.detectExtensionFromMagicBytes(png, png.length));
        assertEquals(".gif", ImportNetworkUtil.detectExtensionFromMagicBytes(gif, gif.length));
        assertEquals(".webp", ImportNetworkUtil.detectExtensionFromMagicBytes(webp, webp.length));
        assertNull(ImportNetworkUtil.detectExtensionFromMagicBytes(html, html.length));
        assertNull(RemoteThumbnailSaver.resolveSafeExtension(html));
    }

    @Test
    public void decompressesGzipAndEnforcesRawByteCap() throws Exception {
        String payload = "Paneer Butter Masala recipe text repeated. ";
        StringBuilder big = new StringBuilder();
        for (int i = 0; i < 100; i++) big.append(payload);
        ByteArrayOutputStream gz = new ByteArrayOutputStream();
        try (GZIPOutputStream out = new GZIPOutputStream(gz)) {
            out.write(big.toString().getBytes(StandardCharsets.UTF_8));
        }
        try (InputStream in = ImportNetworkUtil.wrapCompressedStream(
                new ByteArrayInputStream(gz.toByteArray()), "gzip")) {
            byte[] capped = ImportNetworkUtil.readBoundedBytes(in, 64, new AtomicBoolean(false));
            assertEquals(64, capped.length);
            byte[] expected = big.toString().substring(0, 64).getBytes(StandardCharsets.UTF_8);
            assertArrayEquals(expected, capped);
        }
    }

    @Test
    public void identifiesShortenerUrls() {
        assertTrue(ImportNetworkUtil.isShortenerUrl("https://pin.it/abc123"));
        assertTrue(ImportNetworkUtil.isShortenerUrl("https://t.co/xyz"));
        assertTrue(ImportNetworkUtil.isShortenerUrl("https://vm.tiktok.com/ZM123/"));
        assertFalse(ImportNetworkUtil.isShortenerUrl("https://www.indianhealthyrecipes.com/dal/"));
    }
}
