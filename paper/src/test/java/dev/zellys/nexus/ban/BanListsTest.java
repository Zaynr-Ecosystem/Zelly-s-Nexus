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
package dev.zellys.nexus.ban;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

import com.destroystokyo.paper.profile.PlayerProfile;
import java.lang.reflect.Proxy;
import java.net.InetAddress;
import java.util.UUID;
import org.bukkit.BanEntry;
import org.junit.jupiter.api.Test;

/** The ban lists are addressed by profile and address, never by the deprecated string overloads. */
class BanListsTest {
    @Test
    void ipLiteralsParseWithoutAnyLookup() {
        assertEquals("127.0.0.1", BanLists.address("127.0.0.1").getHostAddress());
        assertNotNull(BanLists.address("::1"));
    }

    @Test
    void namesAndHostnamesAreNotAddresses() {
        assertNull(BanLists.address("Griefer"));
        assertNull(BanLists.address("example.com"));
        assertNull(BanLists.address(null));
    }

    @Test
    void entryTargetsReadAsNameOrAddress() throws Exception {
        assertEquals("Griefer", BanLists.targetText(entryFor(profile("Griefer"))));
        assertEquals("10.1.2.3", BanLists.targetText(entryFor(InetAddress.getByName("10.1.2.3"))));
    }

    @Test
    void unnamedProfileFallsBackToItsUuid() {
        UUID id = UUID.randomUUID();
        PlayerProfile unnamed = (PlayerProfile) Proxy.newProxyInstance(getClass().getClassLoader(), new Class<?>[] {PlayerProfile.class},
            (proxy, method, args) -> "getId".equals(method.getName()) ? id : null);
        assertEquals(id.toString(), BanLists.targetText(entryFor(unnamed)));
    }

    private static PlayerProfile profile(String name) {
        return (PlayerProfile) Proxy.newProxyInstance(BanListsTest.class.getClassLoader(), new Class<?>[] {PlayerProfile.class},
            (proxy, method, args) -> "getName".equals(method.getName()) ? name : null);
    }

    private static BanEntry<?> entryFor(Object target) {
        return (BanEntry<?>) Proxy.newProxyInstance(BanListsTest.class.getClassLoader(), new Class<?>[] {BanEntry.class},
            (proxy, method, args) -> "getBanTarget".equals(method.getName()) ? target : null);
    }
}
