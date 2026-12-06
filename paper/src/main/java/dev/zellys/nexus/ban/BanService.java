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
package dev.zellys.nexus.ban;

import dev.zellys.nexus.text.ConsoleLog;
import dev.zellys.nexus.ZellysNexus;
import dev.zellys.nexus.common.translation.TranslationKey;
import dev.zellys.nexus.integration.DiscordRelay;
import dev.zellys.nexus.config.NexusConfig;
import dev.zellys.nexus.screens.ScreenSettings;
import dev.zellys.nexus.text.Messages;
import dev.zellys.nexus.thread.ThreadRouter;
import java.net.InetAddress;
import java.time.Duration;
import java.util.Date;
import net.kyori.adventure.text.Component;
import org.bukkit.BanEntry;
import org.bukkit.Bukkit;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.Nullable;

public final class BanService {
    private final ZellysNexus plugin;
    private volatile NexusConfig.BanSettings settings;
    private final BanAudit audit;
    private final BanScreens screens;

    public BanService(ZellysNexus plugin, NexusConfig.BanSettings settings, BanAudit audit) {
        this.plugin = plugin;
        this.settings = settings;
        this.audit = audit;
        this.screens = plugin != null && plugin.screens() != null
                ? plugin.screens().renderer()
                : new BanScreens(this::translator, ScreenSettings::defaults, () -> this.settings.serverName());
    }

    public void update(NexusConfig.BanSettings updated) {
        if (updated == null) {
            return;
        }
        this.settings = updated;
    }

    public NexusConfig.BanSettings settings() {
        return settings;
    }

    public Duration defaultSuspend() {
        String raw = settings.defaultSuspendDuration();
        return BanDurations.matches(raw) ? BanDurations.parse(raw) : Duration.ofDays(7);
    }

    public void ban(String target, String reason, CommandSender sender) {
        Date created = new Date();
        String staff = sender.getName();
        BanLists.ban(target, reason, null, staff);
        String id = audit.record("ban", target, reason, staff, created, null);
        DiscordRelay.post("bans", TranslationKey.DISCORD_BAN, target, staff, reason);
        if (plugin != null) {
            ConsoleLog.info(plugin, TranslationKey.CONSOLE_BAN_BANNED, staff, target, reason);
        }
        kickIfOnline(target, screens.enabled() ? screens.banPerm(target, staff, reason, created, id) : Component.text(reason));
        Messages.send(sender, translator(), TranslationKey.TOOLKIT_BANNED, target, reason);
    }

    public void banIp(String ipOrPlayer, String reason, CommandSender sender) {
        Date created = new Date();
        String staff = sender.getName();
        String ip = resolveIp(ipOrPlayer);
        BanLists.banIp(ip, reason, null, staff);
        String id = audit.record("banip", ip, reason, staff, created, null);
        DiscordRelay.post("bans", TranslationKey.DISCORD_BANIP, staff);
        if (plugin != null) {
            ConsoleLog.info(plugin, TranslationKey.CONSOLE_BAN_BANNED_IP, staff, ip, reason);
        }
        Player online = online(ipOrPlayer);
        if (online != null) {
            kick(online, screens.enabled() ? screens.banPerm(ipOrPlayer, staff, reason, created, id) : Component.text(reason));
        }
        Messages.send(sender, translator(), TranslationKey.TOOLKIT_IP_BANNED, ip);
    }

    public void tempban(String target, Duration duration, String durationText, String reason, CommandSender sender) {
        Date created = new Date();
        String staff = sender.getName();
        Date expires = new Date(created.getTime() + duration.toMillis());
        BanLists.ban(target, reason, expires, staff);
        String id = audit.record("tempban", target, reason, staff, created, expires);
        DiscordRelay.post("bans", TranslationKey.DISCORD_TEMPBAN, target, durationText, staff, reason);
        if (plugin != null) {
            ConsoleLog.info(plugin, TranslationKey.CONSOLE_BAN_TEMPBANNED, staff, target, durationText, reason);
        }
        kickIfOnline(target, screens.enabled() ? screens.banTemp(target, staff, reason, created, expires, id) : Component.text(reason));
        Messages.send(sender, translator(), TranslationKey.TOOLKIT_TEMP_BANNED, target, durationText, reason);
    }

