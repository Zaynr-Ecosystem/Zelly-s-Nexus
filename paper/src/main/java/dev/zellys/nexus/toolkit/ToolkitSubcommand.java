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
package dev.zellys.nexus.toolkit;

import dev.zellys.nexus.ZellysNexus;
import dev.zellys.nexus.common.translation.TranslationKey;
import dev.zellys.nexus.toolkit.commands.DomainCommands;
import dev.zellys.nexus.text.Messages;
import io.papermc.paper.command.brigadier.BasicCommand;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import java.util.Collection;
import java.util.List;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

public final class ToolkitSubcommand implements BasicCommand {
    private static final String PERMISSION_ADMIN = "zn.toolkit.admin";
    /** Removed toolkit verbs and where they live now (shown instead of "unknown subcommand"). */
    private static final java.util.Map<String, String> MOVED = new java.util.HashMap<>();

    static {
        for (String v : new String[] {"warp", "setwarp", "delwarp", "warps", "warpinfo"}) {
            MOVED.put(v, "/zn warps");
        }
        for (String v : new String[] {"jail", "unjail", "togglejail", "jails", "jailedplayers", "setjail", "deljail"}) {
            MOVED.put(v, "/zn jail");
        }
        for (String v : new String[] {"banip", "tempban", "tempbanip"}) {
            MOVED.put(v, "/zn ban <player|ip> [duration] [reason] [--ip]");
        }
        MOVED.put("unbanip", "/zn toolkit unban <ip>");
        MOVED.put("tpo", "/zn toolkit tp");
        MOVED.put("tpohere", "/zn toolkit tphere");
        MOVED.put("tpoffline", "/zn toolkit tp");
        MOVED.put("tpaall", "/zn toolkit tpall");
        for (String v : new String[] {"gma", "gmc", "gms", "gmsp"}) {
            MOVED.put(v, "/zn toolkit gamemode <mode>");
        }
        for (String v : new String[] {"kill", "give", "spawnmob", "gc", "me", "potion", "thunder", "list"}) {
            MOVED.put(v, "/" + (v.equals("list") ? "list" : v.equals("gc") ? "tps" : v.equals("thunder") ? "weather thunder" : v));
        }
        for (String v : new String[] {"help", "info"}) {
            MOVED.put(v, "/zn help");
        }
        MOVED.put("itemname", "/zn itemedit");
        MOVED.put("itemlore", "/zn itemedit");
        for (String v : new String[] {"grindstone", "smithingtable", "loom", "stonecutter", "cartographytable"}) {
            MOVED.put(v, "/zn toolkit table " + v.replace("table", ""));
        }
        MOVED.put("powertoollist", "/zn toolkit powertool list");
        MOVED.put("powertooltoggle", "/zn toolkit powertool toggle");
        for (String v : new String[] {"burn", "extinguish", "lightning", "ice", "rest", "suicide", "customtext",
                "tree", "bigtree", "firework", "antioch", "beezooka", "fireball", "kittycannon", "rtoggle"}) {
            MOVED.put(v, "/zn help");
        }
    }

    private final ZellysNexus plugin;
    private final ToolkitData data;
    private final List<DomainCommands> domains;

    public ToolkitSubcommand(ZellysNexus plugin, ToolkitData data, List<DomainCommands> domains) {
        this.plugin = plugin;
        this.data = data;
        this.domains = List.copyOf(domains);
    }

    public List<DomainCommands> domains() {
        return domains;
    }

    public DomainCommands domainOf(String action) {
        for (DomainCommands domain : domains) {
            if (domain.handler(action) != null) {
                return domain;
            }
        }
        return null;
    }

    @Override
    public String permission() {
        return PERMISSION_ADMIN;
    }

    @Override
    public boolean canUse(CommandSender sender) {
        return sender != null && (sender.hasPermission("zn.admin") || sender.hasPermission(PERMISSION_ADMIN));
    }

    public boolean canUseAction(CommandSender sender, String action) {
        if (sender == null || action == null) {
            return false;
        }
        if (canUse(sender)) {
            return true;
        }
        DomainCommands domain = domainOf(action);
        return domain != null && domain.hasPermission(sender, action);
    }

    @Override
    public void execute(CommandSourceStack source, String[] args) {
        CommandSender sender = source.getSender();
        if (args.length == 0 || args[0].equalsIgnoreCase("menu")) {
            if (!canUse(sender)) {
                Messages.send(sender, domains.getFirst().translator(), TranslationKey.CMD_NO_PERMISSION);
                return;
            }
            if (sender instanceof Player player && plugin != null && plugin.dialogs() != null && plugin.dialogs().useDialogs()) {
                dev.zellys.nexus.dialog.ToolkitDialog.show(plugin, player, dev.zellys.nexus.dialog.DialogOrigin.NONE);
                return;
            }
            Messages.send(sender, domains.getFirst().translator(), TranslationKey.TOOLKIT_USAGE);
            return;
        }
        DomainCommands domain = domainOf(args[0]);
        if (domain == null) {
            if (!canUse(sender)) {
                Messages.send(sender, domains.getFirst().translator(), TranslationKey.CMD_NO_PERMISSION);
                return;
            }
            String moved = MOVED.get(args[0].toLowerCase());
            if (moved != null) {
                Messages.send(sender, domains.getFirst().translator(), TranslationKey.CMD_MOVED, "/zn toolkit " + args[0].toLowerCase(), moved);
                return;
            }
            Messages.send(sender, domains.getFirst().translator(), TranslationKey.CMD_UNKNOWN_SUB, args[0].toLowerCase());
            return;
        }
        if (!canUseAction(sender, args[0])) {
            Messages.send(sender, domains.getFirst().translator(), TranslationKey.CMD_NO_PERMISSION);
            return;
        }
        domain.execute(source, args);
    }

    @Override
    public Collection<String> suggest(CommandSourceStack source, String[] args) {
        CommandSender sender = source.getSender();
        if (args.length <= 1) {
            boolean clientmodActive = plugin != null
                    ? plugin.isClientModActive()
                    : dev.zellys.nexus.integration.ClientModBridge.currentEnvironment(null).isClientModActive();
            return java.util.stream.Stream.concat(
                            domains.stream().flatMap(domain -> domain.suggest(source, args).stream()),
                            canUse(sender) && (args.length == 0 || "menu".startsWith(args[0].toLowerCase(java.util.Locale.ROOT)))
                                    ? java.util.stream.Stream.of("menu") : java.util.stream.Stream.<String>empty())
                    .filter(sub -> clientmodActive || !"prank".equalsIgnoreCase(sub))
                    .filter(sub -> canUseAction(sender, sub))
                    .sorted()
                    .toList();
        }
        if (!canUseAction(sender, args[0])) {
            return List.of();
        }
        DomainCommands domain = domainOf(args[0]);
        return domain != null ? domain.suggest(source, args) : List.of();
    }
}
