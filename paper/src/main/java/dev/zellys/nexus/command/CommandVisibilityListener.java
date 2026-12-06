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
package dev.zellys.nexus.command;

import dev.zellys.nexus.ZellysNexus;
import dev.zellys.nexus.common.translation.TranslationKey;
import dev.zellys.nexus.integration.ClientModBridge;
import dev.zellys.nexus.text.Messages;
import java.util.Locale;
import java.util.Set;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerCommandPreprocessEvent;

/**
 * BlockProt Reloaded model: with {@code use-menus} on a player may type only {@code /zn user}
 * and {@code /zn admin}; with it off those two (and {@code menu}) are blocked and the rest is the CLI.
 * Only typed commands pass here: menu buttons call {@code performCommand}, which does not fire this
 * event, and ClientMod client users send their hub actions as commands, so they are exempt.
 */
public final class CommandVisibilityListener implements Listener {
    /** Allowed with use-menus on besides user/admin: clickable guide links and the dialog availability check. */
    static final Set<String> ALWAYS_ALLOWED = Set.of("guide", "about");
    static final Set<String> MENU_ONLY = Set.of("user", "admin", "menu");

    public enum Verdict { ALLOW, MENUS_ONLY, CLI_ONLY }

    private final ZellysNexus plugin;

    public CommandVisibilityListener(ZellysNexus plugin) {
        this.plugin = plugin;
    }

    /** Pure decision so it can be unit-tested. */
    public static Verdict decide(boolean menusOn, String message) {
        if (message == null) {
            return Verdict.ALLOW;
        }
        String[] parts = message.trim().replaceFirst("^/", "").toLowerCase(Locale.ROOT).split("\\s+");
        String label = parts[0].startsWith("zellysnexus:") ? parts[0].substring("zellysnexus:".length()) : parts[0];
        if (!label.equals("zn")) {
            return Verdict.ALLOW;
        }
        String sub = parts.length > 1 ? parts[1] : "";
        if (menusOn) {
            boolean ok = sub.isEmpty() || sub.equals("user") || sub.equals("admin") || ALWAYS_ALLOWED.contains(sub);
            return ok ? Verdict.ALLOW : Verdict.MENUS_ONLY;
        }
        return MENU_ONLY.contains(sub) ? Verdict.CLI_ONLY : Verdict.ALLOW;
    }

    static boolean adminVerb(String message) {
        String[] parts = message.trim().toLowerCase(Locale.ROOT).split("\\s+");
        return parts.length > 1 && ZnRootCommand.ADMIN_VERBS.contains(parts[1]);
    }

    @EventHandler(priority = EventPriority.LOWEST, ignoreCancelled = true)
    public void onCommand(PlayerCommandPreprocessEvent event) {
        if (ClientModBridge.isClientModUser(event.getPlayer())) {
            return;
        }
        Verdict verdict = decide(ZnRootCommand.useMenus(plugin), event.getMessage());
        if (verdict == Verdict.ALLOW
                || adminVerb(event.getMessage()) && !event.getPlayer().hasPermission("zn.admin")) {
            // The command itself answers a player without the permission: it says which one is missing.
            return;
        }
        event.setCancelled(true);
        Messages.send(event.getPlayer(), plugin.translator(),
                verdict == Verdict.MENUS_ONLY ? TranslationKey.CMD_USE_MENUS_ONLY : TranslationKey.CMD_CLI_ONLY);
    }
}