    public void tempbanIp(String ipOrPlayer, Duration duration, String durationText, String reason, CommandSender sender) {
        Date created = new Date();
        String staff = sender.getName();
        Date expires = new Date(created.getTime() + duration.toMillis());
        String ip = resolveIp(ipOrPlayer);
        BanLists.banIp(ip, reason, expires, staff);
        String id = audit.record("tempbanip", ip, reason, staff, created, expires);
        DiscordRelay.post("bans", TranslationKey.DISCORD_BANIP, staff);
        if (plugin != null) {
            ConsoleLog.info(plugin, TranslationKey.CONSOLE_BAN_TEMPBANNED_IP, staff, ip, durationText, reason);
        }
        Player online = online(ipOrPlayer);
        if (online != null) {
            kick(online, screens.enabled() ? screens.banTemp(ipOrPlayer, staff, reason, created, expires, id) : Component.text(reason));
        }
        Messages.send(sender, translator(), TranslationKey.TOOLKIT_IP_TEMP_BANNED, ip, durationText);
    }

    public void unban(String target, CommandSender sender) {
        BanLists.pardon(target);
        audit.record("unban", target, "", sender.getName(), new Date(), null);
        if (plugin != null) {
            ConsoleLog.info(plugin, TranslationKey.CONSOLE_BAN_UNBANNED, sender.getName(), target);
        }
        Messages.send(sender, translator(), TranslationKey.TOOLKIT_UNBANNED, target);
    }

    public void unbanIp(String ip, CommandSender sender) {
        BanLists.pardonIp(ip);
        audit.record("unbanip", ip, "", sender.getName(), new Date(), null);
        if (plugin != null) {
            ConsoleLog.info(plugin, TranslationKey.CONSOLE_BAN_UNBANNED_IP, sender.getName(), ip);
        }
        Messages.send(sender, translator(), TranslationKey.TOOLKIT_IP_UNBANNED, ip);
    }

    public void suspend(String target, Duration duration, String durationText, String reason, CommandSender sender) {
        Date created = new Date();
        String staff = sender.getName();
        Date expires = duration != null ? new Date(created.getTime() + duration.toMillis()) : null;
        BanLists.ban(target, reason, expires, staff);
        String id = audit.record("suspend", target, reason, staff, created, expires);
        DiscordRelay.post("bans", TranslationKey.DISCORD_SUSPEND, target, durationText, staff, reason);
        if (plugin != null) {
            ConsoleLog.info(plugin, TranslationKey.CONSOLE_BAN_SUSPENDED, staff, target, durationText, reason);
        }
        kickIfOnline(target, screens.enabled() ? screens.suspend(target, staff, reason, created, expires, id) : Component.text(reason));
        Messages.send(sender, translator(), TranslationKey.TOOLKIT_SUSPENDED, target, durationText, reason);
    }

    public void unsuspend(String target, CommandSender sender) {
        BanLists.pardon(target);
        audit.record("unsuspend", target, "", sender.getName(), new Date(), null);
        if (plugin != null) {
            ConsoleLog.info(plugin, TranslationKey.CONSOLE_BAN_UNSUSPENDED, sender.getName(), target);
        }
        Messages.send(sender, translator(), TranslationKey.TOOLKIT_UNSUSPENDED, target);
    }

    public void kick(Player target, String reason, CommandSender sender) {
        DiscordRelay.post("kicks", TranslationKey.DISCORD_KICK, target.getName(), reason);
        kick(target, screens.enabled() ? screens.kick(target.getName(), sender.getName(), reason) : Component.text(reason));
        Messages.send(sender, translator(), TranslationKey.TOOLKIT_KICKED, target.getName(), reason);
    }

