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
package dev.zellys.nexus.clans;

import dev.zellys.nexus.thread.AsyncFailures;
import dev.zellys.nexus.ZellysNexus;

import dev.zellys.nexus.common.translation.TranslationKey;
import dev.zellys.nexus.common.translation.Translator;
import dev.zellys.nexus.dialog.DialogManager;
import dev.zellys.nexus.text.Messages;
import dev.zellys.nexus.command.SubcommandHandler;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;
import java.util.function.Supplier;

public final class ClanSubcommand implements SubcommandHandler {
    static final String PLAYER_PERMISSION = "zn.clans.player";
    private static final String ADMIN_PERMISSION = "zn.admin";
    private static final List<String> SUBCOMMANDS = List.of("create", "disband", "invite", "accept", "kick", "leave", "ally", "rival", "rank", "home", "home-set", "sethome", "description", "color", "verify", "ban", "unban", "ff", "clanff", "globalff", "bb", "stats", "roster", "list", "lookup", "regroup", "mute", "unmute", "kills", "mostkilled", "coords", "vitals", "rivalries", "profile", "rename", "help", "menu", "chat", "info", "settings");
    private static final Set<String> ADMIN = Set.of("verify", "ban", "unban", "globalff");
    static final java.util.regex.Pattern MEMBER_ID = java.util.regex.Pattern.compile("[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12}");
    private final ZellysNexus plugin;
    private final Supplier<Translator> translators;
    private final ClanService service;
    private final DialogManager dialogs;

    public ClanSubcommand(Supplier<Translator> translators, ClanService service, DialogManager dialogs) {
        this(null, translators, service, dialogs);
    }

    public ClanSubcommand(ZellysNexus plugin, Supplier<Translator> translators, ClanService service, DialogManager dialogs) {
        this.plugin = plugin;
        this.translators = translators;
        this.service = service;
        this.dialogs = dialogs;
    }

