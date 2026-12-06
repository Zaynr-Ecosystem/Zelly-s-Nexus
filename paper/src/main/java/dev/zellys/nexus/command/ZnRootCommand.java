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
package dev.zellys.nexus.command;

import com.mojang.brigadier.exceptions.CommandSyntaxException;
import dev.zellys.nexus.common.translation.TranslationKey;
import dev.zellys.nexus.common.translation.Translator;
import dev.zellys.nexus.config.NexusConfig;
import dev.zellys.nexus.text.Messages;
import dev.zellys.nexus.toolkit.ToolkitSubcommand;
import io.papermc.paper.command.brigadier.BasicCommand;
import io.papermc.paper.command.brigadier.CommandSourceStack;

import java.util.Arrays;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Predicate;
import java.util.stream.Collectors;

import org.bukkit.command.CommandSender;
import net.kyori.adventure.text.Component;
import org.bukkit.entity.Player;
import dev.zellys.nexus.menu.MenuOpener;

public final class ZnRootCommand implements BasicCommand {

    private static final Map<String, String> MODULE_ALIASES = Map.ofEntries(
            Map.entry("ban", "toolkit"),
            Map.entry("prank", "toolkit"),
            Map.entry("balance", "economy"),
            Map.entry("pay", "economy"),
            Map.entry("baltop", "economy"),
            Map.entry("eco", "economy"),
            Map.entry("trade", "trades")
    );

    private static final Set<String> TOOLKIT_CONVENIENCE = Set.of(
            "back", "spawn", "setspawn", "rtp", "settpr", "top", "bottom", "jump",
            "tpa", "tpahere", "tpaccept", "tpdeny", "tpall", "tp", "tphere",
            "tpo", "tpohere", "tppos", "tptoggle", "tpauto", "tpoffline", "world",
            "heal", "feed", "fly", "god", "speed", "hat", "near", "repair", "compass",
            "workbench", "enderchest", "disposal", "anvil",
            "grindstone", "smithingtable", "loom", "stonecutter",
            "kit", "kits", "createkit", "editkit", "delkit", "kitreset",
            "broadcast", "rules", "motd",
            "ban", "banip", "tempban", "tempbanip", "unban", "unbanip",
            "kick", "kickall", "mute", "unmute", "kill", "burn", "extinguish", "lightning",
            "whois", "suspend", "unsuspend", "nuke", "removeentities",
            "jail", "unjail", "togglejail", "jails", "jailedplayers", "setjail", "deljail", "sudo",
            "me", "msg", "reply", "msgtoggle", "rtoggle",
            "ping", "playtime", "potion", "prank", "ptime", "pweather",
            "realname", "nick", "rest", "seen", "socialspy", "suicide", "vanish",
            "time", "weather", "gc", "thunder", "firework", "tree", "bigtree", "spawnmob",
            "item", "give", "more", "skull", "break"
    );

    private final dev.zellys.nexus.ZellysNexus plugin;
    private Translator translator;
    private final Map<String, ModuleInfo> modules = new HashMap<>();
    private final MenuRegistry menuRegistry = new MenuRegistry();
    private final LoginGate loginGate = new LoginGate();
    private ToolkitSubcommand toolkitCommand;

    public LoginGate loginGate() {
        return loginGate;
    }

    public MenuRegistry menuRegistry() {
        return menuRegistry;
    }

    public Map<String, ModuleInfo> modules() {
        return Collections.unmodifiableMap(modules);
    }

    public ZnRootCommand(Translator translator) {
        this(null, translator);
    }

    public ZnRootCommand(dev.zellys.nexus.ZellysNexus plugin, Translator translator) {
        this.plugin = plugin;
        this.translator = translator;
    }

    public void updateTranslator(Translator translator) {
        this.translator = translator;
    }

    public void register(String module, String alias, ModuleHandler handler) {
        register(module, alias, null, null, handler);
    }

    public void register(String module, String alias, String permission, TranslationKey descriptionKey, ModuleHandler handler) {
        ModuleInfo info = new ModuleInfo(module, alias, holds(permission), descriptionKey, true, false, handler);
        modules.put(module.toLowerCase(), info);
    }

