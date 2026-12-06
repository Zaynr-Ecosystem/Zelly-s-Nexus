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
package dev.zellys.nexus.config;

import java.io.File;
import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Function;
import net.kyori.adventure.bossbar.BossBar;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;
import dev.zellys.nexus.config.NexusConfig.*;
import static dev.zellys.nexus.config.ConfigReads.*;

/** Reads the chat, clans, item-edit, tab, inventory and join sections of the Nexus config. */
final class CommunityConfigSections {
    private CommunityConfigSections() {
    }

    static ChatSettings chat(File dataFolder, FileConfiguration rootConfig) {
        ConfigurationSection chatSec = resolveModuleSection(dataFolder, rootConfig, "chat");
        boolean chatEnabled = chatSec == null || chatSec.getBoolean("enabled", true);
        String defaultChannel = chatSec != null ? chatSec.getString("channels.default-channel", "global") : "global";
        int chatRad = Math.max(1, getInt(chatSec, rootConfig, "chat", "channels.local-radius", getInt(chatSec, rootConfig, "chat", "local-radius", 100)));
        String shoutPrefix = chatSec != null ? chatSec.getString("channels.shout-prefix", "!") : "!";
        String shoutPermission = chatSec != null ? chatSec.getString("channels.shout-permission", "zn.chat.shout") : "zn.chat.shout";

        String defaultLocalFormat = chatSec != null ? chatSec.getString("formatting.local-format", "<channel><tag><prefix><player><suffix><gray>: <white><message>") : "<channel><tag><prefix><player><suffix><gray>: <white><message>";
        String defaultGlobalFormat = chatSec != null ? chatSec.getString("formatting.global-format", "<channel><tag><prefix><player><suffix><gray>: <white><message>") : "<channel><tag><prefix><player><suffix><gray>: <white><message>";
        List<String> defaultHover = chatSec != null && chatSec.contains("formatting.player-hover")
                ? chatSec.getStringList("formatting.player-hover")
                : List.of("<gold><bold><player></bold></gold>", "<gray>Rank: <yellow><group></yellow>", "<gray>Ping: <green><ping>ms</green>", "", "<yellow>Click to send a private message.");
        String defaultClickAction = chatSec != null ? chatSec.getString("formatting.player-click.action", "SUGGEST_COMMAND") : "SUGGEST_COMMAND";
        String defaultClickValue = chatSec != null ? chatSec.getString("formatting.player-click.value", "/msg <player> ") : "/msg <player> ";

        Map<String, ChatGroupFormat> groups = new HashMap<>();
        if (chatSec != null && chatSec.isConfigurationSection("formatting.groups")) {
            ConfigurationSection groupsSec = chatSec.getConfigurationSection("formatting.groups");
            for (String gKey : groupsSec.getKeys(false)) {
                ConfigurationSection gSec = groupsSec.getConfigurationSection(gKey);
                if (gSec != null) {
                    int prio = gSec.getInt("priority", 0);
                    String perm = gSec.getString("permission", "zn.chat.group." + gKey);
                    String lFmt = gSec.getString("local-format", defaultLocalFormat);
                    String gFmt = gSec.getString("global-format", defaultGlobalFormat);
                    List<String> hvr = gSec.contains("player-hover") ? gSec.getStringList("player-hover") : defaultHover;
                    String cAct = gSec.getString("player-click.action", defaultClickAction);
                    String cVal = gSec.getString("player-click.value", defaultClickValue);
                    groups.put(gKey.toLowerCase(Locale.ROOT), new ChatGroupFormat(prio, perm, lFmt, gFmt, hvr, cAct, cVal));
                }
            }
        }

        boolean itemPlaceholder = chatSec == null || chatSec.getBoolean("placeholders.item.enabled", true);
        boolean invPlaceholder = chatSec == null || chatSec.getBoolean("placeholders.inventory.enabled", true);
        String invFormat = chatSec != null ? chatSec.getString("placeholders.inventory.format", "<gold>[Inventory]</gold>") : "<gold>[Inventory]</gold>";
        String invHover = chatSec != null ? chatSec.getString("placeholders.inventory.hover", "<yellow>Click to inspect inventory</yellow>") : "<yellow>Click to inspect inventory</yellow>";
        String invCmd = chatSec != null ? chatSec.getString("placeholders.inventory.command", "/zn inventory see <player>") : "/zn inventory see <player>";

        boolean enderPlaceholder = chatSec == null || chatSec.getBoolean("placeholders.enderchest.enabled", true);
        String enderFormat = chatSec != null ? chatSec.getString("placeholders.enderchest.format", "<light_purple>[EnderChest]</light_purple>") : "<light_purple>[EnderChest]</light_purple>";
        String enderHover = chatSec != null ? chatSec.getString("placeholders.enderchest.hover", "<yellow>Click to inspect ender chest</yellow>") : "<yellow>Click to inspect ender chest</yellow>";
        String enderCmd = chatSec != null ? chatSec.getString("placeholders.enderchest.command", "/zn inventory endersee <player>") : "/zn inventory endersee <player>";

        ChatPlaceholderSettings placeholders = new ChatPlaceholderSettings(
                itemPlaceholder, invPlaceholder, invFormat, invHover, invCmd,
                enderPlaceholder, enderFormat, enderHover, enderCmd
        );

        boolean mentionsEnabled = chatSec == null || chatSec.getBoolean("mentions.enabled", true);
        String mentionsFormat = chatSec != null ? chatSec.getString("mentions.format", "<yellow><bold>@<target></bold></yellow>") : "<yellow><bold>@<target></bold></yellow>";
        boolean mentionsSound = chatSec == null || chatSec.getBoolean("mentions.sound.enabled", true);
        String mentionsSoundType = chatSec != null ? chatSec.getString("mentions.sound.type", "block.note_block.bell") : "block.note_block.bell";
        float mentionsVolume = chatSec != null ? (float) chatSec.getDouble("mentions.sound.volume", 1.0) : 1.0f;
        float mentionsPitch = chatSec != null ? (float) chatSec.getDouble("mentions.sound.pitch", 1.5) : 1.5f;
        boolean mentionsActionbar = chatSec == null || chatSec.getBoolean("mentions.actionbar.enabled", true);
        String mentionsActionbarMsg = chatSec != null ? chatSec.getString("mentions.actionbar.message", "<yellow><bold><player></bold> mentioned you in chat!</yellow>") : "<yellow><bold><player></bold> mentioned you in chat!</yellow>";

        ChatMentionsSettings mentions = new ChatMentionsSettings(
                mentionsEnabled, mentionsFormat, mentionsSound, mentionsSoundType, mentionsVolume, mentionsPitch,
                mentionsActionbar, mentionsActionbarMsg
        );

        double cooldown = chatSec != null ? chatSec.getDouble("moderation.cooldown-seconds", 1.5) : 1.5;
        String cooldownBypass = chatSec != null ? chatSec.getString("moderation.cooldown-bypass-permission", "zn.chat.bypass.cooldown") : "zn.chat.bypass.cooldown";
        boolean antiDup = chatSec == null || chatSec.getBoolean("moderation.anti-duplicate.enabled", true);
        boolean antiCaps = chatSec == null || chatSec.getBoolean("moderation.anti-caps.enabled", true);
        int capsMinLen = chatSec != null ? chatSec.getInt("moderation.anti-caps.min-message-length", 6) : 6;
        int capsMaxPct = chatSec != null ? chatSec.getInt("moderation.anti-caps.max-caps-percent", 60) : 60;
        boolean swearEnabled = chatSec != null && chatSec.getBoolean("moderation.swear-filter.enabled", false);
        boolean swearBlock = chatSec != null && chatSec.getBoolean("moderation.swear-filter.block-message", false);
        String swearReplacement = chatSec != null ? chatSec.getString("moderation.swear-filter.censor-replacement", "****") : "****";
        List<String> swearWords = chatSec != null ? chatSec.getStringList("moderation.swear-filter.blocked-words") : Collections.emptyList();

        ChatModerationSettings moderation = new ChatModerationSettings(
                cooldown, cooldownBypass, antiDup, antiCaps, capsMinLen, capsMaxPct,
                swearEnabled, swearBlock, swearReplacement, swearWords
        );

        boolean announceEnabled = chatSec != null && chatSec.getBoolean("announcements.enabled", false);
        int announceInterval = chatSec != null ? chatSec.getInt("announcements.interval-seconds", 180) : 180;
        String announcePrefix = chatSec != null ? chatSec.getString("announcements.prefix", "<gold><bold>Nexus</bold></gold> <dark_gray>»</dark_gray> ") : "<gold><bold>Nexus</bold></gold> <dark_gray>»</dark_gray> ";
        List<String> announceMessages = chatSec != null ? chatSec.getStringList("announcements.messages") : Collections.emptyList();

        ChatAnnouncementsSettings announcements = new ChatAnnouncementsSettings(
                announceEnabled, Math.max(10, announceInterval), announcePrefix, announceMessages
        );

        boolean deathShowCoords = getBoolean(chatSec, rootConfig, "chat", "death.show-coordinates", false);

        ChatSettings chat = new ChatSettings(
                chatEnabled, defaultChannel, chatRad, shoutPrefix, shoutPermission,
                defaultLocalFormat, defaultGlobalFormat, defaultHover, defaultClickAction, defaultClickValue,
                groups, placeholders, mentions, moderation, announcements, deathShowCoords
        );
        return chat;
    }