    @Override
    public void execute(CommandSourceStack source, String[] args) {
        Translator translator = translators.get();
        if (!(source.getSender() instanceof Player player)) {
            return;
        }

        if (args.length == 0) {
            if (dialogs != null && dialogs.useDialogs()) {
                ClanMenu.show(this.plugin != null ? this.plugin : nexusPlugin(player), service, player, null);
                return;
            }
            Messages.send(player, translator, TranslationKey.CLAN_USAGE);
            return;
        }

        String sub = args[0].toLowerCase();
        UUID uuid = player.getUniqueId();

        switch (sub) {
            case "create": {
                if (args.length < 2) {
                    Messages.send(player, translator, TranslationKey.CLAN_USAGE);
                    return;
                }
                ClanService.ClanResult res = service.create(uuid, args[1]);
                if (res == ClanService.ClanResult.OK) {
                    Messages.send(player, translator, TranslationKey.CLAN_CREATED, args[1]);
                    String cost = formattedCost(translator);
                    if (cost != null) Messages.send(player, translator, TranslationKey.CLAN_CHARGED, cost);
                    refreshTab(player);
                }
                else fail(player, res, args[1]);
                break;
            }
            case "disband": {
                ClanService.ClanResult res = service.disband(uuid);
                if (res == ClanService.ClanResult.OK) { Messages.send(player, translator, TranslationKey.CLAN_DISBANDED); refreshAllTabs(); }
                else fail(player, res, "");
                break;
            }
            case "invite": {
                if (args.length < 2) {
                    Messages.send(player, translator, TranslationKey.CMD_USAGE, "/zn clans invite <player>");
                    return;
                }
                Player target = player.getServer() != null ? player.getServer().getPlayerExact(args[1]) : Bukkit.getPlayerExact(args[1]);
                if (target == null) {
                    Messages.send(player, translator, TranslationKey.TOOLKIT_PLAYER_OFFLINE);
                    return;
                }
                ClanService.ClanResult inv = service.invite(uuid, target.getUniqueId());
                if (inv == ClanService.ClanResult.OK) {
                    Messages.send(player, translator, TranslationKey.CLAN_INVITED, target.getName());
                    ClanService.Clan own = service.clanOf(uuid);
                    Messages.send(target, translator, TranslationKey.CLAN_INVITE_RECEIVED, player.getName(), own != null ? own.name : "-");
                } else fail(player, inv, target.getName());
                break;
            }
            case "accept": {
                ClanService.ClanResult acc = service.accept(uuid);
                if (acc == ClanService.ClanResult.OK) {
                    ClanService.Clan joined = service.clanOf(uuid);
                    Messages.send(player, translator, TranslationKey.CLAN_JOINED, joined != null ? joined.name : "-"); refreshTab(player);
                } else if (acc == ClanService.ClanResult.LIMIT_REACHED) {
                    Messages.send(player, translator, TranslationKey.CLAN_MAX_MEMBERS, service.maxMembers());
                } else if (acc == ClanService.ClanResult.ALREADY) {
                    Messages.send(player, translator, TranslationKey.CLAN_ALREADY);
                } else Messages.send(player, translator, TranslationKey.CLAN_NO_INVITE);
                break;
            }
            case "kick": {
                if (args.length < 2) {
                    Messages.send(player, translator, TranslationKey.CMD_USAGE, "/zn clans kick <player>");
                    return;
                }
                Player target = player.getServer() != null ? player.getServer().getPlayerExact(args[1]) : Bukkit.getPlayerExact(args[1]);
                if (target == null) return;
                ClanService.ClanResult res = service.kick(uuid, target.getUniqueId());
                if (res == ClanService.ClanResult.OK) { Messages.send(player, translator, TranslationKey.CLAN_KICKED, target.getName()); refreshTab(target); }
                else fail(player, res, target.getName());
                break;
            }
            case "leave": {
                ClanService.ClanResult res = service.leave(uuid);
                if (res == ClanService.ClanResult.OK) { Messages.send(player, translator, TranslationKey.CLAN_LEFT); refreshTab(player); }
                else fail(player, res, "");
                break;
            }
            case "ally": {
                if (args.length < 3) {
                    Messages.send(player, translator, TranslationKey.CMD_USAGE, "/zn clans ally <add|remove> <clan>");
                    return;
                }
                if (args[1].equalsIgnoreCase("add")) {
                    ClanService.ClanResult r = service.ally(uuid, args[2]);
                    if (r == ClanService.ClanResult.OK) Messages.send(player, translator, TranslationKey.CLAN_ALLY_ADDED, args[2]);
                    else if (r == ClanService.ClanResult.LIMIT_REACHED) Messages.send(player, translator, TranslationKey.CLAN_MAX_ALLIES, service.maxAllies());
                    else fail(player, r, args[2]);
                } else if (args[1].equalsIgnoreCase("remove")) {
                    ClanService.ClanResult r = service.unally(uuid, args[2]);
                    if (r == ClanService.ClanResult.OK) Messages.send(player, translator, TranslationKey.CLAN_ALLY_REMOVED, args[2]);
                    else fail(player, r, args[2]);
                }
                break;
            }
            case "rival": {
                if (args.length < 3) {
                    Messages.send(player, translator, TranslationKey.CMD_USAGE, "/zn clans rival <add|remove> <clan>");
                    return;
                }
                if (args[1].equalsIgnoreCase("add")) {
                    ClanService.ClanResult r = service.rival(uuid, args[2]);
                    if (r == ClanService.ClanResult.OK) Messages.send(player, translator, TranslationKey.CLAN_RIVAL_ADDED, args[2]);
                    else if (r == ClanService.ClanResult.LIMIT_REACHED) Messages.send(player, translator, TranslationKey.CLAN_MAX_RIVALS, service.maxRivals());
                    else fail(player, r, args[2]);
                } else if (args[1].equalsIgnoreCase("remove")) {
                    ClanService.ClanResult r = service.unrival(uuid, args[2]);
                    if (r == ClanService.ClanResult.OK) Messages.send(player, translator, TranslationKey.CLAN_RIVAL_REMOVED, args[2]);
                    else fail(player, r, args[2]);
                }
                break;
            }
            case "rank": {
                if (args.length < 2) {
                    Messages.send(player, translator, TranslationKey.CMD_USAGE, "/zn clans rank <create|delete|set> <name> [player]");
                    return;
                }
                if (args[1].equalsIgnoreCase("create") && args.length == 3) {
                    ClanService.ClanResult res = service.createRank(uuid, args[2]);
                    if (res == ClanService.ClanResult.RANK_CREATED) Messages.send(player, translator, TranslationKey.CLAN_RANK_CREATED, args[2]);
                    else fail(player, res, args[2]);
                } else if (args[1].equalsIgnoreCase("delete") && args.length == 3) {
                    ClanService.ClanResult res = service.deleteRank(uuid, args[2]);
                    if (res == ClanService.ClanResult.RANK_DELETED) Messages.send(player, translator, TranslationKey.CLAN_RANK_DELETED, args[2]);
                    else fail(player, res, args[2]);
                } else if (args[1].equalsIgnoreCase("set") && args.length == 4) {
                    Player t = Bukkit.getPlayerExact(args[2]);
                    if (t == null) {
                        Messages.send(player, translator, TranslationKey.TOOLKIT_PLAYER_OFFLINE);
                        return;
                    }
                    ClanService.ClanResult res = service.setRank(uuid, t.getUniqueId(), args[3]);
                    if (res == ClanService.ClanResult.RANK_SET) Messages.send(player, translator, TranslationKey.CLAN_RANK_SET, t.getName(), args[3]);
                    else fail(player, res, res == ClanService.ClanResult.UNKNOWN_CLAN ? args[3] : t.getName());
                } else if (args[1].equalsIgnoreCase("list")) {
                    List<String> ranks = service.listRanks(uuid);
                    if (ranks != null) Messages.send(player, translator, TranslationKey.CLAN_RANK_LIST, String.join(", ", ranks));
                }
                break;
            }
            case "home": {
                org.bukkit.Location h = service.getHome(uuid);
                if (h != null) {
                    int warmup = service.homeWarmupSeconds();
                    ZellysNexus pluginInstance = this.plugin != null ? this.plugin : nexusPlugin(player);
                    if (warmup > 0 && pluginInstance != null && !player.hasPermission("zn.toolkit.bypass.warmup")) {
                        Messages.send(player, translator, TranslationKey.HOMES_TELEPORTING, translator.get(TranslationKey.CLAN_HOME_LABEL), warmup);
                        dev.zellys.nexus.teleport.TeleportFeedback.warmup(pluginInstance, player, warmup, true, true,
                                () -> Messages.send(player, translator, TranslationKey.HOMES_TELEPORT_CANCELLED),
                                () -> {
                                    AsyncFailures.logged(player.teleportAsync(h));
                                    Messages.send(player, translator, TranslationKey.CLAN_HOME_TELEPORT);
                                });
                    } else {
                        AsyncFailures.logged(player.teleportAsync(h));
                        Messages.send(player, translator, TranslationKey.CLAN_HOME_TELEPORT);
                    }
                } else Messages.send(player, translator, TranslationKey.CLAN_NO_HOME);
                break;
            }
            case "sethome":
            case "home-set": {
                ClanService.ClanResult res = service.setHome(uuid, player.getLocation());
                if (res == ClanService.ClanResult.HOME_SET) Messages.send(player, translator, TranslationKey.CLAN_HOME_SET);
                else fail(player, res, "");
                break;
            }
            case "description": {
                if (args.length < 2) {
                    Messages.send(player, translator, TranslationKey.CMD_USAGE, "/zn clans description <text>");
                    return;
                }
                String desc = String.join(" ", Arrays.copyOfRange(args, 1, args.length));
                ClanService.ClanResult res = service.setDescription(uuid, desc);
                if (res == ClanService.ClanResult.DESC_SET) Messages.send(player, translator, TranslationKey.CLAN_DESC_SET);
                else fail(player, res, "");
                break;
            }
            case "color": {
                if (args.length < 2) {
                    if (dialogs != null && dialogs.useDialogs()) {
                        ClanMenu.showColor(this.plugin != null ? this.plugin : nexusPlugin(player), service, player, null);
                    } else {
                        Messages.send(player, translator, TranslationKey.CMD_USAGE, "/zn clans color <colour|#RRGGBB|default>");
                    }
                    return;
                }
                boolean reset = args[1].equalsIgnoreCase("default");
                if (!reset && ClanColors.parse(args[1]) == null) {
                    Messages.send(player, translator, TranslationKey.CLAN_COLOR_BAD, args[1]);
                    return;
                }
                ClanService.ClanResult res = service.setColor(uuid, reset ? "" : args[1].toLowerCase(Locale.ROOT));
                if (res == ClanService.ClanResult.OK) {
                    Messages.send(player, translator, TranslationKey.CLAN_COLOR_SET, args[1].toLowerCase(Locale.ROOT));
                    refreshTab(player);
                } else fail(player, res, "");
                break;
            }
            case "verify": {
                if (args.length < 2 || !player.hasPermission("zn.admin")) return;
                if (service.verify(args[1]) == ClanService.ClanResult.VERIFIED) Messages.send(player, translator, TranslationKey.CLAN_VERIFIED, args[1]);
                break;
            }
            case "ban": {
                if (args.length < 2 || !player.hasPermission("zn.admin")) return;
                Player t = Bukkit.getPlayerExact(args[1]);
                if (t != null && service.banPlayer(t.getUniqueId()) == ClanService.ClanResult.BANNED) Messages.send(player, translator, TranslationKey.CLAN_BANNED, t.getName());
                break;
            }
            case "unban": {
                if (args.length < 2 || !player.hasPermission("zn.admin")) return;
                Player t = Bukkit.getPlayerExact(args[1]);
                if (t != null && service.unbanPlayer(t.getUniqueId()) == ClanService.ClanResult.UNBANNED) Messages.send(player, translator, TranslationKey.CLAN_UNBANNED, t.getName());
                break;
            }
            case "clanff": {
                if (args.length < 2) {
                    Messages.send(player, translator, TranslationKey.CMD_USAGE, "/zn clans clanff <on|off>");
                    return;
                }
                boolean on = args[1].equalsIgnoreCase("on");
                ClanService.ClanResult res = service.setFriendlyFire(uuid, on);
                if (res == ClanService.ClanResult.FF_TOGGLED) {
                    Messages.send(player, translator, on ? TranslationKey.CLAN_CLANFF_ON : TranslationKey.CLAN_CLANFF_OFF);
                } else fail(player, res, "");
                break;
            }
            case "ff": {
                if (args.length < 2) {
                    Messages.send(player, translator, TranslationKey.CMD_USAGE, "/zn clans ff <on|off>");
                    return;
                }
                boolean on = args[1].equalsIgnoreCase("on");
                service.setPersonalFf(uuid, on);
                Messages.send(player, translator, on ? TranslationKey.CLAN_FF_ON : TranslationKey.CLAN_FF_OFF);
                break;
            }
            case "bb": {
                if (args.length > 1) {
                    if (service.postBulletin(uuid, String.join(" ", Arrays.copyOfRange(args, 1, args.length))) == ClanService.ClanResult.BB_POSTED) {
                        Messages.send(player, translator, TranslationKey.CLAN_BB_POSTED);
                    }
                } else {
                    List<String> bbs = service.getBulletins(uuid);
                    if (bbs.isEmpty()) Messages.send(player, translator, TranslationKey.CLAN_BB_EMPTY);
                    else bbs.forEach(player::sendMessage);
                }
                break;
            }
            case "stats": {
                ClanService.Clan own = service.clanOf(uuid);
                String wanted = args.length >= 2 ? args[1] : own != null ? own.name : null;
                if (wanted == null) {
                    Messages.send(player, translator, TranslationKey.CMD_USAGE, "/zn clans stats <clan>");
                    break;
                }
                ClanService.Clan clan = service.listClans().stream().filter(c -> c.name.equalsIgnoreCase(wanted)).findFirst().orElse(null);
                if (clan == null) {
                    Messages.send(player, translator, TranslationKey.CLAN_NOT_FOUND, wanted);
                    break;
                }
                int kills = clan.kills.values().stream().mapToInt(Integer::intValue).sum();
                int deaths = clan.deaths.values().stream().mapToInt(Integer::intValue).sum();
                String kdr = deaths == 0 ? String.valueOf(kills) : String.format(java.util.Locale.ROOT, "%.2f", (double) kills / deaths);
                Messages.send(player, translator, TranslationKey.CLAN_STATS, clan.name, kdr, kills, deaths);
                break;
            }
            case "roster": {
                ClanService.Clan clan = service.clanOf(uuid);
                String targetClan = args.length >= 2 ? args[1] : (clan != null ? clan.name : null);
                if (targetClan != null) {
                    String ros = service.getRoster(targetClan);
                    if (ros != null) Messages.send(player, translator, TranslationKey.CLAN_ROSTER, targetClan, ros);
                } else {
                    Messages.send(player, translator, TranslationKey.CLAN_NO_CLAN);
                }
                break;
            }
            case "list": {
                List<ClanService.Clan> clns = service.listClans();
                if (clns.isEmpty()) {
                    Messages.send(player, translator, TranslationKey.CLAN_LIST_EMPTY);
                } else {
                    Messages.send(player, translator, TranslationKey.CLAN_LIST_HEADER);
                    for (ClanService.Clan c : clns) Messages.send(player, translator, TranslationKey.CLAN_LIST_ENTRY, c.name, c.verified ? "v" : "-", c.members.size());
                }
                break;
            }
            case "lookup": {
                if (args.length < 2) {
                    Messages.send(player, translator, TranslationKey.CMD_USAGE, "/zn clans lookup <player>");
                    return;
                }
                Player t = Bukkit.getPlayerExact(args[1]);
                if (t != null) {
                    String l = service.lookupPlayer(t.getUniqueId());
                    if (l != null) Messages.send(player, translator, TranslationKey.CLAN_LOOKUP, l);
                }
                break;
            }
            case "regroup": {
                ClanService.Clan clan = service.clanOf(uuid);
                if (clan == null) {
                    Messages.send(player, translator, TranslationKey.CLAN_NO_CLAN);
                    break;
                }
                int gathered = 0;
                org.bukkit.Location dest = player.getLocation();
                for (String id : clan.members) {
                    Player mate = onlineMember(id);
                    if (mate != null && !mate.equals(player) && dev.zellys.nexus.auth.AuthModule.isPlayerAuthed(mate)) {
                        Runnable tp = () -> {
                            if (mate.isOnline()) {
                                AsyncFailures.logged(mate.teleportAsync(dest));
                            }
                        };
                        if (plugin != null && plugin.getServer() != null) {
                            dev.zellys.nexus.thread.ThreadRouter.owner(plugin, mate, tp);
                        } else {
                            tp.run();
                        }
                        gathered++;
                    }
                }
                Messages.send(player, translator, TranslationKey.CLAN_REGROUP, gathered);
                break;
            }
            case "mute":
            case "unmute": {
                if (args.length < 2) {
                    Messages.send(player, translator, TranslationKey.CLAN_USAGE);
                    return;
                }
                Player online = Bukkit.getPlayerExact(args[1]);
                org.bukkit.OfflinePlayer t = online != null ? online : Bukkit.getOfflinePlayerIfCached(args[1]);
                if (t == null) {
                    Messages.send(player, translator, TranslationKey.TOOLKIT_PLAYER_OFFLINE);
                    return;
                }
                ClanService.ClanResult r = args[0].equalsIgnoreCase("mute")
                        ? service.muteMember(uuid, t.getUniqueId()) : service.unmuteMember(uuid, t.getUniqueId());
                TranslationKey line = switch (r) {
                    case MEMBER_MUTED -> TranslationKey.CLAN_MEMBER_MUTED;
                    case MEMBER_UNMUTED -> TranslationKey.CLAN_MEMBER_UNMUTED;
                    case NOT_MUTED -> TranslationKey.CLAN_NOT_MUTED;
                    case NOT_MEMBER -> TranslationKey.CLAN_NOT_MEMBER;
                    case SELF -> TranslationKey.CLAN_MUTE_OWNER;
                    case NO_CLAN -> TranslationKey.CLAN_NO_CLAN;
                    default -> TranslationKey.CLAN_NOT_LEADER;
                };
                Messages.send(player, translator, line, args[1]);
                break;
            }
            case "kills": {
                Messages.send(player, translator, TranslationKey.CLAN_KILLS, service.getKills(uuid).toString());
                break;
            }
            case "mostkilled": {
                Messages.send(player, translator, TranslationKey.CLAN_MOST_KILLED, java.util.Objects.requireNonNullElseGet(service.getMostKilled(uuid), () -> translator.get(TranslationKey.CLAN_NONE)));
                break;
            }
            case "rename": {
                if (args.length < 2) {
                    Messages.send(player, translator, TranslationKey.CMD_USAGE, "/zn clans rename <name>");
                    return;
                }
                ClanService.ClanResult r = service.rename(uuid, args[1]);
                if (r == ClanService.ClanResult.RENAMED) {
                    Messages.send(player, translator, TranslationKey.CLAN_RENAMED, args[1]);
                    refreshAllTabs();
                } else {
                    fail(player, r, args[1]);
                }
                break;
            }
            case "help": {
                Messages.send(player, translator, TranslationKey.CLAN_HELP);
                break;
            }
            case "globalff": {
                if (!player.hasPermission("zn.admin")) {
                    Messages.send(player, translator, TranslationKey.CMD_NO_PERMISSION);
                    break;
                }
                if (args.length < 2) {
                    Messages.send(player, translator, TranslationKey.CLAN_USAGE);
                    break;
                }
                boolean on = args[1].equalsIgnoreCase("on");
                service.setGlobalFf(on);
                Messages.send(player, translator, on ? TranslationKey.CLAN_GLOBALFF_ON : TranslationKey.CLAN_GLOBALFF_OFF);
                break;
            }
            case "coords": {
                ClanService.Clan clan = service.clanOf(uuid);
                if (clan == null) {
                    Messages.send(player, translator, TranslationKey.CLAN_NO_CLAN);
                    break;
                }
                ZellysNexus nexus = nexusPlugin(player);
                List<java.util.concurrent.CompletableFuture<String>> futures = new ArrayList<>();
                for (String id : clan.members) {
                    Player mate = onlineMember(id);
                    if (mate != null && mate.isOnline()) {
                        java.util.concurrent.CompletableFuture<String> future = new java.util.concurrent.CompletableFuture<>();
                        futures.add(future);
                        Runnable read = () -> {
                            if (mate.isOnline()) {
                                org.bukkit.Location l = mate.getLocation();
                                future.complete(mate.getName() + " " + l.getBlockX() + "," + l.getBlockY() + "," + l.getBlockZ());
                            } else {
                                future.complete(null);
                            }
                        };
                        if (nexus != null) {
                            dev.zellys.nexus.thread.ThreadRouter.owner(nexus, mate, read);
                        } else {
                            read.run();
                        }
                    }
                }
                sendClanMemberSummary(nexus, player, futures, TranslationKey.CLAN_COORDS, translator);
                break;
            }
            case "vitals": {
                ClanService.Clan clan = service.clanOf(uuid);
                if (clan == null) {
                    Messages.send(player, translator, TranslationKey.CLAN_NO_CLAN);
                    break;
                }
                ZellysNexus nexus = nexusPlugin(player);
                List<java.util.concurrent.CompletableFuture<String>> futures = new ArrayList<>();
                for (String id : clan.members) {
                    Player mate = onlineMember(id);
                    if (mate != null && mate.isOnline()) {
                        java.util.concurrent.CompletableFuture<String> future = new java.util.concurrent.CompletableFuture<>();
                        futures.add(future);
                        Runnable read = () -> {
                            if (mate.isOnline()) {
                                future.complete(translator.get(TranslationKey.CLAN_VITALS_ENTRY, mate.getName(), Math.round(mate.getHealth()), mate.getFoodLevel()));
                            } else {
                                future.complete(null);
                            }
                        };
                        if (nexus != null) {
                            dev.zellys.nexus.thread.ThreadRouter.owner(nexus, mate, read);
                        } else {
                            read.run();
                        }
                    }
                }
                sendClanMemberSummary(nexus, player, futures, TranslationKey.CLAN_VITALS, translator);
                break;
            }
            case "rivalries": {
                ClanService.Clan clan = service.clanOf(uuid);
                if (clan == null) {
                    Messages.send(player, translator, TranslationKey.CLAN_NO_CLAN);
                    break;
                }
                Messages.send(player, translator, TranslationKey.CLAN_RIVALRIES, clan.rivals.isEmpty() ? "-" : String.join(", ", clan.rivals));
                break;
            }
            case "profile": {
                ClanService.Clan clan = service.clanOf(uuid);
                String name = args.length > 1 ? args[1] : (clan != null ? clan.name : null);
                ClanService.Clan target = clan;
                if (args.length > 1) {
                    target = service.listClans().stream().filter(c -> c.name.equalsIgnoreCase(args[1])).findFirst().orElse(null);
                }
                if (target == null) {
                    Messages.send(player, translator, TranslationKey.CLAN_NO_CLAN);
                    break;
                }
                Messages.send(player, translator, TranslationKey.CLAN_PROFILE, target.name, target.members.size(), translator.get(target.verified ? TranslationKey.STATE_POSITIVE : TranslationKey.STATE_NEGATIVE), target.description.isBlank() ? translator.get(TranslationKey.STATE_NONE) : target.description);
                break;
            }
            case "info": {
                String[] forwarded = new String[args.length];
                forwarded[0] = "profile";
                System.arraycopy(args, 1, forwarded, 1, args.length - 1);
                execute(source, forwarded);
                break;
            }
            case "chat": {
                ClanService.Clan clan = service.clanOf(uuid);
                if (clan == null) {
                    Messages.send(player, translator, TranslationKey.CLAN_NO_CLAN);
                    break;
                }
                if (args.length < 2) {
                    Messages.send(player, translator, TranslationKey.CLAN_USAGE);
                    break;
                }
                if (service.isMuted(uuid)) {
                    Messages.send(player, translator, TranslationKey.CLAN_CHAT_MUTED);
                    break;
                }
                String msg = String.join(" ", Arrays.copyOfRange(args, 1, args.length));
                net.kyori.adventure.text.Component clanMsg = dev.zellys.nexus.text.Formats.render("clans.chat.format",
                        net.kyori.adventure.text.minimessage.tag.resolver.Placeholder.unparsed("player", player.getName()),
                        net.kyori.adventure.text.minimessage.tag.resolver.Placeholder.unparsed("message", msg));
                for (String id : clan.members) {
                    Player mate = onlineMember(id);
                    if (mate != null && mate.isOnline()
                            && !dev.zellys.nexus.toolkit.ToolkitModule.ignores(mate.getUniqueId(), uuid)) {
                        mate.sendMessage(clanMsg);
                    }
                }
                break;
            }
            case "settings":
            case "menu":
                if (dialogs != null && dialogs.useDialogs()) {
                    ClanMenu.show(this.plugin != null ? this.plugin : nexusPlugin(player), service, player, null);
                } else {
                    Messages.send(player, translator, TranslationKey.CLAN_USAGE);
                }
                break;
            default:
                Messages.send(player, translator, TranslationKey.CLAN_USAGE);
                break;
        }
    }

