// Copyright (c) 2026 Shashank Singh
// SPDX-License-Identifier: MIT

package com.example.annapurna;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.Inet6Address;
import java.net.InetAddress;
import java.net.URI;
import java.net.URL;
import java.text.SimpleDateFormat;
import java.util.Arrays;
import java.util.Date;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TimeZone;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.zip.GZIPInputStream;
import java.util.zip.InflaterInputStream;

/**
 * Hardened HTTP helper for recipe link imports and thumbnail downloads.
 *
 * <p>Provides SSRF guards, manual redirect validation (blocking HTTPS to HTTP
 * downgrades and capping hops), raw byte caps, explicit gzip/deflate decoding,
 * Retry-After parsing, scoped User-Agent fallback on 403/429, cooperative
 * cancellation, a short-lived in-memory cache, image magic-byte checks, and
 * URL shortener expansion.
 */
public final class ImportNetworkUtil {

    public static final int MAX_REDIRECTS = 5;
    public static final int DEFAULT_CONNECT_TIMEOUT_MS = 7000;
    public static final int DEFAULT_READ_TIMEOUT_MS = 7000;
    public static final long CACHE_TTL_MS = 60_000L;
    public static final int MAX_CACHE_ENTRIES = 24;

    static final String[] FALLBACK_USER_AGENTS = {
            "Mozilla/5.0 (Linux; Android 14; Pixel 8) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Mobile Safari/537.36",
            "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Safari/537.36",
            "AnnapurnaRecipeImporter/2.16 (+https://github.com/ShashankS1011/Annapurna)"
    };

    private static final Set<String> SHORTENER_HOSTS = new HashSet<>(Arrays.asList(
            "t.co", "www.t.co",
            "bit.ly", "www.bit.ly",
            "pin.it", "www.pin.it",
            "vm.tiktok.com", "vt.tiktok.com",
            "fb.watch", "www.fb.watch",
            "on.fb.me",
            "rb.gy", "www.rb.gy",
            "tinyurl.com", "www.tinyurl.com",
            "instagr.am", "www.instagr.am",
            "buff.ly", "www.buff.ly",
            "ow.ly", "www.ow.ly",
            "is.gd", "www.is.gd",
            "shorturl.at", "www.shorturl.at",
            "ift.tt", "www.ift.tt",
            "goo.gl"
    ));

    private static final class CacheEntry {
        final int status;
        final byte[] bytes;
        final String contentType;
        final String finalUrl;
        final long retryAfterMs;
        final long expiresAtMs;

        CacheEntry(int status, byte[] bytes, String contentType, String finalUrl,
                   long retryAfterMs, long expiresAtMs) {
            this.status = status;
            this.bytes = bytes;
            this.contentType = contentType;
            this.finalUrl = finalUrl;
            this.retryAfterMs = retryAfterMs;
            this.expiresAtMs = expiresAtMs;
        }
    }

    public static final class RawResponse {
        public final int status;
        public final byte[] bytes;
        public final String contentType;
        public final String finalUrl;
        public final long retryAfterMs;
        public final long elapsedMs;
        public final String errorReason;

        public RawResponse(int status, byte[] bytes, String contentType, String finalUrl,
                           long retryAfterMs, long elapsedMs, String errorReason) {
            this.status = status;
            this.bytes = bytes != null ? bytes : new byte[0];
            this.contentType = contentType != null ? contentType : "";
            this.finalUrl = finalUrl != null ? finalUrl : "";
            this.retryAfterMs = Math.max(0L, retryAfterMs);
            this.elapsedMs = Math.max(0L, elapsedMs);
            this.errorReason = errorReason != null ? errorReason : "";
        }
    }

    private static final Map<String, CacheEntry> RESPONSE_CACHE =
            new LinkedHashMap<>(MAX_CACHE_ENTRIES, 0.75f, true) {
                @Override
                protected boolean removeEldestEntry(Map.Entry<String, CacheEntry> eldest) {
                    return size() > MAX_CACHE_ENTRIES;
                }
            };

