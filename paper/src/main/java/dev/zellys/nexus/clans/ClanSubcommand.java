/*
 * Copyright (c) 2026 Zar
 *
 * This file is part of Zelly's Nexus <https://github.com/Zaynr-Ecosystem/Zelly-s-Nexus>.
 *
 * Zelly's Nexus is licensed under the PolyForm Noncommercial License 1.0.0,
 * plus this project's additional terms. Both are included in full in the
 * LICENSE file at the root of this repository.
 */
package dev.zellys.nexus.clans;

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
    private static final List<String> SUBCOMMANDS = List.of("create", "disband", "invite", "accept", "kick", "leave", "ally", "rival", "war", "rank", "home", "home-set", "description", "verify", "ban", "unban", "ff", "clanff", "globalff", "bb", "stats", "roster", "list", "lookup", "regroup", "trust", "untrust", "mute", "setbanner", "kills", "mostkilled", "coords", "vitals", "rivalries", "profile", "rename", "locale", "help", "menu", "chat", "info", "settings");
    private static final Set<String> ADMIN = Set.of("verify", "ban", "unban", "globalff");
    static final java.util.regex.Pattern MEMBER_ID = java.util.regex.Pattern.compile("[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12}");
    private final Supplier<Translator> translators;
    private final ClanService service;
    private final DialogManager dialogs;

    public ClanSubcommand(Supplier<Translator> translators, ClanService service, DialogManager dialogs) {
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
                ClanMenu.show(translator, service, player);
                return;
            }
            player.sendMessage(Messages.of(translator, TranslationKey.CLAN_USAGE));
            return;
        }

        String sub = args[0].toLowerCase();
        UUID uuid = player.getUniqueId();

        switch (sub) {
            case "create": {
                if (args.length < 2) {
                    player.sendMessage(Messages.of(translator, TranslationKey.CLAN_USAGE));
                    return;
                }
                ClanService.ClanResult res = service.create(uuid, args[1]);
                if (res == ClanService.ClanResult.OK) { player.sendMessage(Messages.of(translator, TranslationKey.CLAN_CREATED, args[1])); refreshTab(player); }
                else if (res == ClanService.ClanResult.EXISTS) player.sendMessage(Messages.of(translator, TranslationKey.CLAN_EXISTS, args[1]));
                else if (res == ClanService.ClanResult.ALREADY) player.sendMessage(Messages.of(translator, TranslationKey.CLAN_ALREADY));
                else if (res == ClanService.ClanResult.BANNED) player.sendMessage(Messages.of(translator, TranslationKey.CLAN_BANNED, player.getName()));
                else player.sendMessage(Messages.of(translator, TranslationKey.CLAN_UNKNOWN));
                break;
            }
            case "disband": {
                if (service.disband(uuid) == ClanService.ClanResult.OK) { player.sendMessage(Messages.of(translator, TranslationKey.CLAN_DISBANDED)); refreshAllTabs(); }
                else player.sendMessage(Messages.of(translator, TranslationKey.CLAN_UNKNOWN));
                break;
            }
            case "invite": {
                if (args.length < 2) return;
                Player target = Bukkit.getPlayerExact(args[1]);
                if (target == null) {
                    player.sendMessage(Messages.of(translator, TranslationKey.TOOLKIT_PLAYER_OFFLINE));
                    return;
                }
                if (service.invite(uuid, target.getUniqueId()) == ClanService.ClanResult.OK) {
                    player.sendMessage(Messages.of(translator, TranslationKey.CLAN_INVITED, target.getName()));
                    ClanService.Clan own = service.clanOf(uuid);
                    target.sendMessage(Messages.of(translator, TranslationKey.CLAN_INVITE_RECEIVED, player.getName(), own != null ? own.name : "-"));
                } else player.sendMessage(Messages.of(translator, TranslationKey.CLAN_UNKNOWN));
                break;
            }
            case "accept": {
                if (service.accept(uuid) == ClanService.ClanResult.OK) {
                    ClanService.Clan joined = service.clanOf(uuid);
                    player.sendMessage(Messages.of(translator, TranslationKey.CLAN_JOINED, joined != null ? joined.name : "-")); refreshTab(player);
                } else player.sendMessage(Messages.of(translator, TranslationKey.CLAN_NO_INVITE));
                break;
            }
            case "kick": {
                if (args.length < 2) return;
                Player target = Bukkit.getPlayerExact(args[1]);
                if (target == null) return;
                if (service.kick(uuid, target.getUniqueId()) == ClanService.ClanResult.OK) { player.sendMessage(Messages.of(translator, TranslationKey.CLAN_KICKED, target.getName())); refreshTab(target); }
                else player.sendMessage(Messages.of(translator, TranslationKey.CLAN_UNKNOWN));
                break;
            }
            case "leave": {
                if (service.leave(uuid) == ClanService.ClanResult.OK) { player.sendMessage(Messages.of(translator, TranslationKey.CLAN_LEFT)); refreshTab(player); }
                else player.sendMessage(Messages.of(translator, TranslationKey.CLAN_UNKNOWN));
                break;
            }
            case "ally": {
                if (args.length < 3) return;
                if (args[1].equalsIgnoreCase("add") && service.ally(uuid, args[2]) == ClanService.ClanResult.OK) player.sendMessage(Messages.of(translator, TranslationKey.CLAN_ALLY_ADDED, args[2]));
                else if (args[1].equalsIgnoreCase("remove") && service.unally(uuid, args[2]) == ClanService.ClanResult.OK) player.sendMessage(Messages.of(translator, TranslationKey.CLAN_ALLY_REMOVED, args[2]));
                break;
            }
            case "rival": {
                if (args.length < 3) return;
                if (args[1].equalsIgnoreCase("add") && service.rival(uuid, args[2]) == ClanService.ClanResult.OK) player.sendMessage(Messages.of(translator, TranslationKey.CLAN_RIVAL_ADDED, args[2]));
                else if (args[1].equalsIgnoreCase("remove") && service.unrival(uuid, args[2]) == ClanService.ClanResult.OK) player.sendMessage(Messages.of(translator, TranslationKey.CLAN_RIVAL_REMOVED, args[2]));
                break;
            }
            case "war": {
                if (args.length < 3) return;
                boolean start = args[1].equalsIgnoreCase("start");
                ClanService.ClanResult r = service.war(uuid, args[2], start);
                if (r == ClanService.ClanResult.WAR_STARTED) player.sendMessage(Messages.of(translator, TranslationKey.CLAN_WAR_STARTED, args[2]));
                else if (r == ClanService.ClanResult.WAR_ENDED) player.sendMessage(Messages.of(translator, TranslationKey.CLAN_WAR_ENDED, args[2]));
                else player.sendMessage(Messages.of(translator, TranslationKey.CLAN_UNKNOWN));
                break;
            }
            case "rank": {
                if (args.length < 2) return;
                if (args[1].equalsIgnoreCase("create") && args.length == 3) {
                    if (service.createRank(uuid, args[2]) == ClanService.ClanResult.RANK_CREATED) player.sendMessage(Messages.of(translator, TranslationKey.CLAN_RANK_CREATED, args[2]));
                } else if (args[1].equalsIgnoreCase("delete") && args.length == 3) {
                    if (service.deleteRank(uuid, args[2]) == ClanService.ClanResult.RANK_DELETED) player.sendMessage(Messages.of(translator, TranslationKey.CLAN_RANK_DELETED, args[2]));
                } else if (args[1].equalsIgnoreCase("set") && args.length == 4) {
                    Player t = Bukkit.getPlayerExact(args[2]);
                    if (t != null && service.setRank(uuid, t.getUniqueId(), args[3]) == ClanService.ClanResult.RANK_SET) player.sendMessage(Messages.of(translator, TranslationKey.CLAN_RANK_SET, t.getName(), args[3]));
                } else if (args[1].equalsIgnoreCase("list")) {
                    List<String> ranks = service.listRanks(uuid);
                    if (ranks != null) player.sendMessage(Messages.of(translator, TranslationKey.CLAN_RANK_LIST, String.join(", ", ranks)));
                }
                break;
            }
            case "home": {
                org.bukkit.Location h = service.getHome(uuid);
                if (h != null) {
                    player.teleportAsync(h);
                    player.sendMessage(Messages.of(translator, TranslationKey.CLAN_HOME_TELEPORT));
                } else player.sendMessage(Messages.of(translator, TranslationKey.CLAN_NO_HOME));
                break;
            }
            case "sethome":
            case "home-set": {
                if (service.setHome(uuid, player.getLocation()) == ClanService.ClanResult.HOME_SET) player.sendMessage(Messages.of(translator, TranslationKey.CLAN_HOME_SET));
                else player.sendMessage(Messages.of(translator, TranslationKey.CLAN_UNKNOWN));
                break;
            }
            case "description": {
                if (args.length < 2) return;
                String desc = String.join(" ", Arrays.copyOfRange(args, 1, args.length));
                if (service.setDescription(uuid, desc) == ClanService.ClanResult.DESC_SET) player.sendMessage(Messages.of(translator, TranslationKey.CLAN_DESC_SET));
                break;
            }
            case "verify": {
                if (args.length < 2 || !player.hasPermission("zn.admin")) return;
                if (service.verify(args[1]) == ClanService.ClanResult.VERIFIED) player.sendMessage(Messages.of(translator, TranslationKey.CLAN_VERIFIED, args[1]));
                break;
            }
            case "ban": {
                if (args.length < 2 || !player.hasPermission("zn.admin")) return;
                Player t = Bukkit.getPlayerExact(args[1]);
                if (t != null && service.banPlayer(t.getUniqueId()) == ClanService.ClanResult.BANNED) player.sendMessage(Messages.of(translator, TranslationKey.CLAN_BANNED, t.getName()));
                break;
            }
            case "unban": {
                if (args.length < 2 || !player.hasPermission("zn.admin")) return;
                Player t = Bukkit.getPlayerExact(args[1]);
                if (t != null && service.unbanPlayer(t.getUniqueId()) == ClanService.ClanResult.UNBANNED) player.sendMessage(Messages.of(translator, TranslationKey.CLAN_UNBANNED, t.getName()));
                break;
            }
            case "clanff": {
                if (args.length < 2) return;
                boolean on = args[1].equalsIgnoreCase("on");
                if (service.setFriendlyFire(uuid, on) == ClanService.ClanResult.FF_TOGGLED) {
                    player.sendMessage(Messages.of(translator, on ? TranslationKey.CLAN_CLANFF_ON : TranslationKey.CLAN_CLANFF_OFF));
                }
                break;
            }
            case "ff": {
                if (args.length < 2) return;
                boolean on = args[1].equalsIgnoreCase("on");
                service.setPersonalFf(uuid, on);
                player.sendMessage(Messages.of(translator, on ? TranslationKey.CLAN_FF_ON : TranslationKey.CLAN_FF_OFF));
                break;
            }
            case "bb": {
                if (args.length > 1) {
                    if (service.postBulletin(uuid, String.join(" ", Arrays.copyOfRange(args, 1, args.length))) == ClanService.ClanResult.BB_POSTED) {
                        player.sendMessage(Messages.of(translator, TranslationKey.CLAN_BB_POSTED));
                    }
                } else {
                    List<String> bbs = service.getBulletins(uuid);
                    if (bbs.isEmpty()) player.sendMessage(Messages.of(translator, TranslationKey.CLAN_BB_EMPTY));
                    else bbs.forEach(player::sendMessage);
                }
                break;
            }
            case "stats": {
                if (args.length < 2) return;
                ClanService.Clan clan = service.listClans().stream().filter(c -> c.name.equalsIgnoreCase(args[1])).findFirst().orElse(null);
                if (clan == null) {
                    player.sendMessage(Messages.of(translator, TranslationKey.CLAN_UNKNOWN));
                    break;
                }
                int kills = clan.kills.values().stream().mapToInt(Integer::intValue).sum();
                int deaths = clan.deaths.values().stream().mapToInt(Integer::intValue).sum();
                String kdr = deaths == 0 ? String.valueOf(kills) : String.format(java.util.Locale.ROOT, "%.2f", (double) kills / deaths);
                player.sendMessage(Messages.of(translator, TranslationKey.CLAN_STATS, clan.name, kdr, kills, deaths, clan.warsWon));
                break;
            }
            case "roster": {
                ClanService.Clan clan = service.clanOf(uuid);
                String targetClan = args.length >= 2 ? args[1] : (clan != null ? clan.name : null);
                if (targetClan != null) {
                    String ros = service.getRoster(targetClan);
                    if (ros != null) player.sendMessage(Messages.of(translator, TranslationKey.CLAN_ROSTER, targetClan, ros));
                } else {
                    player.sendMessage(Messages.of(translator, TranslationKey.CLAN_NO_CLAN));
                }
                break;
            }
            case "list": {
                List<ClanService.Clan> clns = service.listClans();
                if (clns.isEmpty()) {
                    player.sendMessage(Messages.of(translator, TranslationKey.CLAN_LIST_EMPTY));
                } else {
                    player.sendMessage(Messages.of(translator, TranslationKey.CLAN_LIST_HEADER));
                    for (ClanService.Clan c : clns) player.sendMessage(Messages.of(translator, TranslationKey.CLAN_LIST_ENTRY, c.name, c.verified ? "v" : "-", c.members.size()));
                }
                break;
            }
            case "lookup": {
                if (args.length < 2) return;
                Player t = Bukkit.getPlayerExact(args[1]);
                if (t != null) {
                    String l = service.lookupPlayer(t.getUniqueId());
                    if (l != null) player.sendMessage(Messages.of(translator, TranslationKey.CLAN_LOOKUP, l));
                }
                break;
            }
            case "regroup": {
                ClanService.Clan clan = service.clanOf(uuid);
                if (clan == null) {
                    player.sendMessage(Messages.of(translator, TranslationKey.CLAN_NO_CLAN));
                    break;
                }
                int gathered = 0;
                for (String id : clan.members) {
                    Player mate = onlineMember(id);
                    if (mate != null && !mate.equals(player)) {
                        mate.teleportAsync(player.getLocation());
                        gathered++;
                    }
                }
                player.sendMessage(Messages.of(translator, TranslationKey.CLAN_REGROUP, gathered));
                break;
            }
            case "trust": {
                if (args.length < 2) return;
                Player t = Bukkit.getPlayerExact(args[1]);
                if (t != null && service.trust(uuid, t.getUniqueId()) == ClanService.ClanResult.TRUSTED) player.sendMessage(Messages.of(translator, TranslationKey.CLAN_TRUSTED, t.getName()));
                break;
            }
            case "untrust": {
                if (args.length < 2) return;
                Player t = Bukkit.getPlayerExact(args[1]);
                if (t != null && service.untrust(uuid, t.getUniqueId()) == ClanService.ClanResult.UNTRUSTED) player.sendMessage(Messages.of(translator, TranslationKey.CLAN_UNTRUSTED, t.getName()));
                break;
            }
            case "mute": {
                if (args.length < 2) return;
                Player t = Bukkit.getPlayerExact(args[1]);
                if (t != null && service.muteMember(uuid, t.getUniqueId()) == ClanService.ClanResult.MEMBER_MUTED) player.sendMessage(Messages.of(translator, TranslationKey.CLAN_MEMBER_MUTED, t.getName()));
                break;
            }
            case "setbanner": {
                if (args.length < 2) return;
                if (service.setBanner(uuid, args[1]) == ClanService.ClanResult.BANNER_SET) player.sendMessage(Messages.of(translator, TranslationKey.CLAN_BANNER_SET));
                break;
            }
            case "kills": {
                player.sendMessage(Messages.of(translator, TranslationKey.CLAN_KILLS, service.getKills(uuid).toString()));
                break;
            }
            case "mostkilled": {
                player.sendMessage(Messages.of(translator, TranslationKey.CLAN_MOST_KILLED, service.getMostKilled(uuid)));
                break;
            }
            case "rename": {
                if (args.length < 2) return;
                if (service.rename(uuid, args[1]) == ClanService.ClanResult.RENAMED) { player.sendMessage(Messages.of(translator, TranslationKey.CLAN_RENAMED, args[1])); refreshAllTabs(); }
                break;
            }
            case "locale": {
                if (args.length < 2) return;
                if (service.setLocale(uuid, args[1]) == ClanService.ClanResult.LOCALE_SET) player.sendMessage(Messages.of(translator, TranslationKey.CLAN_LOCALE_SET, args[1]));
                break;
            }
            case "help": {
                player.sendMessage(Messages.of(translator, TranslationKey.CLAN_HELP));
                break;
            }
            case "globalff": {
                if (!player.hasPermission("zn.admin")) {
                    player.sendMessage(Messages.of(translator, TranslationKey.CLAN_UNKNOWN));
                    break;
                }
                if (args.length < 2) {
                    player.sendMessage(Messages.of(translator, TranslationKey.CLAN_USAGE));
                    break;
                }
                boolean on = args[1].equalsIgnoreCase("on");
                service.setGlobalFf(on);
                player.sendMessage(Messages.of(translator, on ? TranslationKey.CLAN_GLOBALFF_ON : TranslationKey.CLAN_GLOBALFF_OFF));
                break;
            }
            case "coords": {
                ClanService.Clan clan = service.clanOf(uuid);
                if (clan == null) {
                    player.sendMessage(Messages.of(translator, TranslationKey.CLAN_NO_CLAN));
                    break;
                }
                List<String> lines = new ArrayList<>();
                for (String id : clan.members) {
                    Player mate = onlineMember(id);
                    if (mate != null && mate.isOnline()) {
                        org.bukkit.Location l = mate.getLocation();
                        lines.add(mate.getName() + " " + l.getBlockX() + "," + l.getBlockY() + "," + l.getBlockZ());
                    }
                }
                player.sendMessage(Messages.of(translator, TranslationKey.CLAN_COORDS, lines.isEmpty() ? "-" : String.join("; ", lines)));
                break;
            }
            case "vitals": {
                ClanService.Clan clan = service.clanOf(uuid);
                if (clan == null) {
                    player.sendMessage(Messages.of(translator, TranslationKey.CLAN_NO_CLAN));
                    break;
                }
                List<String> lines = new ArrayList<>();
                for (String id : clan.members) {
                    Player mate = onlineMember(id);
                    if (mate != null && mate.isOnline()) {
                        lines.add(mate.getName() + " " + Math.round(mate.getHealth()) + "hp food:" + mate.getFoodLevel());
                    }
                }
                player.sendMessage(Messages.of(translator, TranslationKey.CLAN_VITALS, lines.isEmpty() ? "-" : String.join("; ", lines)));
                break;
            }
            case "rivalries": {
                ClanService.Clan clan = service.clanOf(uuid);
                if (clan == null) {
                    player.sendMessage(Messages.of(translator, TranslationKey.CLAN_NO_CLAN));
                    break;
                }
                player.sendMessage(Messages.of(translator, TranslationKey.CLAN_RIVALRIES, clan.rivals.isEmpty() ? "-" : String.join(", ", clan.rivals)));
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
                    player.sendMessage(Messages.of(translator, TranslationKey.CLAN_NO_CLAN));
                    break;
                }
                player.sendMessage(Messages.of(translator, TranslationKey.CLAN_PROFILE, target.name, target.members.size(), translator.get(target.verified ? TranslationKey.STATE_POSITIVE : TranslationKey.STATE_NEGATIVE), target.description.isBlank() ? translator.get(TranslationKey.STATE_NONE) : target.description));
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
                    player.sendMessage(Messages.of(translator, TranslationKey.CLAN_NO_CLAN));
                    break;
                }
                if (args.length < 2) {
                    player.sendMessage(Messages.of(translator, TranslationKey.CLAN_USAGE));
                    break;
                }
                String msg = String.join(" ", Arrays.copyOfRange(args, 1, args.length));
                net.kyori.adventure.text.Component clanMsg = net.kyori.adventure.text.Component.text()
                        .append(net.kyori.adventure.text.Component.text("[Clan] ", net.kyori.adventure.text.format.NamedTextColor.GOLD))
                        .append(net.kyori.adventure.text.Component.text(player.getName() + ": ", net.kyori.adventure.text.format.NamedTextColor.YELLOW))
                        .append(net.kyori.adventure.text.Component.text(msg, net.kyori.adventure.text.format.NamedTextColor.WHITE))
                        .build();
                for (String id : clan.members) {
                    Player mate = onlineMember(id);
                    if (mate != null && mate.isOnline()) {
                        mate.sendMessage(clanMsg);
                    }
                }
                break;
            }
            case "settings":
            case "menu":
                if (dialogs != null && dialogs.useDialogs()) {
                    ClanMenu.show(translator, service, player);
                } else {
                    player.sendMessage(Messages.of(translator, TranslationKey.CLAN_USAGE));
                }
                break;
            default:
                player.sendMessage(Messages.of(translator, TranslationKey.CLAN_USAGE));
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
            case "invite", "kick", "trust", "untrust", "mute", "lookup", "ban", "unban" -> SubcommandHandler.players(args, 1);
            case "ally", "rival" -> args.length == 2
                    ? SubcommandHandler.matching(List.of("add", "remove"), args, 1)
                    : SubcommandHandler.matching(clanNames(), args, 2);
            case "war" -> args.length == 2
                    ? SubcommandHandler.matching(List.of("start", "end"), args, 1)
                    : SubcommandHandler.matching(clanNames(), args, 2);
            case "stats", "roster", "profile", "verify" -> SubcommandHandler.matching(clanNames(), args, 1);
            case "ff", "clanff", "globalff" -> SubcommandHandler.matching(List.of("on", "off"), args, 1);
            case "menu" -> SubcommandHandler.matching(List.of("dialog", "inventory", "auto"), args, 1);
            case "locale" -> SubcommandHandler.matching(List.of("en", "es"), args, 1);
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

    private static Player onlineMember(String id) {
        return MEMBER_ID.matcher(id).matches() ? Bukkit.getPlayer(UUID.fromString(id)) : null;
    }

    private void refreshTab(Player p) {
        if (p == null) return;
        org.bukkit.plugin.Plugin pl = p.getServer().getPluginManager().getPlugin("ZellysNexus");
        if (pl instanceof ZellysNexus nexus && nexus.tab() != null) {
            nexus.tab().refresh(p);
        }
    }

    private void refreshAllTabs() {
        org.bukkit.plugin.Plugin pl = Bukkit.getPluginManager().getPlugin("ZellysNexus");
        if (pl instanceof ZellysNexus nexus && nexus.tab() != null) {
            nexus.tab().refreshAll();
        }
    }
}