    static ClanSettings clans(File dataFolder, FileConfiguration rootConfig) {
        ConfigurationSection clansSec = resolveModuleSection(dataFolder, rootConfig, "clans");
        long inviteSec = Math.max(1L, getLong(clansSec, rootConfig, "clans", "invite-seconds", 120L));
        int minClanName = Math.max(1, getInt(clansSec, rootConfig, "clans", "naming.min-name-length", 3));
        int maxClanName = Math.max(Math.max(3, minClanName), getInt(clansSec, rootConfig, "clans", "naming.max-name-length", getInt(clansSec, rootConfig, "clans", "max-name-length", ClanSettings.DEFAULT_MAX_NAME_LENGTH)));
        int maxTag = Math.max(0, getInt(clansSec, rootConfig, "clans", "naming.max-tag-length", 0));
        int maxMembers = Math.max(1, getInt(clansSec, rootConfig, "clans", "membership.max-members", 10));
        int creationCost = Math.max(0, getInt(clansSec, rootConfig, "clans", "membership.creation-cost", 0));
        int homeWarmup = Math.max(0, getInt(clansSec, rootConfig, "clans", "gameplay.home-warmup-seconds", 3));
        int maxAllies = Math.max(0, getInt(clansSec, rootConfig, "clans", "gameplay.max-allies", 3));
        int maxRivals = Math.max(0, getInt(clansSec, rootConfig, "clans", "gameplay.max-rivals", 5));
        boolean ffDefault = getBoolean(clansSec, rootConfig, "clans", "gameplay.friendly-fire-default", getBoolean(clansSec, rootConfig, "clans", "friendly-fire-default", false));

        ClanSettings clans = new ClanSettings(
                inviteSec, maxClanName, ffDefault, minClanName, maxTag, maxMembers, creationCost, homeWarmup, maxAllies, maxRivals
        );
        return clans;
    }

