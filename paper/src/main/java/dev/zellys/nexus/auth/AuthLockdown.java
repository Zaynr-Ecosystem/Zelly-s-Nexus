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
package dev.zellys.nexus.auth;

import dev.zellys.nexus.ZellysNexus;
import dev.zellys.nexus.command.LoginGate;
import dev.zellys.nexus.common.translation.TranslationKey;
import dev.zellys.nexus.common.translation.Translator;
import dev.zellys.nexus.text.Messages;
import java.util.function.Supplier;
import net.kyori.adventure.text.Component;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.HandlerList;
import org.bukkit.event.Listener;
import org.bukkit.event.player.AsyncPlayerPreLoginEvent;

final class AuthLockdown implements Listener {
    private final Supplier<Translator> translators;

    AuthLockdown(Supplier<Translator> translators) {
        this.translators = translators;
    }

    static AuthLockdown engage(ZellysNexus plugin, LoginGate gate) {
        AuthLockdown lockdown = new AuthLockdown(plugin::translator);
        lockdown.seal(gate);
        plugin.getServer().getPluginManager().registerEvents(lockdown, plugin);
        return lockdown;
    }

    void seal(LoginGate gate) {
        gate.install(player -> true, player -> player.kick(message()));
    }

    Component message() {
        return Messages.of(translators.get(), TranslationKey.AUTH_UNAVAILABLE);
    }

    void release() {
        HandlerList.unregisterAll(this);
    }

    @EventHandler(priority = EventPriority.LOWEST)
    public void onPreLogin(AsyncPlayerPreLoginEvent event) {
        event.disallow(AsyncPlayerPreLoginEvent.Result.KICK_OTHER, message());
    }
}
