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
import dev.zellys.nexus.common.dialog.DialogPalette;
import dev.zellys.nexus.common.translation.TranslationKey;
import dev.zellys.nexus.common.translation.Translator;
import dev.zellys.nexus.config.NexusConfig;
import dev.zellys.nexus.thread.ThreadRouter;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextColor;
import org.bukkit.entity.Player;
import org.bukkit.scoreboard.Team;

public final class TabService {
    private final ZellysNexus plugin;
    private final String version;
    private final java.util.Set<java.util.UUID> disabledPlayers = java.util.concurrent.ConcurrentHashMap.newKeySet();
    private volatile NexusConfig.TabSettings settings;
    private static final java.util.regex.Pattern OWN_TEAM = java.util.regex.Pattern.compile("zn[0-9]{3}.*");

    public TabService(ZellysNexus plugin, String version, NexusConfig.TabSettings settings) {
        this.plugin = plugin;
        this.settings = settings;
        this.version = version;
    }

    private final java.util.Map<java.util.UUID, String> teamByPlayer = new java.util.concurrent.ConcurrentHashMap<>();

    public java.util.Set<java.util.UUID> disabledPlayers() {
        return disabledPlayers;
    }

    public boolean isPlayerDisabled(java.util.UUID playerId) {
        return playerId != null && disabledPlayers.contains(playerId);
    }

    public void update(NexusConfig.TabSettings updated) {
        if (updated != null) {
            this.settings = updated;
            for (Player player : plugin.getServer().getOnlinePlayers()) {
                if (dev.zellys.nexus.auth.AuthModule.isPlayerAuthed(player)) {
                    ThreadRouter.owner(plugin, player, () -> apply(player));
                }
            }
        }
    }

