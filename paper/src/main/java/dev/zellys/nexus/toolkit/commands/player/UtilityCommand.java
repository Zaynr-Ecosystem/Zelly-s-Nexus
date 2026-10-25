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
package dev.zellys.nexus.toolkit.commands.player;

import dev.zellys.nexus.common.translation.TranslationKey;
import dev.zellys.nexus.toolkit.ToolkitData;
import dev.zellys.nexus.toolkit.commands.PlayerCommands;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.Damageable;

public final class UtilityCommand {

    private final PlayerCommands domain;
    private final ToolkitData data;

    public UtilityCommand(PlayerCommands domain, ToolkitData data) {
        this.domain = domain;
        this.data = data;
    }

    public void register() {
        domain.register("getpos", this::executeGetpos, (s, a) -> List.of(), false);
        domain.register("seen", this::executeSeen, (s, a) -> domain.playerNames(a, 0), true);
        domain.register("helpop", this::executeHelpop, (s, a) -> List.of(), true);
        domain.register("more", this::executeMore, (s, a) -> List.of(), false);
        domain.register("repair", this::executeRepair, (s, a) -> List.of(), false);
        domain.register("unlimited", this::executeUnlimited, (s, a) -> List.of(), false);
        domain.register("suicide", this::executeSuicide, (s, a) -> List.of(), false);
    }

    public void executeGetpos(CommandSourceStack source, String[] args) {
        Player player = (Player) source.getSender();
        Location l = player.getLocation();
        domain.send(player, TranslationKey.TOOLKIT_GETPOS, player.getName(), l.getBlockX(), l.getBlockY(), l.getBlockZ(), l.getWorld().getName());
    }

    public void executeSeen(CommandSourceStack source, String[] args) {
        CommandSender sender = source.getSender();
        if (args.length < 1) {
            domain.send(sender, TranslationKey.TOOLKIT_USAGE_TARGET, "seen");
            return;
        }
        if (domain.findPlayer(args[0]) != null) {
            domain.send(sender, TranslationKey.TOOLKIT_SEEN, args[0], "0s");
            return;
        }
        Long last = null;
        for (Map.Entry<UUID, Long> entry : data.lastSeen.entrySet()) {
            String name = Bukkit.getServer() != null ? Bukkit.getOfflinePlayer(entry.getKey()).getName() : null;
            if (name != null && name.equalsIgnoreCase(args[0])) {
                last = entry.getValue();
            }
        }
        if (last == null) {
            domain.send(sender, TranslationKey.TOOLKIT_PLAYER_OFFLINE);
            return;
        }
        domain.send(sender, TranslationKey.TOOLKIT_SEEN, args[0], formatElapsed(System.currentTimeMillis() - last));
    }

    private static String formatElapsed(long millis) {
        long seconds = Math.max(0L, millis / 1000);
        long days = seconds / 86400;
        long hours = (seconds % 86400) / 3600;
        long minutes = (seconds % 3600) / 60;
        long secs = seconds % 60;
        if (days > 0) {
            return days + "d " + hours + "h";
        }
        if (hours > 0) {
            return hours + "h " + minutes + "m";
        }
        if (minutes > 0) {
            return minutes + "m " + secs + "s";
        }
        return secs + "s";
    }

    public void executeHelpop(CommandSourceStack source, String[] args) {
        if (args.length < 1) {
            domain.send(source.getSender(), TranslationKey.TOOLKIT_USAGE_TEXT, "helpop");
            return;
        }
        String text = String.join(" ", args);
        for (Player online : domain.onlinePlayers()) {
            if (online.hasPermission("zn.moderation.kick") || online.hasPermission("zn.toolkit.mod") || online.hasPermission("zn.toolkit.admin") || online.hasPermission("zn.admin")) {
                domain.send(online, TranslationKey.TOOLKIT_HELPOP, source.getSender().getName(), text);
            }
        }
    }

    public void executeMore(CommandSourceStack source, String[] args) {
        Player player = (Player) source.getSender();
        ItemStack hand = player.getInventory().getItemInMainHand();
        if (hand.getType() == Material.AIR) {
            return;
        }
        hand.setAmount(hand.getMaxStackSize());
        domain.send(player, TranslationKey.TOOLKIT_MORE);
    }

    public void executeRepair(CommandSourceStack source, String[] args) {
        Player player = (Player) source.getSender();
        ItemStack hand = player.getInventory().getItemInMainHand();
        if (hand.getType() == Material.AIR || !(hand.getItemMeta() instanceof Damageable damageable)) {
            domain.send(player, TranslationKey.TOOLKIT_REPAIR_NOTHING);
            return;
        }
        damageable.setDamage(0);
        hand.setItemMeta(damageable);
        domain.send(player, TranslationKey.TOOLKIT_REPAIRED);
    }

    public void executeUnlimited(CommandSourceStack source, String[] args) {
        Player player = (Player) source.getSender();
        if (data.unlimited.remove(player.getUniqueId())) {
            domain.send(player, TranslationKey.TOOLKIT_UNLIMITED_OFF, "");
        } else {
            data.unlimited.add(player.getUniqueId());
            domain.send(player, TranslationKey.TOOLKIT_UNLIMITED_ON, "");
        }
    }

    public void executeSuicide(CommandSourceStack source, String[] args) {
        Player player = (Player) source.getSender();
        player.setHealth(0.0);
        domain.send(player, TranslationKey.TOOLKIT_SUICIDE);
    }
}