    public void unregister(String module) {
        if (module == null) {
            return;
        }
        String modLower = module.toLowerCase();
        if ("toolkit".equals(modLower)) {
            this.toolkitCommand = null;
        }
        modules.remove(modLower);
        modules.entrySet().removeIf(e -> e.getValue().module().equalsIgnoreCase(modLower));
    }

    public void registerHandler(String module, String alias, SubcommandHandler handler) {
        registerHandler(module, alias, handler.permission(), null, handler);
    }

    public void registerHandler(String module, String alias, TranslationKey descriptionKey, SubcommandHandler handler) {
        registerHandler(module, alias, handler.permission(), descriptionKey, handler);
    }

    public void registerHandler(String module, String alias, String permission, TranslationKey descriptionKey, SubcommandHandler handler) {
        Predicate<CommandSender> access = permission == null || permission.isBlank() || permission.equals(handler.permission())
                ? handler::canUse
                : holds(permission);
        ModuleInfo info = new ModuleInfo(module, alias, access, descriptionKey, handler.allowConsole(), handler.openBeforeLogin(), new ModuleHandler() {
            @Override
            public void execute(CommandSourceStack source, String[] args) {
                handler.execute(source, args);
            }

            @Override
            public Collection<String> suggest(CommandSourceStack source, String[] args) {
                return handler.suggest(source, args);
            }
        });
        modules.put(module.toLowerCase(), info);
    }

    public void registerCommand(String module, String alias, BasicCommand command) {
        registerCommand(module, alias, command.permission(), null, command);
    }

    public void registerCommand(String module, String alias, String permission, TranslationKey descriptionKey, BasicCommand command) {
        if (command instanceof ToolkitSubcommand toolkit) {
            this.toolkitCommand = toolkit;
        }
        Predicate<CommandSender> access = permission == null || permission.isBlank() || permission.equals(command.permission())
                ? command::canUse
                : holds(permission);
        ModuleInfo info = new ModuleInfo(module, alias, access, descriptionKey, true, false, new ModuleHandler() {
            @Override
            public void execute(CommandSourceStack source, String[] args) throws CommandSyntaxException {
                command.execute(source, args);
            }

            @Override
            public Collection<String> suggest(CommandSourceStack source, String[] args) {
                return command.suggest(source, args);
            }
        });
        modules.put(module.toLowerCase(), info);
    }