    @Override
    public Collection<String> suggest(CommandSourceStack source, String[] args) {
        if (!(source.getSender() instanceof Player player)) {
            return List.of();
        }
        boolean admin = player.hasPermission(ADMIN_PERMISSION);
        if (args.length <= 1) {
            List<String> visible = SUBCOMMANDS.stream().filter(sub -> admin || !ADMIN.contains(sub)).toList();
            return SubcommandHandler.matching(visible, args.length == 0 ? new String[] {""} : args, 0);
        }
        String sub = args[0].toLowerCase(Locale.ROOT);
        if (ADMIN.contains(sub) && !admin) {
            return List.of();
        }
        return switch (sub) {
            case "invite", "kick", "mute", "unmute", "lookup", "ban", "unban" -> SubcommandHandler.players(args, 1);
            case "ally", "rival" -> args.length == 2
                    ? SubcommandHandler.matching(List.of("add", "remove"), args, 1)
                    : SubcommandHandler.matching(clanNames(), args, 2);
            case "stats", "roster", "profile", "verify" -> SubcommandHandler.matching(clanNames(), args, 1);
            case "ff", "clanff", "globalff" -> SubcommandHandler.matching(List.of("on", "off"), args, 1);
            case "color" -> SubcommandHandler.matching(
                    java.util.stream.Stream.concat(ClanColors.NAMES.stream(), java.util.stream.Stream.of("default")).toList(), args, 1);
            case "menu" -> List.of();
            case "rank" -> suggestRank(player, args);
            default -> List.of();
        };
    }

