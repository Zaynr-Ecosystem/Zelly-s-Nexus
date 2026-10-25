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
package dev.zellys.nexus.command;

import io.papermc.paper.command.brigadier.CommandSourceStack;
import java.util.Arrays;
import java.util.Collection;
import java.util.List;
import java.util.Locale;
import org.bukkit.Bukkit;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

public interface SubcommandHandler {

    void execute(CommandSourceStack source, String[] args);

    default Collection<String> suggest(CommandSourceStack source, String[] args) {
        return List.of();
    }

    default String permission() {
        return null;
    }

    default boolean allowConsole() {
        return true;
    }

    default boolean canUse(CommandSender sender) {
        String permission = permission();
        return permission == null || permission.isBlank() || sender.hasPermission(permission);
    }

    default boolean openBeforeLogin() {
        return false;
    }

    static SubcommandHandler forward(SubcommandHandler target, String permission, String... prefix) {
        return new SubcommandHandler() {
            @Override
            public void execute(CommandSourceStack source, String[] args) {
                target.execute(source, prepend(prefix, args));
            }

            @Override
            public Collection<String> suggest(CommandSourceStack source, String[] args) {
                return target.suggest(source, prepend(prefix, args));
            }

            @Override
            public String permission() {
                return permission != null ? permission : target.permission();
            }

            @Override
            public boolean allowConsole() {
                return target.allowConsole();
            }

            @Override
            public boolean canUse(CommandSender sender) {
                return permission != null ? sender.hasPermission(permission) : target.canUse(sender);
            }

            @Override
            public boolean openBeforeLogin() {
                return target.openBeforeLogin();
            }
        };
    }

    static Collection<String> matching(Collection<String> options, String[] args, int index) {
        if (args == null || args.length != index + 1) {
            return List.of();
        }
        String prefix = args[index].toLowerCase(Locale.ROOT);
        return options.stream().filter(o -> o.toLowerCase(Locale.ROOT).startsWith(prefix)).sorted().toList();
    }

    static Collection<String> players(String[] args, int index) {
        if (Bukkit.getServer() == null) {
            return List.of();
        }
        return matching(Bukkit.getOnlinePlayers().stream().map(Player::getName).toList(), args, index);
    }

    private static String[] prepend(String[] prefix, String[] args) {
        String[] joined = Arrays.copyOf(prefix, prefix.length + args.length);
        System.arraycopy(args, 0, joined, prefix.length, args.length);
        return joined;
    }
}
