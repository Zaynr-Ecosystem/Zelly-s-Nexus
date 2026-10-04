/*
 * Copyright (c) 2026 Zar
 *
 * This file is part of Zelly's Nexus <https://github.com/VictorGugug/Zelly-s-Nexus>.
 *
 * Zelly's Nexus is licensed under the PolyForm Noncommercial License 1.0.0,
 * plus this project's additional terms. Both are included in full in the
 * LICENSE file at the root of this repository.
 */
package dev.zellys.nexus.auth;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class MojangResolver {
    private static final String MOJANG_API_URL = "https://api.mojang.com/users/profiles/minecraft/";
    private static final Duration TIMEOUT = Duration.ofSeconds(4);
    private static final long CACHE_TTL_SECONDS = 3600L;
    private static final Pattern UUID_PATTERN = Pattern.compile("\"id\"\\s*:\\s*\"([0-9a-fA-F]{32})\"");
    private static final Pattern NAME_PATTERN = Pattern.compile("\"name\"\\s*:\\s*\"([^\"]+)\"");

    public record MojangProfile(String name, UUID id, boolean premium) {
        public static MojangProfile notPremium(String name) {
            return new MojangProfile(name, null, false);
        }

        public static MojangProfile premium(String name, UUID id) {
            return new MojangProfile(name, id, true);
        }
    }

    private record CachedEntry(MojangProfile profile, long expiry) {
    }

    private final HttpClient client;
    private final Duration timeout;
    private final long cacheTtlSeconds;
    private final Map<String, CachedEntry> cache = new ConcurrentHashMap<>();

    public MojangResolver() {
        this(TIMEOUT, CACHE_TTL_SECONDS);
    }

    public MojangResolver(Duration timeout, long cacheTtlSeconds) {
        this(HttpClient.newBuilder().connectTimeout(timeout).build(), timeout, cacheTtlSeconds);
    }

    public MojangResolver(HttpClient client) {
        this(client, TIMEOUT, CACHE_TTL_SECONDS);
    }

    public MojangResolver(HttpClient client, Duration timeout, long cacheTtlSeconds) {
        this.client = client;
        this.timeout = timeout;
        this.cacheTtlSeconds = cacheTtlSeconds;
    }

    public CompletableFuture<MojangProfile> resolve(String username) {
        if (username == null || username.isBlank()) {
            return CompletableFuture.completedFuture(MojangProfile.notPremium(username));
        }
        String key = username.toLowerCase();
        long now = Instant.now().getEpochSecond();
        CachedEntry cached = cache.get(key);
        if (cached != null && cached.expiry > now) {
            return CompletableFuture.completedFuture(cached.profile);
        }

        try {
            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(MOJANG_API_URL + username))
                    .timeout(timeout)
                    .header("User-Agent", "ZellysNexus-Auth")
                    .GET()
                    .build();

            return client.sendAsync(request, HttpResponse.BodyHandlers.ofString())
                    .thenApply(response -> {
                        MojangProfile profile;
                        if (response.statusCode() == 200 && response.body() != null && !response.body().isBlank()) {
                            UUID id = parseMojangUuid(response.body());
                            String name = parseMojangName(response.body(), username);
                            profile = id != null ? MojangProfile.premium(name, id) : MojangProfile.notPremium(username);
                        } else {
                            profile = MojangProfile.notPremium(username);
                        }
                        cache.put(key, new CachedEntry(profile, now + cacheTtlSeconds));
                        return profile;
                    })
                    .exceptionally(ex -> MojangProfile.notPremium(username));
        } catch (Exception e) {
            return CompletableFuture.completedFuture(MojangProfile.notPremium(username));
        }
    }

    public MojangProfile getCached(String username) {
        if (username == null) {
            return null;
        }
        CachedEntry entry = cache.get(username.toLowerCase());
        return (entry != null && entry.expiry > Instant.now().getEpochSecond()) ? entry.profile : null;
    }

    public void putCache(String username, MojangProfile profile) {
        if (username != null && profile != null) {
            cache.put(username.toLowerCase(), new CachedEntry(profile, Instant.now().getEpochSecond() + cacheTtlSeconds));
        }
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

    private static String parseMojangName(String json, String fallback) {
        Matcher matcher = NAME_PATTERN.matcher(json);
        return matcher.find() ? matcher.group(1) : fallback;
    }
}
