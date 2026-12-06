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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.net.http.HttpTimeoutException;
import java.time.Duration;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.atomic.AtomicLong;
import org.junit.jupiter.api.Test;

public final class MojangResolverTest {
    private static final String PREMIUM_JSON =
            "{\"id\":\"069a79f444e94726a5bef2a2fce192ac\",\"name\":\"Notch\"}";
    private static final Duration TIMEOUT = Duration.ofSeconds(1);

    @Test
    void premiumProfileIsCachedForPositiveTtl() {
        FakeTransport transport = new FakeTransport();
        transport.respond(new MojangResolver.Response(200, PREMIUM_JSON, null));
        AtomicLong now = new AtomicLong(1000);
        MojangResolver resolver = resolver(transport, now, true);

        MojangResolver.MojangProfile profile = resolver.resolve("Notch").join();
        assertEquals(MojangResolver.Status.PREMIUM, profile.status());
        assertTrue(profile.premium());
        assertEquals(1, transport.calls());

        assertEquals(MojangResolver.Status.PREMIUM, resolver.resolve("notch").join().status());
        assertEquals(1, transport.calls());

        now.addAndGet(3601);
        transport.respond(new MojangResolver.Response(200, PREMIUM_JSON, null));
        assertEquals(MojangResolver.Status.PREMIUM, resolver.resolve("Notch").join().status());
        assertEquals(2, transport.calls());
    }

    @Test
    void notPremiumProfileUsesShorterNegativeTtl() {
        FakeTransport transport = new FakeTransport();
        transport.respond(new MojangResolver.Response(204, "", null));
        AtomicLong now = new AtomicLong(1000);
        MojangResolver resolver = resolver(transport, now, true);

        assertEquals(MojangResolver.Status.NOT_PREMIUM, resolver.resolve("Notch").join().status());
        now.addAndGet(61);
        transport.respond(new MojangResolver.Response(200, PREMIUM_JSON, null));
        assertEquals(MojangResolver.Status.PREMIUM, resolver.resolve("Notch").join().status());
        assertEquals(2, transport.calls());
    }

    @Test
    void timeoutReturnsUnknownAndIsNotPremium() {
        FakeTransport transport = new FakeTransport();
        transport.fail(new HttpTimeoutException("timed out"));
        MojangResolver resolver = resolver(transport, new AtomicLong(1000), true);

        MojangResolver.MojangProfile profile = resolver.resolve("Notch").join();
        assertEquals(MojangResolver.Status.UNKNOWN, profile.status());
        assertFalse(profile.premium());
    }

    @Test
    void malformedResponseReturnsUnknown() {
        FakeTransport transport = new FakeTransport();
        transport.respond(new MojangResolver.Response(200, "{}", null));
        MojangResolver resolver = resolver(transport, new AtomicLong(1000), true);

        assertEquals(MojangResolver.Status.UNKNOWN, resolver.resolve("Notch").join().status());
    }

    @Test
    void retryAfterBackoffSkipsRequestsUntilExpired() {
        FakeTransport transport = new FakeTransport();
        transport.respond(new MojangResolver.Response(429, "", "2"));
        AtomicLong now = new AtomicLong(1000);
        MojangResolver resolver = resolver(transport, now, true);

        assertEquals(MojangResolver.Status.UNKNOWN, resolver.resolve("Notch").join().status());
        assertEquals(MojangResolver.Status.UNKNOWN, resolver.resolve("Notch").join().status());
        assertEquals(1, transport.calls());

        now.addAndGet(3);
        transport.respond(new MojangResolver.Response(200, PREMIUM_JSON, null));
        assertEquals(MojangResolver.Status.PREMIUM, resolver.resolve("Notch").join().status());
        assertEquals(2, transport.calls());
    }

    @Test
    void failClosedFalseDoesNotCacheUnknown() {
        FakeTransport transport = new FakeTransport();
        transport.fail(new HttpTimeoutException("timed out"));
        MojangResolver resolver = resolver(transport, new AtomicLong(1000), false);

        assertEquals(MojangResolver.Status.UNKNOWN, resolver.resolve("Notch").join().status());
        transport.respond(new MojangResolver.Response(200, PREMIUM_JSON, null));
        assertEquals(MojangResolver.Status.PREMIUM, resolver.resolve("Notch").join().status());
        assertEquals(2, transport.calls());
    }

    @Test
    void failClosedFalseDoesNotCacheRetryAfter() {
        FakeTransport transport = new FakeTransport();
        transport.respond(new MojangResolver.Response(429, "", "2"));
        AtomicLong now = new AtomicLong(1000);
        MojangResolver resolver = resolver(transport, now, false);

        assertEquals(MojangResolver.Status.UNKNOWN, resolver.resolve("Notch").join().status());
        assertNull(resolver.getCached("Notch"));
        assertEquals(MojangResolver.Status.UNKNOWN, resolver.resolve("Notch").join().status());
        assertNull(resolver.getCached("Notch"));
        assertEquals(1, transport.calls());
    }

    private static MojangResolver resolver(FakeTransport transport, AtomicLong now, boolean failClosed) {
        return new MojangResolver(transport, TIMEOUT, 3600L, 60L, failClosed, now::get);
    }

    private static final class FakeTransport implements MojangResolver.Transport {
        private final Deque<CompletableFuture<MojangResolver.Response>> responses = new ArrayDeque<>();
        private int calls;

        void respond(MojangResolver.Response response) {
            responses.add(CompletableFuture.completedFuture(response));
        }

        void fail(Throwable error) {
            responses.add(CompletableFuture.failedFuture(error));
        }

        int calls() {
            return calls;
        }

        @Override
        public CompletableFuture<MojangResolver.Response> get(String url, Duration timeout) {
            calls++;
            CompletableFuture<MojangResolver.Response> response = responses.pollFirst();
            return response != null
                    ? response
                    : CompletableFuture.completedFuture(new MojangResolver.Response(204, "", null));
        }
    }
}
