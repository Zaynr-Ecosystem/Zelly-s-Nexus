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
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.zellys.nexus.command.LoginGate;
import dev.zellys.nexus.common.translation.TranslationKey;
import dev.zellys.nexus.common.translation.Translator;
import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.List;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.entity.Player;
import org.junit.jupiter.api.Test;

class AuthLockdownTest {
    private final List<Component> kicks = new ArrayList<>();

    @Test
    void sealedGateBlocksEveryPlayerAndKicksWithTheTranslatedReason() {
        Translator translator = new Translator("es");
        LoginGate gate = new LoginGate();
        gate.install(player -> false, player -> {
        });
        new AuthLockdown(() -> translator).seal(gate);
        Player player = player();
        assertTrue(gate.blocks(player));
        gate.prompt(player);
        assertEquals(1, kicks.size());
        assertTrue(PlainTextComponentSerializer.plainText().serialize(kicks.get(0)).contains(translator.get(TranslationKey.AUTH_UNAVAILABLE)));
    }

    @Test
    void lockdownReasonFollowsTheLiveTranslator() {
        Translator[] current = {new Translator("en")};
        AuthLockdown lockdown = new AuthLockdown(() -> current[0]);
        current[0] = new Translator("es");
        assertTrue(PlainTextComponentSerializer.plainText().serialize(lockdown.message()).contains(current[0].get(TranslationKey.AUTH_UNAVAILABLE)));
    }

    private Player player() {
        return (Player) Proxy.newProxyInstance(Player.class.getClassLoader(), new Class<?>[] {Player.class}, (proxy, method, args) -> {
            switch (method.getName()) {
                case "kick" -> kicks.add((Component) args[0]);
                case "hashCode" -> {
                    return System.identityHashCode(proxy);
                }
                case "equals" -> {
                    return proxy == args[0];
                }
                default -> {
                    return null;
                }
            }
            return null;
        });
    }
}