    public void apply(Player player) {
        if (!dev.zellys.nexus.auth.AuthModule.isPlayerAuthed(player)) {
            return;
        }
        if (!settings.tablistEnabled()) {
            player.sendPlayerListHeaderAndFooter(Component.empty(), Component.empty());
            return;
        }

        Translator translator = plugin.translator();
        long authedCount = plugin.getServer().getOnlinePlayers().stream()
                .filter(dev.zellys.nexus.auth.AuthModule::isPlayerAuthed)
                .count();
        String onlineStr = String.valueOf(authedCount);
        String maxStr = String.valueOf(plugin.getServer().getMaxPlayers());
        String pingStr = String.valueOf(player.getPing());
        double[] tpsArr = plugin.getServer().getTPS();
        String tpsStr = tpsArr != null && tpsArr.length > 0
                ? String.format(java.util.Locale.ROOT, "%.1f", Math.min(20.0, tpsArr[0]))
                : "20.0";

        Component headerComp;
        if (settings.headerLines() != null && !settings.headerLines().isEmpty()) {
            Component combined = Component.empty();
            for (int i = 0; i < settings.headerLines().size(); i++) {
                String lineStr = HudPlaceholders.apply(plugin, player,
                        replacePlaceholders(settings.headerLines().get(i), onlineStr, maxStr, pingStr, tpsStr));
                Component line = dev.zellys.nexus.text.TextFormat.parse(lineStr);
                combined = i == 0 ? line : combined.append(Component.newline()).append(line);
            }
            headerComp = combined;
        } else {
            headerComp = Component.text(translator.get(TranslationKey.TAB_HEADER),
                    TextColor.color(DialogPalette.PASTEL_BLUE));
        }

        Component footerComp;
        if (settings.footerLines() != null && !settings.footerLines().isEmpty()) {
            Component combined = Component.empty();
            for (int i = 0; i < settings.footerLines().size(); i++) {
                String lineStr = HudPlaceholders.apply(plugin, player,
                        replacePlaceholders(settings.footerLines().get(i), onlineStr, maxStr, pingStr, tpsStr));
                Component line = dev.zellys.nexus.text.TextFormat.parse(lineStr);
                combined = i == 0 ? line : combined.append(Component.newline()).append(line);
            }
            footerComp = combined;
        } else {
            footerComp = Component.text(translator.get(TranslationKey.TAB_FOOTER, version),
                    TextColor.color(DialogPalette.TEXT_GRAY));
        }

        player.sendPlayerListHeaderAndFooter(headerComp, footerComp);
        dev.zellys.nexus.clans.ClanService.Clan clan = null;
        if (plugin.clans() != null) {
            clan = plugin.clans().clanOf(player.getUniqueId());
        }

        Component nameComp;
        Component prefixComp;
        boolean isAdmin = player.hasPermission("zn.admin");
        NamedTextColor nameColor = isAdmin ? NamedTextColor.RED : NamedTextColor.WHITE;

        String lpPrefix = dev.zellys.nexus.integration.LuckPermsHook.getPrefix(player);
        Component rankPrefix = (lpPrefix != null && !lpPrefix.isBlank())
                ? dev.zellys.nexus.text.TextFormat.parse(lpPrefix.endsWith(" ") ? lpPrefix : lpPrefix + " ")
                : Component.empty();

        if (clan != null && clan.name != null && !clan.name.isBlank()) {
            int maxTag = plugin.clans() != null ? plugin.clans().maxTagLength() : 6;
            String tag = (maxTag > 0 && clan.name.length() > maxTag) ? clan.name.substring(0, maxTag) : clan.name;
            prefixComp = dev.zellys.nexus.clans.ClanColors.tag("tab.tablist.clan-tag-format", tag,
                    dev.zellys.nexus.clans.ClanColors.of(clan)).append(rankPrefix);
            nameComp = prefixComp.append(Component.text(player.getName(), nameColor));
        } else {
            prefixComp = rankPrefix;
            nameComp = prefixComp.append(Component.text(player.getName(), isAdmin ? NamedTextColor.RED : NamedTextColor.GRAY));
        }

        String lpSuffix = settings.showSuffix() ? dev.zellys.nexus.integration.LuckPermsHook.getSuffix(player) : null;
        if (lpSuffix != null && !lpSuffix.isBlank()) {
            nameComp = nameComp.append(dev.zellys.nexus.text.TextFormat.parse(lpSuffix.startsWith(" ") ? lpSuffix : " " + lpSuffix));
        }
        dev.zellys.nexus.toolkit.AfkService afk = dev.zellys.nexus.toolkit.ToolkitModule.afk();
        if (afk != null && afk.isAfk(player.getUniqueId()) && settings.afkTag() != null && !settings.afkTag().isBlank()) {
            nameComp = nameComp.append(Component.space()).append(dev.zellys.nexus.text.TextFormat.parse(settings.afkTag()));
        }

        if (settings.colorizePing()) {
            int ping = player.getPing();
            String band = ping < dev.zellys.nexus.text.Formats.getInt("tab.tablist.ping.good-below") ? "good"
                    : (ping < dev.zellys.nexus.text.Formats.getInt("tab.tablist.ping.ok-below") ? "ok" : "bad");
            net.kyori.adventure.text.format.TextColor pingColor = dev.zellys.nexus.text.Formats.color(
                    "tab.tablist.ping.colors." + band, NamedTextColor.GRAY);
            nameComp = nameComp.append(dev.zellys.nexus.text.Formats.render("tab.tablist.ping-format",
                    net.kyori.adventure.text.minimessage.tag.resolver.Placeholder.unparsed("ping", String.valueOf(ping))).colorIfAbsent(pingColor));
        }

        player.playerListName(nameComp);
        if (!ThreadRouter.REGIONIZED) {
            String current = teamName(player);
            Team team = boardTeam(player);
            String previous = teamByPlayer.put(player.getUniqueId(), current);
            if (previous != null && !previous.equals(current)) {
                Team old = plugin.getServer().getScoreboardManager().getMainScoreboard().getTeam(previous);
                if (old != null) {
                    old.removeEntry(player.getName());
                    if (old.getEntries().isEmpty()) {
                        old.unregister();
                    }
                }
            }
            team.prefix(prefixComp);
            team.color(clan != null ? NamedTextColor.nearestTo(dev.zellys.nexus.clans.ClanColors.of(clan))
                    : nametagColor(isAdmin ? settings.nametagColorAdmin() : settings.nametagColorDefault()));
            team.addEntry(player.getName());
        }
    }

    public void remove(Player player) {
        ThreadRouter.owner(plugin, player, () -> {
            player.sendPlayerListHeaderAndFooter(Component.empty(), Component.empty());
            player.playerListName(null);
            if (!ThreadRouter.REGIONIZED) {
                String tracked = teamByPlayer.remove(player.getUniqueId());
                Team team = plugin.getServer().getScoreboardManager().getMainScoreboard().getTeam(tracked != null ? tracked : teamName(player));
                if (team != null) {
                    team.unregister();
                }
            }
        });
    }

    public void clear() {
        if (!ThreadRouter.REGIONIZED) {
            sweepTeams(plugin.getServer().getScoreboardManager().getMainScoreboard());
            teamByPlayer.clear();
        }
    }

    /** The configured name tag colour, or null (no colour) when the value is empty or not a Minecraft colour name. */
    static NamedTextColor nametagColor(String name) {
        return name == null || name.isBlank() ? null : NamedTextColor.NAMES.value(name.trim().toLowerCase(java.util.Locale.ROOT));
    }

    /** Removes every team this plugin ever created (names are {@code zn} plus three digits plus the player); runs at once, so it also works while the plugin shuts down. */
    public static int sweepTeams(org.bukkit.scoreboard.Scoreboard board) {
        int removed = 0;
        for (Team team : new java.util.ArrayList<>(board.getTeams())) {
            if (OWN_TEAM.matcher(team.getName()).matches()) {
                team.unregister();
                removed++;
            }
        }
        return removed;
    }