    static ItemEditSettings itemedit(File dataFolder, FileConfiguration rootConfig) {
        ConfigurationSection itemeditSec = resolveModuleSection(dataFolder, rootConfig, "itemedit");
        int loreLines = Math.max(1, getInt(itemeditSec, rootConfig, "itemedit", "lore-lines", ItemEditSettings.DEFAULT_LORE_LINES));
        int maxItemName = Math.max(10, getInt(itemeditSec, rootConfig, "itemedit", "limits.max-name-length", 64));
        int maxLoreLen = Math.max(10, getInt(itemeditSec, rootConfig, "itemedit", "limits.max-lore-line-length", 128));
        boolean allowColor = getBoolean(itemeditSec, rootConfig, "itemedit", "formatting.allow-color-codes", true);
        boolean allowMiniMsg = getBoolean(itemeditSec, rootConfig, "itemedit", "formatting.allow-minimessage", false);
        int repairCost = Math.max(0, getInt(itemeditSec, rootConfig, "itemedit", "economy.repair-cost", 0));

        ItemEditSettings itemedit = new ItemEditSettings(
                loreLines, maxItemName, maxLoreLen, allowColor, allowMiniMsg, repairCost
        );
        return itemedit;
    }

    static TabSettings tab(File dataFolder, FileConfiguration rootConfig) {
        ConfigurationSection tabSec = resolveModuleSection(dataFolder, rootConfig, "tab");
        boolean tablistEnabled = getBoolean(tabSec, rootConfig, "tab", "tablist.enabled", true);
        int tabInterval = Math.max(1, getInt(tabSec, rootConfig, "tab", "tablist.update-interval-ticks", 20));
        boolean colorizePing = getBoolean(tabSec, rootConfig, "tab", "tablist.colorize-ping", true);
        List<String> tabHeader = tabSec != null && tabSec.contains("tablist.header")
                ? tabSec.getStringList("tablist.header")
                : List.of("<gold><bold>Zelly's Nexus</bold></gold>", "<gray><players_label> <green><online></green>/<white><max></white></gray>");
        List<String> tabFooter = tabSec != null && tabSec.contains("tablist.footer")
                ? tabSec.getStringList("tablist.footer")
                : List.of("<gray>Ping: <green><ping>ms</green> <dark_gray>| <gray>TPS: <green><tps></green></gray>");

        TabSettings tab = new TabSettings(
                Math.max(1L, getLong(tabSec, rootConfig, "tab", "bossbar.duration-ticks", 200L)),
                getEnum(tabSec, rootConfig, "tab", "bossbar.color", BossBar.Color.BLUE),
                getEnum(tabSec, rootConfig, "tab", "bossbar.overlay", BossBar.Overlay.PROGRESS),
                tablistEnabled,
                tabInterval,
                tabHeader,
                tabFooter,
                colorizePing,
                getBoolean(tabSec, rootConfig, "tab", "tablist.sort-by-group-weight", true),
                tabSec != null ? tabSec.getString("tablist.afk-tag", "<gray>[AFK]</gray>") : "<gray>[AFK]</gray>",
                getBoolean(tabSec, rootConfig, "tab", "tablist.show-suffix", true),
                tabSec != null ? tabSec.getString("tablist.nametag-color-admin", "") : "",
                tabSec != null ? tabSec.getString("tablist.nametag-color-default", "") : ""
        );
        return tab;
    }

