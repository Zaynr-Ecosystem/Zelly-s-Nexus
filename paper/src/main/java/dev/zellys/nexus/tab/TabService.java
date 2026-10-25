/*
 * Copyright (c) 2026 Zar
 *
 * This file is part of Zelly's Nexus <https://github.com/Zaynr-Ecosystem/Zelly-s-Nexus>.
 *
 * Zelly's Nexus is licensed under the PolyForm Noncommercial License 1.0.0,
 * plus this project's additional terms. Both are included in full in the
 * LICENSE file at the root of this repository.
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
    private final NexusConfig.TabSettings settings;

    public TabService(ZellysNexus plugin, String version, NexusConfig.TabSettings settings) {
        this.plugin = plugin;
        this.settings = settings;
        this.version = version;
    }

    public void apply(Player player) {
        Translator translator = plugin.translator();
        player.sendPlayerListHeaderAndFooter(
                Component.text(translator.get(TranslationKey.TAB_HEADER),
                        TextColor.color(DialogPalette.PASTEL_BLUE)),
                Component.text(translator.get(TranslationKey.TAB_FOOTER, version),
                        TextColor.color(DialogPalette.TEXT_GRAY)));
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
            prefixComp = Component.text("[" + clan.name + "] ", NamedTextColor.GOLD).append(rankPrefix);
            nameComp = prefixComp.append(Component.text(player.getName(), nameColor));
        } else {
            prefixComp = rankPrefix;
            nameComp = prefixComp.append(Component.text(player.getName(), isAdmin ? NamedTextColor.RED : NamedTextColor.GRAY));
        }

        player.playerListName(nameComp);
        if (!ThreadRouter.REGIONIZED) {
            Team team = boardTeam(player);
            team.prefix(prefixComp);
            team.color(clan != null ? NamedTextColor.GOLD : (isAdmin ? NamedTextColor.RED : NamedTextColor.GRAY));
            team.addEntry(player.getName());
        }
    }

    public void remove(Player player) {
        player.sendPlayerListHeaderAndFooter(Component.empty(), Component.empty());
        player.playerListName(null);
        Team team = plugin.getServer().getScoreboardManager().getMainScoreboard().getTeam(teamName(player));
        if (team != null) {
            team.unregister();
        }
    }

    public void clear() {
        for (Team team : plugin.getServer().getScoreboardManager().getMainScoreboard().getTeams()) {
            if (team.getName().startsWith("zn")) {
                team.unregister();
            }
        }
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
        if (player != null && player.isOnline()) {
            apply(player);
        }
    }

    public void refreshAll() {
        for (Player player : plugin.getServer().getOnlinePlayers()) {
            apply(player);
        }
    }

    private static String teamName(Player player) {
        return "zn" + player.getUniqueId().toString().replace("-", "").substring(0, 8);
    }
}
