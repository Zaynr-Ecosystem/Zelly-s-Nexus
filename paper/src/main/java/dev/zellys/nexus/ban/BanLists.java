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

import com.destroystokyo.paper.profile.PlayerProfile;
import com.google.common.net.InetAddresses;
import io.papermc.paper.ban.BanListType;
import java.net.InetAddress;
import java.util.Date;
import java.util.UUID;
import org.bukkit.BanEntry;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.ban.IpBanList;
import org.bukkit.ban.ProfileBanList;
import org.jetbrains.annotations.Nullable;

/** Profile and address ban lists of the server, addressed by the names and IP texts staff type. */
final class BanLists {
    private BanLists() {
    }

    static @Nullable ProfileBanList names() {
        return Bukkit.getServer() != null ? Bukkit.getBanList(BanListType.PROFILE) : null;
    }

    static @Nullable IpBanList ips() {
        return Bukkit.getServer() != null ? Bukkit.getBanList(BanListType.IP) : null;
    }

    /** The address a text names, or null when it is not an IP literal (no DNS lookup is ever made). */
    static @Nullable InetAddress address(@Nullable String text) {
        return text != null && InetAddresses.isInetAddress(text) ? InetAddresses.forString(text) : null;
    }

    /** The profile that carries a player name; the cached UUID is used when the server knows the player. */
    static PlayerProfile profile(String name) {
        OfflinePlayer known = Bukkit.getOfflinePlayerIfCached(name);
        UUID id = known != null ? known.getUniqueId() : Bukkit.getOfflinePlayer(name).getUniqueId();
        return Bukkit.createProfile(id, name);
    }

    static void ban(String name, String reason, @Nullable Date expires, String staff) {
        ProfileBanList list = names();
        if (list != null) {
            list.addBan(profile(name), reason, expires, staff);
        }
    }

    static void banIp(String ip, String reason, @Nullable Date expires, String staff) {
        IpBanList list = ips();
        InetAddress address = address(ip);
        if (list != null && address != null) {
            list.addBan(address, reason, expires, staff);
        }
    }

    static void pardon(String name) {
        ProfileBanList list = names();
        if (list != null) {
            list.pardon(profile(name));
        }
    }

    static void pardonIp(String ip) {
        IpBanList list = ips();
        InetAddress address = address(ip);
        if (list != null && address != null) {
            list.pardon(address);
        }
    }

    static @Nullable BanEntry<?> entryFor(UUID id, String name) {
        ProfileBanList list = names();
        return list != null ? list.getBanEntry(Bukkit.createProfile(id, name)) : null;
    }

    static @Nullable BanEntry<?> entryFor(InetAddress address) {
        IpBanList list = ips();
        return list != null ? list.getBanEntry(address) : null;
    }

    /** The text staff see for an entry: the player name (UUID when unnamed) or the IP address. */
    static String targetText(BanEntry<?> entry) {
        Object target = entry.getBanTarget();
        if (target instanceof PlayerProfile profile) {
            return profile.getName() != null ? profile.getName() : String.valueOf(profile.getId());
        }
        if (target instanceof InetAddress address) {
            return address.getHostAddress();
        }
        return String.valueOf(target);
    }
}