    @Override
    public void execute(CommandSourceStack source, String[] args) throws CommandSyntaxException {
        if (source.getSender() instanceof Player player) {
            dev.zellys.nexus.dialog.DialogNavigation.forget(player);
        }
        if (loginGate.blocks(source.getSender()) && (args.length == 0 || args[0].equalsIgnoreCase("menu") || args[0].equalsIgnoreCase("user"))) {
            loginGate.prompt((Player) source.getSender());
            return;
        }

        if (args.length == 0) {
            if (source.getSender() instanceof Player player) {
                if (plugin != null && useMenus(plugin)) {
                    MenuOpener.openUserMenu(plugin, player);
                } else {
                    sendHelp(source);
                }
                return;
            }
            sendHelp(source);
            return;
        }

        if (args[0].equalsIgnoreCase("menu") || args[0].equalsIgnoreCase("user")) {
            if (source.getSender() instanceof Player player) {
                if (plugin != null) {
                    MenuOpener.openUserMenu(plugin, player);
                } else {
                    sendHelp(source);
                }
                return;
            }
            sendHelp(source);
            return;
        }

        if (args[0].equalsIgnoreCase("help")) {
            sendHelp(source);
            return;
        }

        if (args[0].equalsIgnoreCase("about")) {
            if (loginGate.blocks(source.getSender())) {
                Messages.send(source.getSender(), translator, TranslationKey.AUTH_NEED_LOGIN);
                return;
            }
            about(source.getSender());
            return;
        }

        if (args[0].equalsIgnoreCase("players")) {
            players(source.getSender(), args);
            return;
        }

        if (args[0].equalsIgnoreCase("reload")) {
            if (loginGate.blocks(source.getSender())) {
                Messages.send(source.getSender(), translator, TranslationKey.AUTH_NEED_LOGIN);
                return;
            }
            if (!source.getSender().hasPermission("zn.admin")) {
                adminDenied(source.getSender(), "reload");
                return;
            }
            if (plugin != null) {
                plugin.reloadConfiguration();
            }
            Messages.send(source.getSender(), translator, TranslationKey.CMD_RELOAD_DONE);
            return;
        }

        if (args[0].equalsIgnoreCase("admin")) {
            if (loginGate.blocks(source.getSender())) {
                Messages.send(source.getSender(), translator, TranslationKey.AUTH_NEED_LOGIN);
                return;
            }
            if (!source.getSender().hasPermission("zn.admin")) {
                adminDenied(source.getSender(), "admin");
                return;
            }
            if (args.length > 1) {
                String targetSub = args[1].toLowerCase();
                ModuleInfo targetMod = modules.get(targetSub);
                if (targetMod != null) {
                    String[] forwarded = Arrays.copyOfRange(args, 2, args.length);
                    targetMod.handler().execute(source, forwarded);
                    return;
                }
            }
            if (source.getSender() instanceof Player player) {
                if (plugin != null) {
                    MenuOpener.openAdminMenu(plugin, player);
                } else {
                    sendHelp(source);
                }
                return;
            }
            sendHelp(source);
            return;
        }

        String sub = args[0].toLowerCase();
        ModuleInfo info = modules.get(sub);

        if (info == null) {
            if (TOOLKIT_CONVENIENCE.contains(sub)) {
                ModuleInfo toolkit = modules.get("toolkit");
                if (toolkit != null) {
                    if (loginGate.blocks(source.getSender())) {
                        Messages.send(source.getSender(), translator, TranslationKey.AUTH_NEED_LOGIN);
                        return;
                    }
                    boolean allowed = toolkitCommand != null
                            ? toolkitCommand.canUseAction(source.getSender(), sub)
                            : toolkit.access().test(source.getSender());
                    if (!allowed) {
                        Messages.send(source.getSender(), translator, TranslationKey.CMD_NO_PERMISSION);
                        return;
                    }
                    if (!toolkit.allowConsole() && !(source.getSender() instanceof Player)) {
                        Messages.send(source.getSender(), translator, TranslationKey.CMD_PLAYER_ONLY);
                        return;
                    }
                    toolkit.handler().execute(source, args);
                    return;
                }
            }

            String disabledModule = disabledModule(sub);
            if (disabledModule != null) {
                Messages.send(source.getSender(), translator, TranslationKey.CMD_MODULE_DISABLED, translator.getModuleTitle(disabledModule));
            } else if (sub.equalsIgnoreCase("whitelist") || sub.equalsIgnoreCase("thor")) {
                Messages.send(source.getSender(), translator, TranslationKey.CMD_MOVED, "/zn " + sub.toLowerCase(),
                        sub.equalsIgnoreCase("whitelist") ? "/whitelist" : "/weather thunder or /summon lightning_bolt");
            } else {
                Messages.send(source.getSender(), translator, TranslationKey.CMD_UNKNOWN_SUB, sub);
            }
            return;
        }

        if (!info.openBeforeLogin() && loginGate.blocks(source.getSender())) {
            Messages.send(source.getSender(), translator, TranslationKey.AUTH_NEED_LOGIN);
            return;
        }

        if (!info.access().test(source.getSender())) {
            if (ADMIN_VERBS.contains(sub)) {
                adminDenied(source.getSender(), sub);
            } else {
                Messages.send(source.getSender(), translator, TranslationKey.CMD_NO_PERMISSION);
            }
            return;
        }

        if (!info.allowConsole() && !(source.getSender() instanceof Player)) {
            Messages.send(source.getSender(), translator, TranslationKey.CMD_PLAYER_ONLY);
            return;
        }

        String[] subArgs = Arrays.copyOfRange(args, 1, args.length);
        if (subArgs.length == 1 && subArgs[0].equalsIgnoreCase("help") && !advertises(info, source, "help")) {
            moduleHelp(source.getSender(), info);
            return;
        }
        if (subArgs.length == 0 && source.getSender() instanceof Player && advertises(info, source, "menu")) {
            subArgs = new String[] {"menu"};
        }
        info.handler().execute(source, subArgs);
    }