    static InventorySettings inventory(File dataFolder, FileConfiguration rootConfig) {
        ConfigurationSection invSec = resolveModuleSection(dataFolder, rootConfig, "inventory");
        boolean saveDeath = getBoolean(invSec, rootConfig, "inventory", "rollback.save-on-death", true);
        boolean saveDisc = getBoolean(invSec, rootConfig, "inventory", "rollback.save-on-disconnect", true);
        int maxSnap = Math.max(1, getInt(invSec, rootConfig, "inventory", "rollback.max-snapshots-per-player", 20));
        int retDays = Math.max(1, getInt(invSec, rootConfig, "inventory", "rollback.retention-days", 7));
        boolean modSee = getBoolean(invSec, rootConfig, "inventory", "inspector.allow-modification", false);

        InventorySettings inventory = new InventorySettings(saveDeath, saveDisc, maxSnap, retDays, modSee, modSee);
        return inventory;
    }

    static JoinSettings join(File dataFolder, FileConfiguration rootConfig) {
        ConfigurationSection joinSec = resolveModuleSection(dataFolder, rootConfig, "join");
        JoinSettings join = parseJoin(joinSec);
        return join;
    }

    static JoinSettings parseJoin(ConfigurationSection sec) {
        int fadeIn = sec != null ? Math.max(0, sec.getInt("title-fade.fade-in", 10)) : 10;
        int stay = sec != null ? Math.max(0, sec.getInt("title-fade.stay", 80)) : 80;
        int fadeOut = sec != null ? Math.max(0, sec.getInt("title-fade.fade-out", 10)) : 10;
        return new JoinSettings(
                parseJoinChannel(sec, "chat", entry -> new JoinGroup(
                        intValue(entry.get("priority"), 0),
                        stringValue(entry.get("permission")),
                        stringList(entry.get("messages")))),
                parseJoinChannel(sec, "title", entry -> new JoinTitle(
                        intValue(entry.get("priority"), 0),
                        stringValue(entry.get("permission")),
                        stringValue(entry.get("title")),
                        stringValue(entry.get("subtitle")),
                        intValue(entry.get("fade-in"), fadeIn),
                        intValue(entry.get("stay"), stay),
                        intValue(entry.get("fade-out"), fadeOut))),
                parseJoinChannel(sec, "actionbar", entry -> new JoinLine(
                        intValue(entry.get("priority"), 0),
                        stringValue(entry.get("permission")),
                        stringValue(entry.get("message")))),
                parseJoinChannel(sec, "sound", entry -> new JoinSound(
                        intValue(entry.get("priority"), 0),
                        stringValue(entry.get("permission")),
                        stringValue(entry.get("sound")),
                        floatValue(entry.get("volume"), 1.0f),
                        floatValue(entry.get("pitch"), 1.0f))),
                fadeIn,
                stay,
                fadeOut,
                parseJoinFormat(sec != null ? sec.getConfigurationSection("chat") : null));
    }

