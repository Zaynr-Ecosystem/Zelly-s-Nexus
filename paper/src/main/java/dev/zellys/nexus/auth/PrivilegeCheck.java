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

import java.util.List;
import java.util.function.BiFunction;
import org.bukkit.OfflinePlayer;
import org.bukkit.Server;
import org.bukkit.command.CommandSender;
import org.bukkit.command.ConsoleCommandSender;
import org.bukkit.command.RemoteConsoleCommandSender;
import org.bukkit.entity.Player;

/**
 * Who counts as the console and who counts as privileged for the admin recovery commands. Only the real console
 * senders skip the access code; every other non-player sender (command blocks, entities) is refused. Operators and
 * holders of the admin nodes are console-only targets whether they are online or not; when a permission plugin is
 * installed and an offline holder cannot be looked up, the target is treated as privileged (fail closed).
 */
final class PrivilegeCheck {
    static final List<String> ADMIN_NODES = List.of("zn.admin", "zn.auth.admin");
    private static final List<String> PERMISSION_PLUGINS =
            List.of("LuckPerms", "PermissionsEx", "GroupManager", "UltraPermissions", "zPermissions", "Vault");

    /** Answers whether an offline player holds a node; null when it cannot be resolved. */
    private final BiFunction<OfflinePlayer, String, Boolean> offlineLookup;
    private final boolean permissionPluginPresent;

    PrivilegeCheck(BiFunction<OfflinePlayer, String, Boolean> offlineLookup, boolean permissionPluginPresent) {
        this.offlineLookup = offlineLookup;
        this.permissionPluginPresent = permissionPluginPresent;
    }

    static PrivilegeCheck of(Server server) {
        boolean present = false;
        if (server != null && server.getPluginManager() != null) {
            for (String name : PERMISSION_PLUGINS) {
                if (server.getPluginManager().getPlugin(name) != null) {
                    present = true;
                    break;
                }
            }
        }
        return new PrivilegeCheck(VaultLookup.of(server), present);
    }

    static boolean isConsole(CommandSender sender) {
        return sender instanceof ConsoleCommandSender || sender instanceof RemoteConsoleCommandSender;
    }

    boolean privileged(OfflinePlayer target, Player online) {
        if (target.isOp()) {
            return true;
        }
        if (online != null) {
            return ADMIN_NODES.stream().anyMatch(online::hasPermission);
        }
        for (String node : ADMIN_NODES) {
            Boolean held;
            try {
                held = offlineLookup == null ? null : offlineLookup.apply(target, node);
            } catch (RuntimeException | LinkageError e) {
                held = null;
            }
            if (held == null) {
                if (permissionPluginPresent) {
                    return true;
                }
                continue;
            }
            if (held) {
                return true;
            }
        }
        return false;
    }
}