    /** {@code /zn players [name]}: the players section; the console gets the online names. */
    private void players(CommandSender sender, String[] args) {
        if (loginGate.blocks(sender)) {
            Messages.send(sender, translator, TranslationKey.AUTH_NEED_LOGIN);
            return;
        }
        if (plugin != null && sender instanceof Player player) {
            if (args.length > 1) {
                dev.zellys.nexus.dialog.PlayersDialog.showTarget(plugin, player, args[1],
                        () -> dev.zellys.nexus.dialog.PlayersDialog.show(plugin, player, dev.zellys.nexus.dialog.DialogOrigin.NONE));
            } else {
                dev.zellys.nexus.dialog.PlayersDialog.show(plugin, player, dev.zellys.nexus.dialog.DialogOrigin.NONE);
            }
            return;
        }
        String names = org.bukkit.Bukkit.getServer() == null ? "" : org.bukkit.Bukkit.getOnlinePlayers().stream()
                .map(Player::getName).sorted(String.CASE_INSENSITIVE_ORDER).collect(Collectors.joining(", "));
        Messages.send(sender, translator, TranslationKey.PLAYERS_CONSOLE, names.isEmpty() ? "-" : names);
    }

    /** Root verbs that open or change the administration: without {@code zn.admin} the reply names it. */
    static final Set<String> ADMIN_VERBS = Set.of("admin", "config", "reload");

    private void adminDenied(CommandSender sender, String verb) {
        Messages.send(sender, translator, TranslationKey.CMD_ADMIN_REQUIRES, "/zn " + verb, "zn.admin");
    }

    private static boolean advertises(ModuleInfo info, CommandSourceStack source, String verb) {
        try {
            Collection<String> suggestions = info.handler().suggest(source, new String[] {""});
            return suggestions != null && suggestions.stream().anyMatch(verb::equalsIgnoreCase);
        } catch (RuntimeException e) {
            return false;
        }
    }

    /** The About dialog for players when menus can be shown; otherwise version, server and dialog availability in chat. */
    private void about(CommandSender sender) {
        boolean dialogApi = dev.zellys.nexus.dialog.DialogBridgeFactory.isPaperDialogAvailable();
        if (dialogApi && sender instanceof Player player && plugin != null && plugin.config() != null && plugin.config().dialogs()) {
            dev.zellys.nexus.dialog.AboutDialog.show(plugin, player, dev.zellys.nexus.dialog.DialogOrigin.NONE);
            return;
        }
        if (plugin != null) {
            Messages.send(sender, translator, TranslationKey.ABOUT_PLUGIN_VERSION, plugin.getPluginMeta().getVersion());
            Messages.send(sender, translator, TranslationKey.ABOUT_SERVER, org.bukkit.Bukkit.getName(), org.bukkit.Bukkit.getVersion());
        }
        Messages.send(sender, translator, dialogApi ? TranslationKey.ABOUT_DIALOGS_AVAILABLE : TranslationKey.ABOUT_DIALOGS_MISSING);
    }

    /** {@code /zn <module> help}: what the module is, its usage and an example, all from the language files. */
    private void moduleHelp(CommandSender sender, ModuleInfo info) {
        String module = info.module().toLowerCase();
        sender.sendMessage(Messages.prefixed(Component.text(translator.getHelp("module_help_title").replace("%s", module), net.kyori.adventure.text.format.TextColor.color(0xF2F2F2))));
        String what = translator.getHelp("cmd_" + module);
        if (!what.isBlank()) {
            sender.sendMessage(Component.text(" " + what, net.kyori.adventure.text.format.TextColor.color(0xB0B0B8)));
        }
        String usage = translator.getHelp("usage_" + module);
        if (!usage.isBlank()) {
            sender.sendMessage(Component.text(" " + translator.getHelp("module_help_usage") + " " + usage, net.kyori.adventure.text.format.TextColor.color(0x8FEDB7)));
        }
        String example = translator.getHelp("example_" + module);
        if (!example.isBlank()) {
            sender.sendMessage(Component.text(" " + translator.getHelp("module_help_example") + " " + example, net.kyori.adventure.text.format.TextColor.color(0xFFD28A)));
        }
        if (sender instanceof Player) {
            sender.sendMessage(Component.text(" " + translator.getHelp("module_help_menu").replace("%s", module), net.kyori.adventure.text.format.TextColor.color(0xB0B0B8)));
        }
    }