    private static JoinFormat parseJoinFormat(ConfigurationSection chat) {
        JoinFormat d = JoinFormat.DEFAULTS;
        if (chat == null) {
            return d;
        }
        Map<JoinContext, Boolean> events = new EnumMap<>(JoinContext.class);
        for (JoinContext context : JoinContext.values()) {
            events.put(context, chat.getBoolean("events." + context.key(), true));
        }
        return new JoinFormat(
                chat.getBoolean("use-lang-format", d.langFormat()),
                chat.getBoolean("vanilla-passthrough", d.vanillaPassthrough()),
                Map.copyOf(events),
                chat.getString("colors.symbol-first-join", d.symbolFirstJoin()),
                chat.getString("colors.symbol-join", d.symbolJoin()),
                chat.getString("colors.symbol-quit", d.symbolQuit()),
                chat.getString("colors.name", d.name()),
                chat.getString("colors.verb", d.verb()),
                chat.getString("colors.extra", d.extra()));
    }

    private static <T> JoinChannel<T> parseJoinChannel(ConfigurationSection sec, String key, Function<Map<?, ?>, T> mapper) {
        ConfigurationSection channel = sec != null ? sec.getConfigurationSection(key) : null;
        if (channel == null) {
            return new JoinChannel<>(false, Map.of(), Map.of());
        }
        Map<JoinContext, List<T>> publicGroups = new EnumMap<>(JoinContext.class);
        Map<JoinContext, List<T>> privateGroups = new EnumMap<>(JoinContext.class);
        for (JoinContext context : JoinContext.values()) {
            publicGroups.put(context, parseJoinEntries(channel, "public." + context.key(), mapper));
            privateGroups.put(context, parseJoinEntries(channel, "private." + context.key(), mapper));
        }
        return new JoinChannel<>(channel.getBoolean("enabled", true), publicGroups, privateGroups);
    }

    private static <T> List<T> parseJoinEntries(ConfigurationSection channel, String path, Function<Map<?, ?>, T> mapper) {
        List<Map<?, ?>> raw = channel.getMapList(path);
        if (raw.isEmpty()) {
            return List.of();
        }
        List<T> out = new ArrayList<>(raw.size());
        for (Map<?, ?> entry : raw) {
            out.add(mapper.apply(entry));
        }
        return List.copyOf(out);
    }

}
