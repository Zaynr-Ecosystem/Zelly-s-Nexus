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
package dev.zellys.nexus;

import java.lang.reflect.Proxy;
import java.util.UUID;
import org.bukkit.Server;
import org.bukkit.entity.Player;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class OnlinePlayersTest {
    private static Player player(UUID id, Server server) {
        return (Player) Proxy.newProxyInstance(Player.class.getClassLoader(), new Class<?>[] {Player.class}, (proxy, method, args) -> switch (method.getName()) {
            case "getUniqueId" -> id;
            case "getServer" -> server;
            case "equals" -> proxy == args[0];
            case "hashCode" -> id.hashCode();
            default -> null;
        });
    }

    private static Server server(Player[] online) {
        return (Server) Proxy.newProxyInstance(Server.class.getClassLoader(), new Class<?>[] {Server.class}, (proxy, method, args) ->
            "getPlayer".equals(method.getName()) && args[0] instanceof UUID ? online[0] : null);
    }

    @Test
    void onlyPlayersTheServerListsGetAnAccount() {
        Player[] online = new Player[1];
        Server server = server(online);
        Player real = player(UUID.randomUUID(), server);
        Player simulated = player(UUID.randomUUID(), server);
        online[0] = real;
        assertTrue(OnlinePlayers.listed(real));
        assertFalse(OnlinePlayers.listed(simulated));
    }
}