    @Override
    public Collection<String> suggest(CommandSourceStack source, String[] args) {
        boolean pending = loginGate.blocks(source.getSender());
        if (args.length <= 1) {
            String prefix = args.length == 1 ? args[0].toLowerCase() : "";
            if (!pending && menusOn() && source.getSender() instanceof Player) {
                // BlockProt Reloaded model: with use-menus on a player sees only user (and admin for staff).
                List<String> only = new java.util.ArrayList<>();
                if ("user".startsWith(prefix)) {
                    only.add("user");
                }
                if ("admin".startsWith(prefix) && source.getSender().hasPermission("zn.admin")) {
                    only.add("admin");
                }
                return only;
            }
            List<String> list = modules.values().stream()
                    .filter(info -> (info.openBeforeLogin() || !pending)
                            && info.access().test(source.getSender())
                            && (info.allowConsole() || source.getSender() instanceof Player)
                            && (!CLIENTMOD_ONLY.contains(info.module()) || (plugin != null && plugin.isClientModActive())))
                    .map(ModuleInfo::module)
                    .distinct()
                    .filter(name -> !name.equals("eco") && name.startsWith(prefix))
                    .collect(Collectors.toList());
            if (!pending && "reload".startsWith(prefix) && source.getSender().hasPermission("zn.admin")) {
                list.add("reload");
            }

            if (!pending && "about".startsWith(prefix)) {
                list.add("about");
            }
            if (!pending && "players".startsWith(prefix)) {
                list.add("players");
            }
            if (!pending && "help".startsWith(prefix)) {
                list.add("help");
            }
            return list.stream().distinct().sorted().toList();
        }

        if (args.length == 2 && args[0].equalsIgnoreCase("admin")) {
            String prefix = args[1].toLowerCase();
            return List.of("config", "debug", "menu").stream()
                    .filter(s -> s.startsWith(prefix))
                    .toList();
        }

        if (args.length == 2 && args[0].equalsIgnoreCase("menu")) {
            return List.of();
        }

        if (args.length == 2 && args[0].equalsIgnoreCase("help")) {
            String prefix = args[1].toLowerCase();
            return modules.values().stream()
                    .filter(info -> (info.openBeforeLogin() || !pending)
                            && info.access().test(source.getSender())
                            && (info.allowConsole() || source.getSender() instanceof Player))
                    .map(ModuleInfo::module)
                    .distinct()
                    .filter(name -> !name.equals("eco") && name.startsWith(prefix))
                    .sorted()
                    .toList();
        }

        String sub = args[0].toLowerCase();
        ModuleInfo info = modules.get(sub);

        if (info == null && sub.equals("players")) {
            return args.length == 2 && !pending ? SubcommandHandler.players(args, 1) : List.of();
        }

        if (info == null) {
            if (TOOLKIT_CONVENIENCE.contains(sub)) {
                ModuleInfo toolkit = modules.get("toolkit");
                if (toolkit != null && (toolkit.openBeforeLogin() || !pending)) {
                    boolean allowed = toolkitCommand != null
                            ? toolkitCommand.canUseAction(source.getSender(), sub)
                            : toolkit.access().test(source.getSender());
                    if (allowed) {
                        return toolkit.handler().suggest(source, args);
                    }
                }
            }
        }

        if (info != null
                && (info.openBeforeLogin() || !pending)
                && info.access().test(source.getSender())
                && (info.allowConsole() || source.getSender() instanceof Player)) {
            String[] subArgs = Arrays.copyOfRange(args, 1, args.length);
            Collection<String> res = info.handler().suggest(source, subArgs);
            return res != null ? res : List.of();
        }

        return List.of();
    }

    private boolean menusOn() {
        return plugin != null && useMenus(plugin);
    }

    /** {@code use-menus} (default true) decides what the bare {@code /zn} does. */
    static boolean useMenus(dev.zellys.nexus.ZellysNexus plugin) {
        try {
            return plugin.getConfig().getBoolean("use-menus", true);
        } catch (RuntimeException e) {
            return true;
        }
    }

    /** Root verbs that never show in tab completion unless Client mod mode is on. */
    static final java.util.Set<String> CLIENTMOD_ONLY = java.util.Set.of("prank", "clientmod");
    private static final java.util.Set<String> HELP_HIDDEN = java.util.Set.of("prank", "clientmod", "import", "updater");
    private static final java.util.Set<String> HELP_ADMIN = java.util.Set.of("ban", "jail", "antibot", "motd", "join", "tab",
            "integrations", "inventory", "itemedit", "servercontrol", "debug", "config", "recommended", "eco", "screens", "messages");