    private Collection<String> suggestRank(Player player, String[] args) {
        if (args.length == 2) {
            return SubcommandHandler.matching(List.of("create", "delete", "set", "list"), args, 1);
        }
        String action = args[1].toLowerCase(Locale.ROOT);
        List<String> ranks = service.listRanks(player.getUniqueId());
        if (action.equals("delete")) {
            return SubcommandHandler.matching(ranks != null ? ranks : List.of(), args, 2);
        }
        if (action.equals("set")) {
            return args.length == 3
                    ? SubcommandHandler.players(args, 2)
                    : SubcommandHandler.matching(ranks != null ? ranks : List.of(), args, 3);
        }
        return List.of();
    }

    private List<String> clanNames() {
        return service.listClans().stream().map(clan -> clan.name).toList();
    }

    @Override
    public String permission() {
        return PLAYER_PERMISSION;
    }

    @Override
    public boolean allowConsole() {
        return false;
    }

    /** The line that says why a clan action was refused and what to do next. */
    static TranslationKey failureKey(ClanService.ClanResult result) {
        return switch (result) {
            case BAD_NAME -> TranslationKey.CLAN_BAD_NAME;
            case EXISTS -> TranslationKey.CLAN_EXISTS;
            case ALREADY -> TranslationKey.CLAN_ALREADY;
            case NO_CLAN -> TranslationKey.CLAN_NO_CLAN;
            case NOT_MEMBER -> TranslationKey.CLAN_NOT_MEMBER;
            case NOT_OWNER -> TranslationKey.CLAN_NOT_OWNER;
            case NO_INVITE -> TranslationKey.CLAN_NO_INVITE;
            case LIMIT_REACHED -> TranslationKey.CLAN_MAX_MEMBERS;
            case UNKNOWN_CLAN -> TranslationKey.CLAN_NOT_FOUND;
            case SELF -> TranslationKey.CLAN_SELF;
            case TARGET_HAS_CLAN -> TranslationKey.CLAN_TARGET_HAS_CLAN;
            case OWNER_LEAVE -> TranslationKey.CLAN_OWNER_LEAVE;
            case BANNED -> TranslationKey.CLAN_BANNED;
            case NOT_LEADER -> TranslationKey.CLAN_NOT_LEADER;
            case CANNOT_AFFORD -> TranslationKey.CLAN_CANNOT_AFFORD;
            default -> TranslationKey.CLAN_UNKNOWN;
        };
    }

