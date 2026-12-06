/*
 * Copyright (c) 2026 Zar
 *
 * This file is part of Zelly's Nexus <https://github.com/Zaynr-Ecosystem/Zelly-s-Nexus>.
 *
 * Zelly's Nexus is free software: you can redistribute it and/or modify it
 * under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version. It is distributed WITHOUT ANY
 * WARRANTY. See the LICENSE file at the root of this repository.
 */
package dev.zellys.nexus.auth;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.time.Instant;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.LongSupplier;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class MojangResolver {
    private static final String MOJANG_API_URL = "https://api.mojang.com/users/profiles/minecraft/";
    private static final Duration TIMEOUT = Duration.ofSeconds(4);
    private static final long CACHE_TTL_SECONDS = 3600L;
    private static final long NEGATIVE_CACHE_TTL_SECONDS = 60L;
    private static final long DEFAULT_RETRY_AFTER_SECONDS = 60L;
    private static final Pattern UUID_PATTERN = Pattern.compile("\"id\"\\s*:\\s*\"([0-9a-fA-F]{32})\"");
    private static final Pattern NAME_PATTERN = Pattern.compile("\"name\"\\s*:\\s*\"([^\"]+)\"");

    public enum Status {
        PREMIUM,
        NOT_PREMIUM,
        UNKNOWN
    }

    public record MojangProfile(String name, UUID id, boolean premium, Status status) {
        public MojangProfile(String name, UUID id, boolean premium) {
            this(name, id, premium, premium ? Status.PREMIUM : Status.NOT_PREMIUM);
        }

        public static MojangProfile notPremium(String name) {
            return new MojangProfile(name, null, false, Status.NOT_PREMIUM);
        }

        public static MojangProfile premium(String name, UUID id) {
            return new MojangProfile(name, id, true, Status.PREMIUM);
        }

        public static MojangProfile unknown(String name) {
            return new MojangProfile(name, null, false, Status.UNKNOWN);
        }
    }

    public record Response(int statusCode, String body, String retryAfter) {
    }

    @FunctionalInterface
    public interface Transport {
        CompletableFuture<Response> get(String url, Duration timeout);
    }

    private record CachedEntry(MojangProfile profile, long expiry) {
    }

    private final Transport transport;
    private volatile Duration timeout;
    private volatile long cacheTtlSeconds;
    private volatile long negativeCacheTtlSeconds;
    private volatile boolean failClosed;
    private final LongSupplier clock;
    private final Map<String, CachedEntry> cache = new ConcurrentHashMap<>();
    private volatile long backoffUntilEpochSecond;

    /** Applies new lookup settings; cached answers keep the expiry they were stored with. */
    public void update(Duration newTimeout, long ttlSeconds, long negativeTtlSeconds, boolean closed) {
        this.timeout = newTimeout;
        this.cacheTtlSeconds = ttlSeconds;
        this.negativeCacheTtlSeconds = negativeTtlSeconds;
        this.failClosed = closed;
    }

    public MojangResolver() {
        this(defaultTransport(TIMEOUT), TIMEOUT, CACHE_TTL_SECONDS, NEGATIVE_CACHE_TTL_SECONDS, true,
                () -> Instant.now().getEpochSecond());
    }

    private volatile java.util.function.BooleanSupplier lookupGate = () -> true;

    public MojangResolver(Duration timeout, long cacheTtlSeconds) {
        this(timeout, cacheTtlSeconds, NEGATIVE_CACHE_TTL_SECONDS, true);
    }

    public MojangResolver(Duration timeout, long cacheTtlSeconds, long negativeCacheTtlSeconds, boolean failClosed) {
        this(defaultTransport(timeout), timeout, cacheTtlSeconds, negativeCacheTtlSeconds, failClosed,
                () -> Instant.now().getEpochSecond());
    }

    public MojangResolver(HttpClient client) {
        this(httpTransport(client), TIMEOUT, CACHE_TTL_SECONDS, NEGATIVE_CACHE_TTL_SECONDS, true,
                () -> Instant.now().getEpochSecond());
    }

    public MojangResolver(HttpClient client, Duration timeout, long cacheTtlSeconds) {
        this(httpTransport(client), timeout, cacheTtlSeconds, NEGATIVE_CACHE_TTL_SECONDS, true,
                () -> Instant.now().getEpochSecond());
    }

    public MojangResolver(Transport transport, Duration timeout, long cacheTtlSeconds, long negativeCacheTtlSeconds,
                          boolean failClosed) {
        this(transport, timeout, cacheTtlSeconds, negativeCacheTtlSeconds, failClosed,
                () -> Instant.now().getEpochSecond());
    }

    public MojangResolver(Transport transport, Duration timeout, long cacheTtlSeconds, long negativeCacheTtlSeconds,
                          boolean failClosed, LongSupplier clock) {
        this.transport = transport;
        this.timeout = timeout;
        this.cacheTtlSeconds = cacheTtlSeconds;
        this.negativeCacheTtlSeconds = negativeCacheTtlSeconds;
        this.failClosed = failClosed;
        this.clock = clock;
    }

    /** Asked before every lookup; false keeps the name check offline (config {@code network.mojang-lookup}). */
    public void setLookupGate(java.util.function.BooleanSupplier gate) {
        this.lookupGate = gate == null ? () -> true : gate;
    }

    public CompletableFuture<MojangProfile> resolve(String username) {
        if (username == null || username.isBlank()) {
            return CompletableFuture.completedFuture(MojangProfile.notPremium(username));
        }
        if (!lookupGate.getAsBoolean()) {
            return CompletableFuture.completedFuture(MojangProfile.unknown(username));
        }
        String key = username.toLowerCase(Locale.ROOT);
        long now = clock.getAsLong();
        CachedEntry cached = cache.get(key);
        if (cached != null && cached.expiry > now) {
            return CompletableFuture.completedFuture(cached.profile);
        }
        if (backoffUntilEpochSecond > now) {
            MojangProfile profile = MojangProfile.unknown(username);
            if (failClosed) {
                cache.put(key, new CachedEntry(profile, Math.min(backoffUntilEpochSecond, now + negativeCacheTtlSeconds)));
            }
            return CompletableFuture.completedFuture(profile);
        }

        try {
            return transport.get(MOJANG_API_URL + username, timeout)
                    .thenApply(response -> handle(username, key, response))
                    .exceptionally(error -> storeUnknown(username, key, clock.getAsLong()));
        } catch (RuntimeException error) {
            return CompletableFuture.completedFuture(storeUnknown(username, key, now));
        }
    }

    public MojangProfile getCached(String username) {
        if (username == null) {
            return null;
        }
        CachedEntry entry = cache.get(username.toLowerCase(Locale.ROOT));
        return (entry != null && entry.expiry > clock.getAsLong()) ? entry.profile : null;
    }

    public void putCache(String username, MojangProfile profile) {
        if (username == null || profile == null) {
            return;
        }
        long now = clock.getAsLong();
        cache.put(username.toLowerCase(Locale.ROOT), new CachedEntry(profile, now + ttl(profile)));
    }

    public static UUID parseMojangUuid(String json) {
        Matcher matcher = UUID_PATTERN.matcher(json);
        if (matcher.find()) {
            String hex = matcher.group(1);
            long mostSig = Long.parseUnsignedLong(hex.substring(0, 16), 16);
            long leastSig = Long.parseUnsignedLong(hex.substring(16, 32), 16);
            return new UUID(mostSig, leastSig);
        }
        return null;
    }

    private MojangProfile handle(String username, String key, Response response) {
        long now = clock.getAsLong();
        if (response == null) {
            return storeUnknown(username, key, now);
        }
        int status = response.statusCode();
        if (status == 200) {
            String body = response.body();
            if (body == null || body.isBlank()) {
                return storeUnknown(username, key, now);
            }
            UUID id = parseMojangUuid(body);
            if (id == null) {
                return storeUnknown(username, key, now);
            }
            MojangProfile profile = MojangProfile.premium(parseMojangName(body, username), id);
            cache.put(key, new CachedEntry(profile, now + cacheTtlSeconds));
            return profile;
        }
        if (status == 204 || status == 404) {
            MojangProfile profile = MojangProfile.notPremium(username);
            cache.put(key, new CachedEntry(profile, now + negativeCacheTtlSeconds));
            return profile;
        }
        if (status == 429) {
            long retryAfter = retryAfterSeconds(response.retryAfter(), now);
            backoffUntilEpochSecond = Math.max(backoffUntilEpochSecond, now + retryAfter);
            MojangProfile profile = MojangProfile.unknown(username);
            if (failClosed) {
                cache.put(key, new CachedEntry(profile, now + Math.min(retryAfter, negativeCacheTtlSeconds)));
            }
            return profile;
        }
        return storeUnknown(username, key, now);
    }

    private MojangProfile storeUnknown(String username, String key, long now) {
        MojangProfile profile = MojangProfile.unknown(username);
        if (failClosed) {
            cache.put(key, new CachedEntry(profile, now + negativeCacheTtlSeconds));
        }
        return profile;
    }

    private long ttl(MojangProfile profile) {
        return profile.status() == Status.PREMIUM ? cacheTtlSeconds : negativeCacheTtlSeconds;
    }

    private static long retryAfterSeconds(String value, long now) {
        if (value == null || value.isBlank()) {
            return DEFAULT_RETRY_AFTER_SECONDS;
        }
        String trimmed = value.trim();
        Long seconds = parseSeconds(trimmed);
        if (seconds != null) {
            return Math.max(1L, seconds);
        }
        Long epochSecond = parseHttpDate(trimmed);
        if (epochSecond != null) {
            return Math.max(1L, epochSecond - now);
        }
        return DEFAULT_RETRY_AFTER_SECONDS;
    }

    private static Long parseSeconds(String value) {
        try {
            return Long.parseLong(value);
        } catch (NumberFormatException error) {
            return null;
        }
    }

    private static Long parseHttpDate(String value) {
        try {
            return ZonedDateTime.parse(value, DateTimeFormatter.RFC_1123_DATE_TIME).toEpochSecond();
        } catch (DateTimeParseException error) {
            return null;
        }
    }

    private static String parseMojangName(String json, String fallback) {
        Matcher matcher = NAME_PATTERN.matcher(json);
        return matcher.find() ? matcher.group(1) : fallback;
    }

    private static Transport defaultTransport(Duration timeout) {
        return httpTransport(HttpClient.newBuilder().connectTimeout(timeout).build());
    }

    private static Transport httpTransport(HttpClient client) {
        return (url, requestTimeout) -> {
            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(url))
                    .timeout(requestTimeout)
                    .header("User-Agent", "ZellysNexus-Auth")
                    .GET()
                    .build();
            return client.sendAsync(request, HttpResponse.BodyHandlers.ofString())
                    .thenApply(response -> new Response(
                            response.statusCode(),
                            response.body(),
                            response.headers().firstValue("Retry-After").orElse(null)
                    ));
        };
    }
}