    public java.util.Map<String, String> activeBans() {
        java.util.Map<String, String> active = new java.util.LinkedHashMap<>();
        long nowMs = System.currentTimeMillis();
        for (java.util.Map<String, Object> rec : audit.records()) {
            String kind = String.valueOf(rec.getOrDefault("kind", ""));
            String target = String.valueOf(rec.getOrDefault("target", ""));
            if (target.isEmpty()) {
                continue;
            }
            if ("unban".equalsIgnoreCase(kind) || "unbanip".equalsIgnoreCase(kind) || "unsuspend".equalsIgnoreCase(kind)) {
                active.remove(target);
                continue;
            }
            Object expObj = rec.get("expires-at");
            if (expObj instanceof Number expNum && expNum.longValue() <= nowMs) {
                active.remove(target);
                continue;
            }
            String reason = String.valueOf(rec.getOrDefault("reason", ""));
            String staff = String.valueOf(rec.getOrDefault("staff", ""));
            String id = String.valueOf(rec.getOrDefault("ban-id", ""));
            // The id is what a player quotes in an appeal, so staff must be able to find it here.
            active.put(target, reason + (staff.isEmpty() ? "" : " (" + staff + ")") + (id.isEmpty() ? "" : " #" + id));
        }
        Date now = new Date(nowMs);
        addActive(active, BanLists.names() != null ? BanLists.names().getEntries() : java.util.Set.<BanEntry<?>>of(), now);
        addActive(active, BanLists.ips() != null ? BanLists.ips().getEntries() : java.util.Set.<BanEntry<?>>of(), now);
        return active;
    }

    private static void addActive(java.util.Map<String, String> active, java.util.Collection<? extends BanEntry<?>> entries, Date now) {
        for (BanEntry<?> entry : entries) {
            if (active(entry, now)) {
                String reason = entry.getReason() != null ? entry.getReason() : "";
                String staff = entry.getSource() != null ? entry.getSource() : "";
                active.putIfAbsent(BanLists.targetText(entry), reason + (staff.isEmpty() ? "" : " (" + staff + ")"));
            }
        }
    }

    /** Names of the players on the server ban list, for tab completion. */
    public java.util.List<String> bannedNames() {
        var list = BanLists.names();
        return list == null ? java.util.List.of() : list.getEntries().stream().<String>map(BanLists::targetText).toList();
    }

    public void listBans(CommandSender sender) {
        java.util.Map<String, String> active = activeBans();
        if (active.isEmpty()) {
            Messages.send(sender, translator(), TranslationKey.BAN_LIST_EMPTY);
            return;
        }
        Messages.send(sender, translator(), TranslationKey.BAN_LIST_HEADER, active.size());
        for (java.util.Map.Entry<String, String> entry : active.entrySet()) {
            Messages.send(sender, translator(), TranslationKey.BAN_LIST_ENTRY, entry.getKey(), entry.getValue());
        }
    }

    public @Nullable Component loginScreen(java.util.UUID id, String name, InetAddress address) {
        if (!screens.enabled()) {
            return null;
        }
        Date now = new Date();
        BanEntry<?> byName = BanLists.entryFor(id, name);
        if (active(byName, now)) {
            return screenFor(name, byName);
        }
        BanEntry<?> byIp = address != null ? BanLists.entryFor(address) : null;
        return active(byIp, now) ? screenFor(name, byIp) : null;
    }

    private dev.zellys.nexus.common.translation.Translator translator() {
        return plugin != null && plugin.translator() != null
                ? plugin.translator()
                : new dev.zellys.nexus.common.translation.Translator("en");
    }

    private Component screenFor(String user, BanEntry<?> entry) {
        Date created = entry.getCreated();
        Date expires = entry.getExpiration();
        String staff = entry.getSource() != null ? entry.getSource() : "";
        String reason = entry.getReason() != null ? entry.getReason() : "";
        String id = audit.banId(BanLists.targetText(entry));
        if (id.isEmpty()) {
            id = BanAudit.derivedId(BanLists.targetText(entry), created);
        }
        return expires == null
                ? screens.banPerm(user, staff, reason, created, id)
                : screens.banTemp(user, staff, reason, created, expires, id);
    }

    private static boolean active(@Nullable BanEntry<?> entry, Date now) {
        return entry != null && (entry.getExpiration() == null || entry.getExpiration().after(now));
    }

    private String resolveIp(String ipOrPlayer) {
        Player online = online(ipOrPlayer);
        if (online != null && online.getAddress() != null) {
            return online.getAddress().getAddress().getHostAddress();
        }
        return ipOrPlayer;
    }

    private void kickIfOnline(String target, Component message) {
        Player online = online(target);
        if (online != null) {
            kick(online, message);
        }
    }

    private void kick(Player player, Component message) {
        ThreadRouter.owner(plugin, player, () -> player.kick(message));
    }

    private static Player online(String name) {
        return Bukkit.getServer() != null ? Bukkit.getPlayerExact(name) : null;
    }

    public BanAudit audit() {
        return audit;
    }
}