    private void fail(Player player, ClanService.ClanResult result, String name) {
        Translator translator = translators.get();
        Object argument = switch (result) {
            case BAD_NAME -> null;
            case LIMIT_REACHED -> service.maxMembers();
            case BANNED -> player.getName();
            case CANNOT_AFFORD -> formattedCost(translator);
            default -> name;
        };
        if (argument == null) {
            Messages.send(player, translator, failureKey(result), service.minNameLength(), service.maxNameLength());
        } else {
            Messages.send(player, translator, failureKey(result), argument);
        }
    }

    /** The creation cost as money, or null when creating a clan is free. */
    private String formattedCost(Translator translator) {
        dev.zellys.nexus.economy.EconomyService money = dev.zellys.nexus.economy.EconomyModule.service();
        return money == null || service.creationCost() <= 0 ? null
                : money.format(java.math.BigDecimal.valueOf(service.creationCost()), translator.activeLanguage());
    }

    private static Player onlineMember(String id) {
        return MEMBER_ID.matcher(id).matches() ? Bukkit.getPlayer(UUID.fromString(id)) : null;
    }

    private static ZellysNexus nexusPlugin(Player player) {
        if (player == null || player.getServer() == null || player.getServer().getPluginManager() == null) {
            return null;
        }
        org.bukkit.plugin.Plugin pl = player.getServer().getPluginManager().getPlugin("ZellysNexus");
        return pl instanceof ZellysNexus nexus ? nexus : null;
    }

