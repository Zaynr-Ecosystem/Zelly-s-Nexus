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
package dev.zellys.nexus.integration;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.reflect.Proxy;
import java.util.HashSet;
import java.util.Set;
import org.bukkit.entity.Player;
import org.junit.jupiter.api.Test;

class ClientModChannelTest {
    public interface ConnectionPlayer extends Player {
        Set<String> channels();
    }

    private static Player player(Class<? extends Player> type, Set<String> channels) {
        return (Player) Proxy.newProxyInstance(type.getClassLoader(), new Class<?>[] {type}, (proxy, method, args) -> switch (method.getName()) {
            case "channels" -> channels;
            case "getListeningPluginChannels" -> Set.copyOf(channels);
            default -> null;
        });
    }

    @Test
    void helloAddsTheChannelWhenTheConnectionMissedTheRegistration() {
        Set<String> channels = new HashSet<>();
        assertTrue(ClientModBridge.ensureListening(player(ConnectionPlayer.class, channels)));
        assertEquals(Set.of(ClientModBridge.CHANNEL), channels);
    }

    @Test
    void registeredChannelIsLeftAlone() {
        Set<String> channels = new HashSet<>(Set.of(ClientModBridge.CHANNEL, "other:channel"));
        assertTrue(ClientModBridge.ensureListening(player(ConnectionPlayer.class, channels)));
        assertEquals(2, channels.size());
    }

    @Test
    void serverWithoutConnectionChannelsReportsFailure() {
        assertFalse(ClientModBridge.ensureListening(player(Player.class, new HashSet<>())));
    }
}