    private void sendHelp(CommandSourceStack source) {
        CommandSender sender = source.getSender();
        boolean pending = loginGate.blocks(sender);
        java.util.TreeSet<String> player = new java.util.TreeSet<>();
        java.util.TreeSet<String> admin = new java.util.TreeSet<>();
        for (ModuleInfo info : modules.values().stream().distinct().toList()) {
            String name = info.module().toLowerCase();
            if (HELP_HIDDEN.contains(name) || !(info.openBeforeLogin() || !pending)
                    || !info.access().test(sender) || !(info.allowConsole() || sender instanceof Player)) {
                continue;
            }
            (HELP_ADMIN.contains(name) ? admin : player).add(name);
        }
        if (!pending && sender.hasPermission("zn.admin")) {
            admin.add("reload");
        }
        if (!pending) {
            player.add("about");
            player.add("players");
        }
        if (menusOn() && sender instanceof Player) {
            player.clear();
            admin.clear();
            if (!pending) {
                player.add("user");
                if (sender.hasPermission("zn.admin")) {
                    admin.add("admin");
                }
            }
        }
        sender.sendMessage(Messages.prefixed(Component.text(translator.get(TranslationKey.CMD_HELP_HEADER), net.kyori.adventure.text.format.TextColor.color(0xF2F2F2))));
        helpGroup(sender, translator.getHelp("player"), net.kyori.adventure.text.format.TextColor.color(0x8FEDB7), player);
        helpGroup(sender, translator.getHelp("admin"), net.kyori.adventure.text.format.TextColor.color(0xFFB38A), admin);
        sender.sendMessage(Component.text(translator.getHelp("footer"), net.kyori.adventure.text.format.TextColor.color(0xB0B0B8)));
    }

    private void helpGroup(CommandSender sender, String title, net.kyori.adventure.text.format.TextColor color, java.util.Collection<String> names) {
        if (names.isEmpty()) {
            return;
        }
        sender.sendMessage(Component.text(title, color, net.kyori.adventure.text.format.TextDecoration.BOLD));
        for (String name : names) {
            String command = "/zn " + name;
            String desc = name.equals("menu") ? translator.get(TranslationKey.CMD_MENU_DESC) : translator.getHelp("cmd_" + name);
            if (desc.isBlank()) {
                desc = translator.getModuleDescription(name);
            }
            sender.sendMessage(Component.text("  " + command, net.kyori.adventure.text.format.TextColor.color(0x8FD3FF))
                    .clickEvent(net.kyori.adventure.text.event.ClickEvent.runCommand(command))
                    .hoverEvent(net.kyori.adventure.text.event.HoverEvent.showText(Component.text(String.format(translator.getHelp("click"), command))))
                    .append(Component.text(desc.isBlank() ? "" : " - " + desc, net.kyori.adventure.text.format.TextColor.color(0xB0B0B8))
                            .clickEvent(null).hoverEvent(null)));
        }
    }

    @FunctionalInterface
    public interface ModuleHandler {
        void execute(CommandSourceStack source, String[] args) throws CommandSyntaxException;

        default Collection<String> suggest(CommandSourceStack source, String[] args) {
            return List.of();
        }
    }

    private String disabledModule(String sub) {
        if (plugin == null) {
            return null;
        }
        String module = moduleFor(sub);
        if (module == null) {
            return null;
        }
        if (!plugin.isModuleEnabled(module)) {
            return module;
        }
        return null;
    }

    public static String moduleFor(String sub) {
        String module = MODULE_ALIASES.get(sub);
        if (module != null) {
            return module;
        }
        if (NexusConfig.MODULE_IDS.contains(sub)) {
            return sub;
        }
        if (TOOLKIT_CONVENIENCE.contains(sub)) {
            return "toolkit";
        }
        return null;
    }

    private static Predicate<CommandSender> holds(String permission) {
        return sender -> permission == null || permission.isBlank() || sender.hasPermission(permission);
    }

    public record ModuleInfo(String module, String alias, Predicate<CommandSender> access, TranslationKey descriptionKey, boolean allowConsole, boolean openBeforeLogin, ModuleHandler handler) {
    }
}