    private static void sendClanMemberSummary(
            ZellysNexus nexus,
            Player player,
            List<java.util.concurrent.CompletableFuture<String>> futures,
            TranslationKey key,
            Translator translator
    ) {
        if (futures.isEmpty()) {
            Messages.send(player, translator, key, "-");
            return;
        }
        java.util.concurrent.CompletableFuture.allOf(futures.toArray(java.util.concurrent.CompletableFuture[]::new)).thenRun(() -> {
            List<String> lines = new ArrayList<>();
            for (var f : futures) {
                String value = f.join();
                if (value != null) {
                    lines.add(value);
                }
            }
            Runnable send = () -> {
                if (player.isOnline()) {
                    Messages.send(player, translator, key, lines.isEmpty() ? "-" : String.join("; ", lines));
                }
            };
            if (nexus != null) {
                dev.zellys.nexus.thread.ThreadRouter.owner(nexus, player, send);
            } else {
                send.run();
            }
        });
    }

    private void refreshTab(Player p) {
        if (p == null) return;
        if (plugin != null && plugin.tab() != null) {
            plugin.tab().refresh(p);
            return;
        }
        if (p.getServer() == null || p.getServer().getPluginManager() == null) return;
        org.bukkit.plugin.Plugin pl = p.getServer().getPluginManager().getPlugin("ZellysNexus");
        if (pl instanceof ZellysNexus nexus && nexus.tab() != null) {
            nexus.tab().refresh(p);
        }
    }

    private void refreshAllTabs() {
        if (plugin != null) {
            if (plugin.tab() != null) {
                plugin.tab().refreshAll();
            }
            return;
        }
        if (Bukkit.getServer() == null) return;
        org.bukkit.plugin.Plugin pl = Bukkit.getPluginManager().getPlugin("ZellysNexus");
        if (pl instanceof ZellysNexus nexus && nexus.tab() != null) {
            nexus.tab().refreshAll();
        }
    }
}