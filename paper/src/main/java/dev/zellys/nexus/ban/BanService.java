/*
 * Copyright (c) 2026 Zar
 *
 * This file is part of Zelly's Nexus <https://github.com/Zaynr-Ecosystem/Zelly-s-Nexus>.
 *
 * Zelly's Nexus is licensed under the PolyForm Noncommercial License 1.0.0,
 * plus this project's additional terms. Both are included in full in the
 * LICENSE file at the root of this repository.
 */
package dev.zellys.nexus.ban;

import dev.zellys.nexus.ZellysNexus;
import dev.zellys.nexus.common.translation.TranslationKey;
import dev.zellys.nexus.config.NexusConfig;
import dev.zellys.nexus.text.Messages;
import dev.zellys.nexus.thread.ThreadRouter;
import java.net.InetAddress;
import java.time.Duration;
import java.time.Instant;
import java.util.Date;
import net.kyori.adventure.text.Component;
import org.bukkit.BanEntry;
import org.bukkit.BanList;
import org.bukkit.Bukkit;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.Nullable;

public final class BanService {
    private final ZellysNexus plugin;
    private final NexusConfig.BanSettings settings;
    private final BanAudit audit;
    private final BanScreens screens;

    public BanService(ZellysNexus plugin, NexusConfig.BanSettings settings, BanAudit audit) {
        this.plugin = plugin;
        this.settings = settings;
        this.audit = audit;
        this.screens = new BanScreens(plugin::translator, settings);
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
        nameList().addBan(target, reason, (Instant) null, staff);
        audit.record("ban", target, reason, staff, created, null);
        plugin.getLogger().info(staff + " banned " + target + ": " + reason);
        kickIfOnline(target, settings.screens() ? screens.banPerm(target, staff, reason, created) : Component.text(reason));
        sender.sendMessage(Messages.of(plugin.translator(), TranslationKey.TOOLKIT_BANNED, target, reason));
    }

    public void banIp(String ipOrPlayer, String reason, CommandSender sender) {
        Date created = new Date();
        String staff = sender.getName();
        String ip = resolveIp(ipOrPlayer);
        ipList().addBan(ip, reason, (Instant) null, staff);
        audit.record("banip", ip, reason, staff, created, null);
        plugin.getLogger().info(staff + " banned IP " + ip + ": " + reason);
        Player online = online(ipOrPlayer);
        if (online != null) {
            kick(online, settings.screens() ? screens.banPerm(ipOrPlayer, staff, reason, created) : Component.text(reason));
        }
        sender.sendMessage(Messages.of(plugin.translator(), TranslationKey.TOOLKIT_IP_BANNED, ip));
    }

    public void tempban(String target, Duration duration, String durationText, String reason, CommandSender sender) {
        Date created = new Date();
        String staff = sender.getName();
        Date expires = new Date(created.getTime() + duration.toMillis());
        nameList().addBan(target, reason, expires.toInstant(), staff);
        audit.record("tempban", target, reason, staff, created, expires);
        plugin.getLogger().info(staff + " temporarily banned " + target + " for " + durationText + ": " + reason);
        kickIfOnline(target, settings.screens() ? screens.banTemp(target, staff, reason, created, expires) : Component.text(reason));
        sender.sendMessage(Messages.of(plugin.translator(), TranslationKey.TOOLKIT_TEMP_BANNED, target, durationText, reason));
    }

    public void tempbanIp(String ipOrPlayer, Duration duration, String durationText, String reason, CommandSender sender) {
        Date created = new Date();
        String staff = sender.getName();
        Date expires = new Date(created.getTime() + duration.toMillis());
        String ip = resolveIp(ipOrPlayer);
        ipList().addBan(ip, reason, expires.toInstant(), staff);
        audit.record("tempbanip", ip, reason, staff, created, expires);
        plugin.getLogger().info(staff + " temporarily banned IP " + ip + " for " + durationText + ": " + reason);
        Player online = online(ipOrPlayer);
        if (online != null) {
            kick(online, settings.screens() ? screens.banTemp(ipOrPlayer, staff, reason, created, expires) : Component.text(reason));
        }
        sender.sendMessage(Messages.of(plugin.translator(), TranslationKey.TOOLKIT_IP_TEMP_BANNED, ip, durationText));
    }

    public void unban(String target, CommandSender sender) {
        nameList().pardon(target);
        audit.record("unban", target, "", sender.getName(), new Date(), null);
        plugin.getLogger().info(sender.getName() + " unbanned " + target);
        sender.sendMessage(Messages.of(plugin.translator(), TranslationKey.TOOLKIT_UNBANNED, target));
    }

    public void unbanIp(String ip, CommandSender sender) {
        ipList().pardon(ip);
        audit.record("unbanip", ip, "", sender.getName(), new Date(), null);
        plugin.getLogger().info(sender.getName() + " unbanned IP " + ip);
        sender.sendMessage(Messages.of(plugin.translator(), TranslationKey.TOOLKIT_IP_UNBANNED, ip));
    }

    public void suspend(String target, Duration duration, String durationText, String reason, CommandSender sender) {
        Date created = new Date();
        String staff = sender.getName();
        Date expires = duration != null ? new Date(created.getTime() + duration.toMillis()) : null;
        nameList().addBan(target, reason, expires != null ? expires.toInstant() : null, staff);
        audit.record("suspend", target, reason, staff, created, expires);
        plugin.getLogger().info(staff + " suspended " + target + " for " + durationText + ": " + reason);
        kickIfOnline(target, settings.screens() ? screens.suspend(target, staff, reason, created, expires) : Component.text(reason));
        sender.sendMessage(Messages.of(plugin.translator(), TranslationKey.TOOLKIT_SUSPENDED, target, durationText, reason));
    }

    public void unsuspend(String target, CommandSender sender) {
        nameList().pardon(target);
        audit.record("unsuspend", target, "", sender.getName(), new Date(), null);
        plugin.getLogger().info(sender.getName() + " unsuspended " + target);
        sender.sendMessage(Messages.of(plugin.translator(), TranslationKey.TOOLKIT_UNSUSPENDED, target));
    }

    public void kick(Player target, String reason, CommandSender sender) {
        kick(target, settings.screens() ? screens.kick(reason) : Component.text(reason));
        sender.sendMessage(Messages.of(plugin.translator(), TranslationKey.TOOLKIT_KICKED, target.getName(), reason));
    }

    public @Nullable Component loginScreen(String name, InetAddress address) {
        if (!settings.screens()) {
            return null;
        }
        Date now = new Date();
        BanEntry byName = nameList().getBanEntry(name);
        if (active(byName, now)) {
            return screenFor(name, byName);
        }
        if (address != null) {
            BanEntry byIp = ipList().getBanEntry(address.getHostAddress());
            if (active(byIp, now)) {
                return screenFor(name, byIp);
            }
        }
        return null;
    }

    private Component screenFor(String user, BanEntry entry) {
        Date created = entry.getCreated();
        Date expires = entry.getExpiration();
        String staff = entry.getSource() != null ? entry.getSource() : "";
        String reason = entry.getReason() != null ? entry.getReason() : "";
        return expires == null
                ? screens.banPerm(user, staff, reason, created)
                : screens.banTemp(user, staff, reason, created, expires);
    }

    private static boolean active(BanEntry entry, Date now) {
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

    private static BanList nameList() {
        return Bukkit.getBanList(BanList.Type.NAME);
    }

    private static BanList ipList() {
        return Bukkit.getBanList(BanList.Type.IP);
    }
}
