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
package dev.zellys.nexus.integration;

import dev.zellys.nexus.ZellysNexus;
import dev.zellys.nexus.clans.ClanService;
import java.util.UUID;
import me.clip.placeholderapi.expansion.PlaceholderExpansion;
import org.bukkit.OfflinePlayer;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

public final class NexusPlaceholders extends PlaceholderExpansion {
    private final ZellysNexus plugin;

    private NexusPlaceholders(ZellysNexus plugin) {
        this.plugin = plugin;
    }

    public static void register(@NotNull ZellysNexus plugin) {
        new NexusPlaceholders(plugin).register();
    }

    @Override
    public @NotNull String getIdentifier() {
        return "znexus";
    }

    @Override
    public @NotNull String getAuthor() {
        return "Zar";
    }

    @Override
    public @NotNull String getVersion() {
        return plugin.getPluginMeta().getVersion();
    }

    @Override
    public boolean persist() {
        return true;
    }

    @Override
    public @Nullable String onRequest(@Nullable OfflinePlayer player, @NotNull String params) {
        if (player == null) {
            return null;
        }
        UUID id = player.getUniqueId();
        return switch (params) {
            case "homes" -> plugin.homes() == null ? "0" : Integer.toString(plugin.homes().getHomes(id).size());
            case "balance" -> balance(id, true);
            case "balance_raw" -> balance(id, false);
            case "afk" -> Boolean.toString(dev.zellys.nexus.toolkit.ToolkitModule.activeData() != null
                && dev.zellys.nexus.toolkit.ToolkitModule.activeData().afk.contains(id));
            case "homes_max" -> plugin.homes() == null || !(player instanceof Player online) ? "0" : Integer.toString(plugin.homes().getMaxHomes(online));
            case "clan", "clan_rank", "clan_members", "clan_owner" -> clanValue(plugin.clans() == null ? null : plugin.clans().clanOf(id), id, params);
            default -> null;
        };
    }

    private @NotNull String balance(@NotNull UUID id, boolean formatted) {
        dev.zellys.nexus.economy.EconomyService economy = dev.zellys.nexus.economy.EconomyModule.service();
        if (economy == null) {
            return "";
        }
        java.math.BigDecimal value = economy.balance(id);
        return formatted ? economy.format(value, plugin.translator().activeLanguage()) : value.toPlainString();
    }

    public static @NotNull String clanValue(@Nullable ClanService.Clan clan, @NotNull UUID id, @NotNull String params) {
        if (clan == null) {
            return params.equals("clan_members") ? "0" : params.equals("clan_owner") ? "false" : "";
        }
        return switch (params) {
            case "clan" -> clan.name;
            case "clan_members" -> Integer.toString(clan.members.size());
            case "clan_owner" -> Boolean.toString(clan.owner.equals(id.toString()));
            default -> clan.memberRanks.getOrDefault(id.toString(), clan.owner.equals(id.toString()) ? "owner" : "member");
        };
    }
}
