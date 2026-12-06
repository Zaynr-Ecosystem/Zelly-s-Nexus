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
package dev.zellys.nexus.tab;

import dev.zellys.nexus.ZellysNexus;
import dev.zellys.nexus.economy.EconomyModule;
import dev.zellys.nexus.economy.EconomyService;
import java.util.Locale;
import org.bukkit.entity.Player;

public final class HudPlaceholders {
    private HudPlaceholders() {
    }

    /** Every argument usable in header, footer, sidebar and boss bar lines: the text and what it shows. */
    public static final java.util.Map<String, String> ARGUMENTS = arguments(
            "<player>", "player", "<world>", "world", "<online>", "online", "<max>", "max", "<ping>", "ping",
            "<tps>", "tps", "<balance>", "balance", "<clan>", "clan", "<clan_color>", "clan_color",
            "<players_label>", "players_label", "{version}", "version", "%...%", "placeholderapi");

    private static java.util.Map<String, String> arguments(String... pairs) {
        java.util.Map<String, String> map = new java.util.LinkedHashMap<>();
        for (int i = 0; i < pairs.length; i += 2) {
            map.put(pairs[i], pairs[i + 1]);
        }
        return java.util.Collections.unmodifiableMap(map);
    }

    /** One line per argument, {@code <name> - what it shows}, in the server language. */
    public static java.util.List<String> help(dev.zellys.nexus.common.translation.Translator translator) {
        return ARGUMENTS.entrySet().stream()
                .map(e -> e.getKey() + " - " + translator.getRaw("tab.argument." + e.getValue()))
                .toList();
    }

    public static String apply(ZellysNexus plugin, Player player, String raw) {
        if (raw == null || raw.isEmpty()) {
            return "";
        }
        long online = plugin.getServer().getOnlinePlayers().stream().filter(dev.zellys.nexus.auth.AuthModule::isPlayerAuthed).count();
        double[] tps = plugin.getServer().getTPS();
        String out = raw.replace("<player>", player.getName())
            .replace("<world>", player.getWorld().getName())
            .replace("<online>", Long.toString(online))
            .replace("<max>", Integer.toString(plugin.getServer().getMaxPlayers()))
            .replace("<ping>", Integer.toString(player.getPing()))
            .replace("<tps>", tps != null && tps.length > 0 ? String.format(Locale.ROOT, "%.1f", Math.min(20.0, tps[0])) : "20.0");
        if (out.contains("<balance>")) {
            EconomyService economy = EconomyModule.service();
            out = out.replace("<balance>", economy == null ? "-" : economy.format(economy.balance(player.getUniqueId()), plugin.translator().activeLanguage()));
        }
        if (out.contains("<players_label>")) {
            out = out.replace("<players_label>", plugin.translator().get(dev.zellys.nexus.common.translation.TranslationKey.TAB_PLAYERS_LABEL));
        }
        if (out.contains("<clan>") || out.contains("clan_color>")) {
            dev.zellys.nexus.clans.ClanService.Clan clan = plugin.clans() == null ? null : plugin.clans().clanOf(player.getUniqueId());
            String color = dev.zellys.nexus.clans.ClanColors.of(clan).asHexString();
            out = out.replace("<clan>", clan == null ? "-" : clan.name)
                    .replace("<clan_color>", "<" + color + ">")
                    .replace("</clan_color>", "</" + color + ">");
        }
        if (out.indexOf('%') >= 0 && plugin.getServer().getPluginManager().isPluginEnabled("PlaceholderAPI")) {
            out = me.clip.placeholderapi.PlaceholderAPI.setPlaceholders(player, out);
        }
        return out;
    }
}