    private ImportNetworkUtil() {
    }

    public static synchronized void clearCache() {
        RESPONSE_CACHE.clear();
    }

    public static boolean isShortenerUrl(String rawUrl) {
        if (rawUrl == null || rawUrl.trim().isEmpty()) return false;
        try {
            URI uri = URI.create(rawUrl.trim());
            String host = uri.getHost();
            if (host == null) return false;
            return SHORTENER_HOSTS.contains(host.toLowerCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            return false;
        }
    }

    /**
     * Validates that a target URL is safe to connect to: HTTP/HTTPS only, no userinfo,
     * standard port (80 or 443 or omitted), and not pointing at loopback/private/link-local hosts.
     */
    public static boolean isAllowedRemoteUrl(String rawUrl) {
        if (rawUrl == null || rawUrl.trim().isEmpty()) return false;
        URI uri;
        try {
            uri = URI.create(rawUrl.trim());
        } catch (IllegalArgumentException e) {
            return false;
        }
        String scheme = uri.getScheme();
        if (!"https".equalsIgnoreCase(scheme) && !"http".equalsIgnoreCase(scheme)) {
            return false;
        }
        if (uri.getUserInfo() != null) return false;
        int port = uri.getPort();
        if (port != -1 && port != 80 && port != 443) return false;
        String host = uri.getHost();
        if (host == null || host.trim().isEmpty()) return false;
        return !isBlockedHostLiteral(host);
    }

    /** Checks obvious loopback/private/link-local hostnames and IP literals without DNS I/O. */
    public static boolean isBlockedHostLiteral(String rawHost) {
        if (rawHost == null) return true;
        String host = rawHost.trim().toLowerCase(Locale.ROOT);
        if (host.startsWith("[") && host.endsWith("]")) {
            host = host.substring(1, host.length() - 1);
        }
        if (host.endsWith(".")) {
            host = host.substring(0, host.length() - 1);
        }
        if (host.isEmpty()
                || "localhost".equals(host)
                || host.endsWith(".localhost")
                || host.endsWith(".local")
                || host.endsWith(".internal")
                || host.endsWith(".home.arpa")
                || "metadata.google.internal".equals(host)) {
            return true;
        }
        if (isIpLiteral(host)) {
            try {
                return isPrivateOrReservedAddress(InetAddress.getByName(host));
            } catch (Exception e) {
                return true;
            }
        }
        return false;
    }

    /** Resolves DNS and verifies every returned address is publicly routable. */
    public static boolean isPubliclyRoutableHost(String rawHost) {
        if (isBlockedHostLiteral(rawHost)) return false;
        String host = rawHost.trim();
        if (host.startsWith("[") && host.endsWith("]")) {
            host = host.substring(1, host.length() - 1);
        }
        try {
            InetAddress[] addresses = InetAddress.getAllByName(host);
            if (addresses.length == 0) return false;
            for (InetAddress address : addresses) {
                if (isPrivateOrReservedAddress(address)) return false;
            }
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    static boolean isPrivateOrReservedAddress(InetAddress address) {
        if (address == null) return true;
        if (address.isAnyLocalAddress()
                || address.isLoopbackAddress()
                || address.isLinkLocalAddress()
                || address.isSiteLocalAddress()
                || address.isMulticastAddress()) {
            return true;
        }
        byte[] bytes = address.getAddress();
        if (bytes.length == 4) {
            int b0 = bytes[0] & 0xFF;
            int b1 = bytes[1] & 0xFF;
            if (b0 == 0 || b0 == 10 || b0 == 127) return true;
            if (b0 == 100 && b1 >= 64 && b1 <= 127) return true; // CGNAT 100.64.0.0/10
            if (b0 == 169 && b1 == 254) return true;             // Link-local 169.254.0.0/16
            if (b0 == 172 && b1 >= 16 && b1 <= 31) return true;  // RFC1918
            if (b0 == 192 && b1 == 168) return true;             // RFC1918
            if (b0 == 192 && b1 == 0 && (bytes[2] & 0xFF) == 0) return true;
            return b0 >= 224;
        } else if (address instanceof Inet6Address && bytes.length == 16) {
            int first = bytes[0] & 0xFF;
            // Unique local addresses fc00::/7
            if ((first & 0xFE) == 0xFC) return true;
            // IPv4-mapped ::ffff:a.b.c.d
            boolean mapped = true;
            for (int i = 0; i < 10; i++) {
                if (bytes[i] != 0) {
                    mapped = false;
                    break;
                }
            }
            if (mapped && (bytes[10] & 0xFF) == 0xFF && (bytes[11] & 0xFF) == 0xFF) {
                byte[] v4 = Arrays.copyOfRange(bytes, 12, 16);
                try {
                    return isPrivateOrReservedAddress(InetAddress.getByAddress(v4));
                } catch (Exception e) {
                    return true;
                }
            }
        }
        return false;
    }

    private static boolean isIpLiteral(String host) {
        if (host.contains(":")) return true;
        boolean hasDot = false;
        for (int i = 0; i < host.length(); i++) {
            char c = host.charAt(i);
            if (c == '.') {
                hasDot = true;
            } else if (!Character.isDigit(c)) {
                return false;
            }
        }
        return hasDot;
    }

    /** Blocks silent HTTPS -> HTTP downgrade redirects. */
    public static boolean isRedirectDowngrade(String fromUrl, String toUrl) {
        if (fromUrl == null || toUrl == null) return false;
        return fromUrl.toLowerCase(Locale.ROOT).startsWith("https://")
                && toUrl.toLowerCase(Locale.ROOT).startsWith("http://");
    }

    /** Builds an Accept-Language header matching the user's selected app locale. */
    public static String buildAcceptLanguageHeader(String appLanguage) {
        if (appLanguage == null || appLanguage.trim().isEmpty()) {
            return "en-US,en;q=0.9";
        }
        String code = appLanguage.trim().toLowerCase(Locale.ROOT);
        int dash = code.indexOf('-');
        String base = dash > 0 ? code.substring(0, dash) : code;
        switch (base) {
            case "hi":
                return "hi-IN,hi;q=0.9,en-IN;q=0.8,en;q=0.6";
            case "mr":
                return "mr-IN,mr;q=0.9,hi;q=0.7,en-IN;q=0.6,en;q=0.5";
            case "gu":
                return "gu-IN,gu;q=0.9,hi;q=0.7,en-IN;q=0.6,en;q=0.5";
            case "ta":
                return "ta-IN,ta;q=0.9,en-IN;q=0.8,en;q=0.6";
            case "bn":
                return "bn-IN,bn;q=0.9,en-IN;q=0.8,en;q=0.6";
            default:
                return "en-US,en;q=0.9";
        }
    }

    /** Parses HTTP Retry-After header (seconds or IMF-fixdate) into milliseconds delay. */
    public static long parseRetryAfterMillis(String headerValue, long nowMillis) {
        if (headerValue == null || headerValue.trim().isEmpty()) return 0L;
        String trimmed = headerValue.trim();
        try {
            long seconds = Long.parseLong(trimmed);
            return seconds > 0 ? Math.min(seconds * 1000L, 300_000L) : 0L;
        } catch (NumberFormatException ignored) {
        }
        String[] patterns = {
                "EEE, dd MMM yyyy HH:mm:ss zzz",
                "EEEE, dd-MMM-yy HH:mm:ss zzz",
                "EEE MMM d HH:mm:ss yyyy"
        };
        for (String pattern : patterns) {
            try {
                SimpleDateFormat sdf = new SimpleDateFormat(pattern, Locale.US);
                sdf.setTimeZone(TimeZone.getTimeZone("GMT"));
                Date parsed = sdf.parse(trimmed);
                if (parsed != null) {
                    long delta = parsed.getTime() - nowMillis;
                    return delta > 0 ? Math.min(delta, 300_000L) : 0L;
                }
            } catch (Exception ignored) {
            }
        }
        return 0L;
    }

    /** Detects image extension purely from file magic bytes, returning null for non-image payloads. */
    public static String detectExtensionFromMagicBytes(byte[] bytes, int length) {
        if (bytes == null || length < 4) return null;
        // JPEG: FF D8 FF
        if ((bytes[0] & 0xFF) == 0xFF
                && (bytes[1] & 0xFF) == 0xD8
                && (bytes[2] & 0xFF) == 0xFF) {
            return ".jpg";
        }
        // PNG: 89 50 4E 47 0D 0A 1A 0A
        if (length >= 8
                && (bytes[0] & 0xFF) == 0x89
                && bytes[1] == 0x50
                && bytes[2] == 0x4E
                && bytes[3] == 0x47
                && (bytes[4] & 0xFF) == 0x0D
                && (bytes[5] & 0xFF) == 0x0A
                && (bytes[6] & 0xFF) == 0x1A
                && (bytes[7] & 0xFF) == 0x0A) {
            return ".png";
        }
        // GIF: GIF87a or GIF89a
        if (length >= 6
                && bytes[0] == 'G'
                && bytes[1] == 'I'
                && bytes[2] == 'F'
                && bytes[3] == '8'
                && (bytes[4] == '7' || bytes[4] == '9')
                && bytes[5] == 'a') {
            return ".gif";
        }
        // WebP: RIFF....WEBP
        if (length >= 12
                && bytes[0] == 'R'
                && bytes[1] == 'I'
                && bytes[2] == 'F'
                && bytes[3] == 'F'
                && bytes[8] == 'W'
                && bytes[9] == 'E'
                && bytes[10] == 'B'
                && bytes[11] == 'P') {
            return ".webp";
        }
        return null;
    }

    /** Wraps raw stream with gzip or deflate decompression when indicated by Content-Encoding. */
    public static InputStream wrapCompressedStream(InputStream raw, String contentEncoding)
            throws IOException {
        if (raw == null || contentEncoding == null) return raw;
        String enc = contentEncoding.trim().toLowerCase(Locale.ROOT);
        if (enc.contains("gzip")) {
            return new GZIPInputStream(raw);
        }
        if (enc.contains("deflate")) {
            return new InflaterInputStream(raw);
        }
        return raw;
    }

    /** Reads at most {@code maxBytes} bytes from a stream, preventing unbounded allocations. */
    public static byte[] readBoundedBytes(InputStream in, int maxBytes, AtomicBoolean cancelled)
            throws IOException {
        if (in == null || maxBytes <= 0) return new byte[0];
        ByteArrayOutputStream out = new ByteArrayOutputStream(Math.min(maxBytes, 16 * 1024));
        byte[] buffer = new byte[8192];
        int total = 0;
        int read;
        while (total < maxBytes) {
            if (cancelled != null && cancelled.get()) {
                throw new IOException("cancelled");
            }
            int remaining = maxBytes - total;
            read = in.read(buffer, 0, Math.min(buffer.length, remaining));
            if (read < 0) break;
            out.write(buffer, 0, read);
            total += read;
        }
        return out.toByteArray();
    }

    /**
     * Resolves a URL shortener (t.co, bit.ly, pin.it, vm.tiktok.com, fb.watch, rb.gy)
     * using HEAD/GET with manual redirect checks and SSRF validation.
     */
    public static String resolveShortUrl(String rawUrl, AtomicBoolean cancelled) {
        if (!isShortenerUrl(rawUrl) || !isAllowedRemoteUrl(rawUrl)) return rawUrl;
        String current = rawUrl.trim();
        for (int hop = 0; hop < MAX_REDIRECTS; hop++) {
            if (cancelled != null && cancelled.get()) break;
            if (!isAllowedRemoteUrl(current)) return rawUrl;
            try {
                URI parsed = URI.create(current);
                if (!isPubliclyRoutableHost(parsed.getHost())) return rawUrl;
            } catch (Exception e) {
                return rawUrl;
            }
            HttpURLConnection conn = null;
            try {
                conn = (HttpURLConnection) new URL(current).openConnection();
                conn.setRequestMethod("HEAD");
                conn.setInstanceFollowRedirects(false);
                conn.setConnectTimeout(4000);
                conn.setReadTimeout(4000);
                conn.setRequestProperty("User-Agent", FALLBACK_USER_AGENTS[0]);
                int code = conn.getResponseCode();
                if (isRedirectStatus(code)) {
                    String location = conn.getHeaderField("Location");
                    if (location == null || location.trim().isEmpty()) break;
                    String next = new URL(new URL(current), location.trim()).toString();
                    if (isRedirectDowngrade(current, next) || !isAllowedRemoteUrl(next)) break;
                    current = next;
                    continue;
                }
                break;
            } catch (Exception ignored) {
                break;
            } finally {
                if (conn != null) conn.disconnect();
            }
        }
        return current;
    }

    /**
     * Executes a hardened HTTP GET with manual redirects, SSRF blocking, compression
     * decoding, raw byte cap, scoped User-Agent fallback on 403/429, plain HTTP to
     * HTTPS retry, and short-lived caching.
     */
    public static RawResponse fetchBytes(
            String targetUrl,
            int maxBytes,
            String customUserAgent,
            String acceptLanguage,
            boolean allowCache,
            AtomicBoolean cancelled
    ) {
        long start = System.currentTimeMillis();
        if (cancelled != null && cancelled.get()) {
            return new RawResponse(-1, null, "", targetUrl, 0L, 0L, "cancelled");
        }
        if (!isAllowedRemoteUrl(targetUrl)) {
            return new RawResponse(-1, null, "", targetUrl, 0L,
                    System.currentTimeMillis() - start, "blocked_url");
        }

        String cacheKey = targetUrl + "|" + maxBytes + "|" + (acceptLanguage == null ? "" : acceptLanguage);
        if (allowCache) {
            synchronized (RESPONSE_CACHE) {
                CacheEntry cached = RESPONSE_CACHE.get(cacheKey);
                if (cached != null && cached.expiresAtMs > System.currentTimeMillis()) {
                    return new RawResponse(cached.status, cached.bytes, cached.contentType,
                            cached.finalUrl, cached.retryAfterMs,
                            System.currentTimeMillis() - start, "");
                }
            }
        }

        String primaryUa = (customUserAgent != null && !customUserAgent.isEmpty())
                ? customUserAgent : FALLBACK_USER_AGENTS[0];
        RawResponse response = executeWithRedirects(targetUrl, maxBytes, primaryUa, acceptLanguage, cancelled);

        // Retry plain HTTP once over HTTPS on transport failure.
        if (response.status < 0
                && !"cancelled".equals(response.errorReason)
                && !"blocked_url".equals(response.errorReason)
                && targetUrl.toLowerCase(Locale.ROOT).startsWith("http://")) {
            String httpsUrl = "https://" + targetUrl.substring("http://".length());
            RawResponse upgraded = executeWithRedirects(httpsUrl, maxBytes, primaryUa, acceptLanguage, cancelled);
            if (upgraded.status > 0) {
                response = upgraded;
            }
        }

        // Scoped User-Agent fallback only when blocked with 403 or 429.
        if ((response.status == 403 || response.status == 429)
                && (customUserAgent == null || customUserAgent.isEmpty())
                && (cancelled == null || !cancelled.get())) {
            RawResponse fallback = executeWithRedirects(
                    response.finalUrl.isEmpty() ? targetUrl : response.finalUrl,
                    maxBytes, FALLBACK_USER_AGENTS[1], acceptLanguage, cancelled);
            if (fallback.status >= 200 && fallback.status < 400) {
                response = fallback;
            }
        }

        if (allowCache && response.status >= 200 && response.status < 300 && response.bytes.length > 0) {
            synchronized (RESPONSE_CACHE) {
                RESPONSE_CACHE.put(cacheKey, new CacheEntry(
                        response.status, response.bytes, response.contentType,
                        response.finalUrl, response.retryAfterMs,
                        System.currentTimeMillis() + CACHE_TTL_MS));
            }
        }
        return response;
    }

    private static RawResponse executeWithRedirects(
            String startUrl,
            int maxBytes,
            String userAgent,
            String acceptLanguage,
            AtomicBoolean cancelled
    ) {
        long start = System.currentTimeMillis();
        String current = startUrl;
        for (int hop = 0; hop <= MAX_REDIRECTS; hop++) {
            if (cancelled != null && cancelled.get()) {
                return new RawResponse(-1, null, "", current, 0L,
                        System.currentTimeMillis() - start, "cancelled");
            }
            if (!isAllowedRemoteUrl(current)) {
                return new RawResponse(-1, null, "", current, 0L,
                        System.currentTimeMillis() - start, "blocked_url");
            }
            try {
                URI uri = URI.create(current);
                if (!isPubliclyRoutableHost(uri.getHost())) {
                    return new RawResponse(-1, null, "", current, 0L,
                            System.currentTimeMillis() - start, "blocked_ssrf");
                }
            } catch (Exception e) {
                return new RawResponse(-1, null, "", current, 0L,
                        System.currentTimeMillis() - start, "invalid_url");
            }

            HttpURLConnection conn = null;
            try {
                conn = (HttpURLConnection) new URL(current).openConnection();
                conn.setConnectTimeout(DEFAULT_CONNECT_TIMEOUT_MS);
                conn.setReadTimeout(DEFAULT_READ_TIMEOUT_MS);
                conn.setInstanceFollowRedirects(false);
                conn.setRequestProperty("User-Agent", userAgent);
                conn.setRequestProperty("Accept-Encoding", "gzip, deflate");
                conn.setRequestProperty("Accept-Language",
                        acceptLanguage != null && !acceptLanguage.isEmpty()
                                ? acceptLanguage : "en-US,en;q=0.9");

                int status = conn.getResponseCode();
                if (isRedirectStatus(status)) {
                    String location = conn.getHeaderField("Location");
                    if (location == null || location.trim().isEmpty()) {
                        return new RawResponse(status, null, "", current, 0L,
                                System.currentTimeMillis() - start, "empty_redirect");
                    }
                    String next = new URL(new URL(current), location.trim()).toString();
                    if (isRedirectDowngrade(current, next)) {
                        return new RawResponse(status, null, "", current, 0L,
                                System.currentTimeMillis() - start, "redirect_downgrade");
                    }
                    if (!isAllowedRemoteUrl(next)) {
                        return new RawResponse(status, null, "", current, 0L,
                                System.currentTimeMillis() - start, "blocked_redirect");
                    }
                    current = next;
                    continue;
                }

                long retryAfter = status == 429
                        ? parseRetryAfterMillis(conn.getHeaderField("Retry-After"), System.currentTimeMillis())
                        : 0L;
                String contentType = conn.getContentType();
                String contentEncoding = conn.getContentEncoding();
                InputStream rawStream = status >= 400 ? conn.getErrorStream() : conn.getInputStream();
                byte[] data = new byte[0];
                if (rawStream != null) {
                    try (InputStream wrapped = wrapCompressedStream(rawStream, contentEncoding)) {
                        data = readBoundedBytes(wrapped, maxBytes, cancelled);
                    }
                }
                return new RawResponse(status, data, contentType, current, retryAfter,
                        System.currentTimeMillis() - start, "");
            } catch (Exception e) {
                String reason = (cancelled != null && cancelled.get()) ? "cancelled" : e.getClass().getSimpleName();
                return new RawResponse(-1, null, "", current, 0L,
                        System.currentTimeMillis() - start, reason);
            } finally {
                if (conn != null) conn.disconnect();
            }
        }
        return new RawResponse(-1, null, "", current, 0L,
                System.currentTimeMillis() - start, "too_many_redirects");
    }

    static boolean isRedirectStatus(int status) {
        return status == HttpURLConnection.HTTP_MOVED_PERM
                || status == HttpURLConnection.HTTP_MOVED_TEMP
                || status == HttpURLConnection.HTTP_SEE_OTHER
                || status == 307
                || status == 308;
    }
}