    private Team boardTeam(Player player) {
        Team team = plugin.getServer().getScoreboardManager().getMainScoreboard().getTeam(teamName(player));
        if (team == null) {
            team = plugin.getServer().getScoreboardManager().getMainScoreboard()
                    .registerNewTeam(teamName(player));
        }
        return team;
    }

    public void refresh(Player player) {
        if (dev.zellys.nexus.auth.AuthModule.isPlayerAuthed(player)) {
            ThreadRouter.owner(plugin, player, () -> apply(player));
        }
    }

    public void refreshAll() {
        for (Player p : org.bukkit.Bukkit.getOnlinePlayers()) {
            if (dev.zellys.nexus.auth.AuthModule.isPlayerAuthed(p)) {
                ThreadRouter.owner(plugin, p, () -> apply(p));
            }
        }
    }

    public void hideUnauthed(Player unauthed) {
        if (unauthed == null || !dev.zellys.nexus.OnlinePlayers.listed(unauthed)) {
            return;
        }
        for (Player other : plugin.getServer().getOnlinePlayers()) {
            if (other.getUniqueId().equals(unauthed.getUniqueId())) {
                continue;
            }
            ThreadRouter.owner(plugin, other, () -> other.hidePlayer(plugin, unauthed));
            if (!dev.zellys.nexus.auth.AuthModule.isPlayerAuthed(other)) {
                ThreadRouter.owner(plugin, unauthed, () -> unauthed.hidePlayer(plugin, other));
            }
        }
    }

    public void syncVisibilityFor(Player viewer) {
        if (viewer == null || !dev.zellys.nexus.OnlinePlayers.listed(viewer)) {
            return;
        }
        for (Player other : plugin.getServer().getOnlinePlayers()) {
            if (other.getUniqueId().equals(viewer.getUniqueId())) {
                continue;
            }
            boolean otherAuthed = dev.zellys.nexus.auth.AuthModule.isPlayerAuthed(other);
            ThreadRouter.owner(plugin, viewer, () -> {
                if (otherAuthed) {
                    viewer.showPlayer(plugin, other);
                } else {
                    viewer.hidePlayer(plugin, other);
                }
            });
        }
    }

    public void onPlayerLogin(Player player) {
        if (player == null || !dev.zellys.nexus.OnlinePlayers.listed(player)) {
            return;
        }
        for (Player other : plugin.getServer().getOnlinePlayers()) {
            if (other.getUniqueId().equals(player.getUniqueId())) {
                continue;
            }
            if (dev.zellys.nexus.auth.AuthModule.isPlayerAuthed(other)) {
                ThreadRouter.owner(plugin, other, () -> other.showPlayer(plugin, player));
                ThreadRouter.owner(plugin, player, () -> player.showPlayer(plugin, other));
            } else {
                ThreadRouter.owner(plugin, player, () -> player.hidePlayer(plugin, other));
            }
        }
        refreshAll();
    }

    public NexusConfig.TabSettings settings() {
        return settings;
    }

    public void broadcastBossBar(Component title) {
        if (title == null) {
            return;
        }
        net.kyori.adventure.bossbar.BossBar bar = net.kyori.adventure.bossbar.BossBar.bossBar(
                title,
                1.0f,
                settings.bossbarColor(),
                settings.bossbarOverlay()
        );
        long ticks = Math.max(1L, settings.bossbarDurationTicks());
        for (Player p : plugin.getServer().getOnlinePlayers()) {
            ThreadRouter.owner(plugin, p, () -> {
                p.showBossBar(bar);
                ThreadRouter.ownerLater(plugin, p, ticks, () -> p.hideBossBar(bar));
            });
        }
    }

    private String replacePlaceholders(String raw, String online, String max, String ping, String tps) {
        if (raw == null) {
            return "";
        }
        return raw.replace("<players_label>", plugin == null ? "Players online:"
                        : plugin.translator().get(dev.zellys.nexus.common.translation.TranslationKey.TAB_PLAYERS_LABEL))
                .replace("{version}", version)
                .replace("<online>", online)
                .replace("{online}", online)
                .replace("<max>", max)
                .replace("{max}", max)
                .replace("<ping>", ping)
                .replace("{ping}", ping)
                .replace("<tps>", tps)
                .replace("{tps}", tps);
    }

    private String teamName(Player player) {
        int weight = settings.sortByWeight() ? dev.zellys.nexus.integration.LuckPermsHook.getGroupWeight(player) : 0;
        return sortedTeamName(weight, player.getName());
    }

    static String sortedTeamName(int weight, String name) {
        int rank = 999 - Math.max(0, Math.min(999, weight));
        String base = String.format(java.util.Locale.ROOT, "zn%03d%s", rank, name);
        return base.length() > 16 ? base.substring(0, 16) : base;
    }
}
