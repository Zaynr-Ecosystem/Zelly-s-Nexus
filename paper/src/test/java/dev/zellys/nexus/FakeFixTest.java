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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.zellys.nexus.auth.AuthService;
import dev.zellys.nexus.auth.AuthSubcommand;
import dev.zellys.nexus.common.store.YamlStore;
import dev.zellys.nexus.common.translation.Translator;
import dev.zellys.nexus.homes.HomeRecord;
import dev.zellys.nexus.homes.HomesService;
import dev.zellys.nexus.servercontrol.ServerControlService;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import java.lang.reflect.Proxy;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.Server;
import org.bukkit.entity.Player;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class FakeFixTest {

    @Test
    void adminImpliesEveryTierOnlyWhileTiersAreOff() {
        assertTrue(List.of(ZellysNexus.adminChildren(false)).contains("zn.admin.owner"));
        assertTrue(!List.of(ZellysNexus.adminChildren(true)).contains("zn.admin.owner"));
        assertTrue(List.of(ZellysNexus.adminChildren(true)).contains("zn.admin.t1"));
    }

    @Test
    void restartRunsTheConfiguredScript() {
        assertEquals(List.of("cmd", "/c", "start", "\"\"", "start.bat"), ServerControlService.restartCommand("start.bat", true));
        assertEquals(List.of("sh", "./start.sh"), ServerControlService.restartCommand("./start.sh", false));
    }

    @Test
    void onlyPublicHomesCanBeVisited() {
        HomesService homes = new HomesService(null);
        UUID owner = UUID.randomUUID();
        homes.importHomes(owner, List.of(new HomeRecord("base", "world", 1, 2, 3, 0, 0, false),
                new HomeRecord("shop", "world", 4, 5, 6, 0, 0, true)));

        assertEquals(null, homes.publicHome(owner, "base"));
        assertEquals("shop", homes.publicHome(owner, "SHOP").name());
        assertEquals(List.of("shop"), homes.publicHomes(UUID.randomUUID()).stream()
                .filter(e -> e.getKey().equals(owner)).map(e -> e.getValue().name()).toList());
        assertTrue(homes.publicHomes(owner).stream().noneMatch(e -> e.getKey().equals(owner)), "your own homes are not listed");
        homes.forget(java.util.Set.of(owner));
    }

    @Test
    void authAdminActionsSayThatTheTargetIsOffline(@TempDir Path dir) {
        List<String> messages = new ArrayList<>();
        Player admin = (Player) Proxy.newProxyInstance(Player.class.getClassLoader(), new Class<?>[] {Player.class},
                (proxy, method, args) -> {
                    if (method.getName().startsWith("send") && args != null && args[0] instanceof Component c) {
                        messages.add(PlainTextComponentSerializer.plainText().serialize(c));
                    }
                    Class<?> type = method.getReturnType();
                    if (method.getName().equals("getUniqueId")) return new UUID(0, 9);
                    if (method.getName().equals("getName")) return "Admin";
                    if (type == boolean.class) return true;
                    return type.isPrimitive() && type != void.class ? 0 : null;
                });
        Server server = (Server) Proxy.newProxyInstance(Server.class.getClassLoader(), new Class<?>[] {Server.class},
                (proxy, method, args) -> null);
        AuthService service = new AuthService(new YamlStore(dir.resolve("auth.yml")));
        service.register(new UUID(0, 9), dev.zellys.nexus.auth.AuthModule.address(admin), "Str0ng-pass");
        AuthSubcommand command = new AuthSubcommand(() -> new Translator("en"), service, server, null, null);
        dev.zellys.nexus.auth.AdminAccess access = new dev.zellys.nexus.auth.AdminAccess(
                new YamlStore(dir.resolve("admin-access.yml")), null);
        access.setCode("482913");
        command.useAdminAccess(() -> access);
        CommandSourceStack source = (CommandSourceStack) Proxy.newProxyInstance(CommandSourceStack.class.getClassLoader(),
                new Class<?>[] {CommandSourceStack.class}, (proxy, method, args) -> admin);
        dev.zellys.nexus.text.Unthrottled.apply();

        for (String line : List.of("premium Ghost", "passwordonly Ghost", "autodetect Ghost", "getlogs Ghost", "admin forcelogin Ghost 482913")) {
            messages.clear();
            command.execute(source, line.split(" "));
            assertTrue(messages.stream().anyMatch(m -> m.contains("Ghost is offline")), line + " -> " + messages);
        }
    }
}
