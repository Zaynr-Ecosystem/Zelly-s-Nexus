/*
 * Copyright (c) 2026 Zar
 *
 * This file is part of Zelly's Nexus <https://github.com/Zaynr-Ecosystem/Zelly-s-Nexus>.
 *
 * Zelly's Nexus is licensed under the PolyForm Noncommercial License 1.0.0,
 * plus this project's additional terms. Both are included in full in the
 * LICENSE file at the root of this repository.
 *
 * You may view, study, and modify this file for any noncommercial purpose.
 * You may not use it, or any modified version of it, for commercial purposes,
 * in a closed-source product, or for passive monetization. See LICENSE for
 * the complete terms, including the rules on forks and independent projects.
 */
package dev.zellys.nexus.dialog;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.zellys.nexus.command.LoginGate;
import dev.zellys.nexus.common.translation.TranslationKey;
import dev.zellys.nexus.common.translation.Translator;
import java.lang.reflect.Proxy;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import net.kyori.adventure.text.Component;
import org.bukkit.entity.Player;
import org.junit.jupiter.api.Test;

class DialogNavTest {
    private final Translator translator = new Translator("en");
    private final AtomicInteger closed = new AtomicInteger();

    @Test
    void closeButtonClosesTheDialog() {
        PaperDialogs.Button close = DialogNav.exit(translator, null);
        assertNull(close.tooltip());
        PaperDialogs.press(player(), close, new LoginGate(), null);
        assertEquals(1, closed.get());
    }

    @Test
    void backButtonRunsBackAndClosesWhenItOpensNothing() {
        AtomicBoolean ran = new AtomicBoolean();
        PaperDialogs.Button back = DialogNav.exit(translator, () -> ran.set(true), TranslationKey.DIALOG_AUTH_MENU_TITLE);
        assertNotNull(back.tooltip());
        PaperDialogs.press(player(), back, new LoginGate(), null);
        assertTrue(ran.get());
        assertEquals(1, closed.get());
    }

    @Test
    void actionButtonRunsBeforeTheDialogCloses() {
        AtomicInteger closedDuringAction = new AtomicInteger(-1);
        PaperDialogs.Button action = new PaperDialogs.Button(Component.text("spawn"), view -> closedDuringAction.set(closed.get()));
        PaperDialogs.press(player(), action, new LoginGate(), null);
        assertEquals(0, closedDuringAction.get());
        assertEquals(1, closed.get());
    }

    @Test
    void actionThatOpensAScreenLeavesNoClose() {
        Player player = player();
        PaperDialogs.Button action = new PaperDialogs.Button(Component.text("menu"), view -> PaperDialogs.noteDialogShown(player));
        PaperDialogs.press(player, action, new LoginGate(), null);
        assertEquals(0, closed.get());
    }

    @Test
    void gatedButtonPromptsWithoutClosingOrRunning() {
        LoginGate gate = new LoginGate();
        AtomicBoolean prompted = new AtomicBoolean();
        gate.install(player -> true, player -> prompted.set(true));
        AtomicBoolean ran = new AtomicBoolean();
        PaperDialogs.press(player(), new PaperDialogs.Button(Component.text("home"), view -> ran.set(true)), gate, null);
        assertTrue(prompted.get());
        assertFalse(ran.get());
        assertEquals(0, closed.get());
    }

    private Player player() {
        UUID id = UUID.randomUUID();
        return (Player) Proxy.newProxyInstance(Player.class.getClassLoader(), new Class<?>[] {Player.class}, (proxy, method, args) -> {
            switch (method.getName()) {
                case "closeDialog" -> closed.incrementAndGet();
                case "getUniqueId" -> {
                    return id;
                }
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
