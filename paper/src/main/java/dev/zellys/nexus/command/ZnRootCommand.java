/*
 * Copyright (c) 2026 Zar
 *
 * This file is part of Zelly's Nexus <https://github.com/Zaynr-Ecosystem/Zelly-s-Nexus>.
 *
 * Zelly's Nexus is licensed under the PolyForm Noncommercial License 1.0.0,
 * plus this project's additional terms. Both are included in full in the
 * LICENSE file at the root of this repository.
 *
 * You may view, study, and modify this file for any noncommercial purpose.
 * You may not use it, or any modified version of it, for commercial purposes,
 * in a closed-source product, or for passive monetization. See LICENSE for
 * the complete terms, including the rules on forks and independent projects.
 */
package dev.zellys.nexus.command;

import com.mojang.brigadier.exceptions.CommandSyntaxException;
import dev.zellys.nexus.common.translation.TranslationKey;
import dev.zellys.nexus.common.translation.Translator;
import dev.zellys.nexus.config.NexusConfig;
import dev.zellys.nexus.text.Messages;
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

import dev.zellys.nexus.dialog.DialogManager;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import dev.zellys.nexus.menu.MenuOpener;

public final class ZnRootCommand implements BasicCommand {

    private static final Map<String, String> MODULE_ALIASES = Map.ofEntries(
            Map.entry("a", "auth"),
            Map.entry("ab", "antibot"),
            Map.entry("c", "chat"),
            Map.entry("clan", "clans"),
            Map.entry("dbg", "debug"),
            Map.entry("home", "homes"),
            Map.entry("ie", "itemedit"),
            Map.entry("int", "integrations"),
            Map.entry("inv", "inventory"),
            Map.entry("sc", "servercontrol"),
            Map.entry("t", "tab"),
            Map.entry("tools", "toolkit"),
            Map.entry("update", "updater"),
            Map.entry("warp", "warps"),
            Map.entry("wl", "whitelist"),
            Map.entry("ban", "toolkit"),
            Map.entry("prank", "toolkit"),
            Map.entry("pranks", "toolkit")
    );

    private static final Set<String> TOOLKIT_CONVENIENCE = Set.of(
            "back", "spawn", "setspawn", "rtp", "tpr", "settpr", "top", "bottom", "jump",
            "tpa", "tpahere", "tpaccept", "tpdeny", "tpcancel", "tpall", "tp", "tphere",
            "tpo", "tpohere", "tppos", "tptoggle", "tpauto", "tpoffline", "world",
            "heal", "feed", "fly", "god", "speed", "hat", "near", "repair", "compass",
            "workbench", "craft", "enderchest", "ec", "disposal", "trash", "anvil",
            "grindstone", "smithingtable", "cartography", "loom", "stonecutter",
            "kit", "kits", "createkit", "delkit", "kitreset", "kitpreview",
            "broadcast", "clearchat", "rules", "motd",
            "ban", "banip", "tempban", "tempbanip", "unban", "unbanip",
            "kick", "kickall", "mute", "unmute", "kill", "burn", "extinguish", "lightning",
            "whois", "suspend", "unsuspend", "nuke", "removeentities",
            "jail", "unjail", "togglejail", "jails", "jailedplayers", "setjail", "deljail", "sudo",
            "me", "msg", "message", "tell", "w", "reply", "r", "msgtoggle", "rtoggle",
            "ping", "playtime", "potion", "prank", "ptime", "pweather",
            "realname", "nickname", "nick", "rest", "seen", "socialspy", "suicide", "vanish", "v",
            "time", "weather", "gc", "thunder", "firework", "tree", "bigtree", "spawnmob",
            "item", "i", "give", "more", "enchant", "lore", "rename", "durability", "skull", "break"
    );

    private final dev.zellys.nexus.ZellysNexus plugin;
    private Translator translator;
    private final DialogManager dialogs;
    private final Map<String, ModuleInfo> modules = new HashMap<>();
    private final MenuRegistry menuRegistry = new MenuRegistry();
    private final LoginGate loginGate = new LoginGate();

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
        this(null, translator, null);
    }

    public ZnRootCommand(Translator translator, DialogManager dialogs) {
        this(null, translator, dialogs);
    }

    public ZnRootCommand(dev.zellys.nexus.ZellysNexus plugin, Translator translator, DialogManager dialogs) {
        this.plugin = plugin;
        this.translator = translator;
        this.dialogs = dialogs;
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
        if (alias != null && !alias.isEmpty()) {
            modules.put(alias.toLowerCase(), info);
        }
    }

    public void unregister(String module) {
        if (module == null) {
            return;
        }
        String modLower = module.toLowerCase();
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
        if (alias != null && !alias.isEmpty()) {
            modules.put(alias.toLowerCase(), info);
        }
    }

    public void registerCommand(String module, String alias, BasicCommand command) {
        registerCommand(module, alias, command.permission(), null, command);
    }

    public void registerCommand(String module, String alias, String permission, TranslationKey descriptionKey, BasicCommand command) {
        register(module, alias, permission, descriptionKey, new ModuleHandler() {
            @Override
            public void execute(CommandSourceStack source, String[] args) throws CommandSyntaxException {
                command.execute(source, args);
            }

            @Override
            public Collection<String> suggest(CommandSourceStack source, String[] args) {
                return command.suggest(source, args);
            }
        });
    }

    @Override
    public void execute(CommandSourceStack source, String[] args) throws CommandSyntaxException {
        if (loginGate.blocks(source.getSender()) && (args.length == 0 || args[0].equalsIgnoreCase("menu") || args[0].equalsIgnoreCase("user"))) {
            loginGate.prompt((Player) source.getSender());
            return;
        }

        if (args.length == 0) {
            if (source.getSender() instanceof Player player) {
                if (plugin != null) {
                    MenuOpener.openUserMenu(plugin, player, null);
                } else if (dialogs != null && dialogs.useDialogs()) {
                    RootMenu.show(translator, menuRegistry, player);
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
                String explicit = args.length > 1 ? args[1] : null;
                if (plugin != null) {
                    MenuOpener.openUserMenu(plugin, player, explicit);
                } else if (dialogs != null && dialogs.useDialogs()) {
                    RootMenu.show(translator, menuRegistry, player);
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

        if (args[0].equalsIgnoreCase("reload")) {
            if (loginGate.blocks(source.getSender())) {
                source.getSender().sendMessage(Messages.of(translator, TranslationKey.AUTH_NEED_LOGIN));
                return;
            }
            if (!source.getSender().hasPermission("zn.admin")) {
                source.getSender().sendMessage(Messages.of(translator, TranslationKey.CMD_NO_PERMISSION));
                return;
            }
            boolean restartNeeded = plugin != null && plugin.reloadConfiguration();
            source.getSender().sendMessage(Messages.of(translator, restartNeeded ? TranslationKey.CMD_RELOAD_RESTART_NEEDED : TranslationKey.CMD_RELOAD_DONE));
            return;
        }

        if (args[0].equalsIgnoreCase("admin")) {
            if (loginGate.blocks(source.getSender())) {
                source.getSender().sendMessage(Messages.of(translator, TranslationKey.AUTH_NEED_LOGIN));
                return;
            }
            if (!source.getSender().hasPermission("zn.admin")) {
                source.getSender().sendMessage(Messages.of(translator, TranslationKey.CMD_NO_PERMISSION));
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
                String explicit = args.length > 1 ? args[1] : null;
                if (plugin != null) {
                    MenuOpener.openAdminMenu(plugin, player, explicit);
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
            if ("sethome".equals(sub) || "delhome".equals(sub)) {
                ModuleInfo homes = modules.get("homes");
                if (homes != null) {
                    if (loginGate.blocks(source.getSender())) {
                        source.getSender().sendMessage(Messages.of(translator, TranslationKey.AUTH_NEED_LOGIN));
                        return;
                    }
                    if (!homes.access().test(source.getSender())) {
                        source.getSender().sendMessage(Messages.of(translator, TranslationKey.CMD_NO_PERMISSION));
                        return;
                    }
                    if (!homes.allowConsole() && !(source.getSender() instanceof Player)) {
                        source.getSender().sendMessage(Messages.of(translator, TranslationKey.CMD_PLAYER_ONLY));
                        return;
                    }
                    String action = "sethome".equals(sub) ? "set" : "del";
                    String[] forwarded = new String[args.length];
                    forwarded[0] = action;
                    System.arraycopy(args, 1, forwarded, 1, args.length - 1);
                    homes.handler().execute(source, forwarded);
                    return;
                }
            } else if ("login".equals(sub) || "register".equals(sub) || "l".equals(sub) || "reg".equals(sub)
                    || "changepassword".equals(sub) || "changepw".equals(sub) || "logout".equals(sub)
                    || "pin".equals(sub) || "totp".equals(sub) || "email".equals(sub)) {
                ModuleInfo auth = modules.get("auth");
                if (auth != null) {
                    String action = switch (sub) {
                        case "l" -> "login";
                        case "reg" -> "register";
                        case "changepw" -> "changepassword";
                        default -> sub;
                    };
                    String[] forwarded = new String[args.length];
                    forwarded[0] = action;
                    System.arraycopy(args, 1, forwarded, 1, args.length - 1);
                    auth.handler().execute(source, forwarded);
                    return;
                }
            } else if (TOOLKIT_CONVENIENCE.contains(sub)) {
                ModuleInfo toolkit = modules.get("toolkit");
                if (toolkit != null) {
                    if (loginGate.blocks(source.getSender())) {
                        source.getSender().sendMessage(Messages.of(translator, TranslationKey.AUTH_NEED_LOGIN));
                        return;
                    }
                    if (!toolkit.access().test(source.getSender())) {
                        source.getSender().sendMessage(Messages.of(translator, TranslationKey.CMD_NO_PERMISSION));
                        return;
                    }
                    if (!toolkit.allowConsole() && !(source.getSender() instanceof Player)) {
                        source.getSender().sendMessage(Messages.of(translator, TranslationKey.CMD_PLAYER_ONLY));
                        return;
                    }
                    toolkit.handler().execute(source, args);
                    return;
                }
            }

            String disabledModule = disabledModule(sub);
            if (disabledModule != null) {
                source.getSender().sendMessage(Messages.of(translator, TranslationKey.CMD_MODULE_DISABLED, disabledModule));
            } else {
                source.getSender().sendMessage(Messages.of(translator, TranslationKey.CMD_UNKNOWN_SUB, sub));
            }
            return;
        }

        if (!info.openBeforeLogin() && loginGate.blocks(source.getSender())) {
            source.getSender().sendMessage(Messages.of(translator, TranslationKey.AUTH_NEED_LOGIN));
            return;
        }

        if (!info.access().test(source.getSender())) {
            source.getSender().sendMessage(Messages.of(translator, TranslationKey.CMD_NO_PERMISSION));
            return;
        }

        if (!info.allowConsole() && !(source.getSender() instanceof Player)) {
            source.getSender().sendMessage(Messages.of(translator, TranslationKey.CMD_PLAYER_ONLY));
            return;
        }

        String[] subArgs = Arrays.copyOfRange(args, 1, args.length);
        info.handler().execute(source, subArgs);
    }

    @Override
    public Collection<String> suggest(CommandSourceStack source, String[] args) {
        boolean pending = loginGate.blocks(source.getSender());
        if (args.length <= 1) {
            String prefix = args.length == 1 ? args[0].toLowerCase() : "";
            List<String> list = modules.values().stream()
                    .filter(info -> (info.openBeforeLogin() || !pending)
                            && info.access().test(source.getSender())
                            && (info.allowConsole() || source.getSender() instanceof Player))
                    .map(ModuleInfo::module)
                    .distinct()
                    .filter(name -> name.startsWith(prefix))
                    .collect(Collectors.toList());
            if (!pending && "reload".startsWith(prefix) && source.getSender().hasPermission("zn.admin")) {
                list.add("reload");
            }
            if (!pending && "admin".startsWith(prefix) && source.getSender().hasPermission("zn.admin")) {
                list.add("admin");
            }
            if (!pending && "menu".startsWith(prefix) && source.getSender() instanceof Player) {
                list.add("menu");
            }
            if (!pending && "user".startsWith(prefix) && source.getSender() instanceof Player) {
                list.add("user");
            }
            if (!pending && "help".startsWith(prefix)) {
                list.add("help");
            }
            return list.stream().distinct().sorted().toList();
        }

        if (args.length == 2 && args[0].equalsIgnoreCase("admin")) {
            String prefix = args[1].toLowerCase();
            return List.of("config", "debug", "menu", "dialog", "inventory", "auto").stream()
                    .filter(s -> s.startsWith(prefix))
                    .toList();
        }

        if (args.length == 2 && args[0].equalsIgnoreCase("menu")) {
            String prefix = args[1].toLowerCase();
            return List.of("dialog", "inventory", "auto").stream()
                    .filter(s -> s.startsWith(prefix))
                    .toList();
        }

        if (args.length == 2 && args[0].equalsIgnoreCase("help")) {
            String prefix = args[1].toLowerCase();
            return modules.values().stream()
                    .filter(info -> (info.openBeforeLogin() || !pending)
                            && info.access().test(source.getSender())
                            && (info.allowConsole() || source.getSender() instanceof Player))
                    .map(ModuleInfo::module)
                    .distinct()
                    .filter(name -> name.startsWith(prefix))
                    .sorted()
                    .toList();
        }

        String sub = args[0].toLowerCase();
        ModuleInfo info = modules.get(sub);

        if (info == null) {
            if ("sethome".equals(sub) || "delhome".equals(sub)) {
                ModuleInfo homes = modules.get("homes");
                if (homes != null && (homes.openBeforeLogin() || !pending) && homes.access().test(source.getSender())) {
                    String action = "sethome".equals(sub) ? "set" : "del";
                    String[] forwarded = new String[args.length];
                    forwarded[0] = action;
                    System.arraycopy(args, 1, forwarded, 1, args.length - 1);
                    return homes.handler().suggest(source, forwarded);
                }
            } else if ("login".equals(sub) || "register".equals(sub) || "l".equals(sub) || "reg".equals(sub)
                    || "changepassword".equals(sub) || "changepw".equals(sub) || "logout".equals(sub)
                    || "pin".equals(sub) || "totp".equals(sub) || "email".equals(sub)) {
                ModuleInfo auth = modules.get("auth");
                if (auth != null && (auth.openBeforeLogin() || !pending) && auth.access().test(source.getSender())) {
                    String action = switch (sub) {
                        case "l" -> "login";
                        case "reg" -> "register";
                        case "changepw" -> "changepassword";
                        default -> sub;
                    };
                    String[] forwarded = new String[args.length];
                    forwarded[0] = action;
                    System.arraycopy(args, 1, forwarded, 1, args.length - 1);
                    return auth.handler().suggest(source, forwarded);
                }
            } else if (TOOLKIT_CONVENIENCE.contains(sub)) {
                ModuleInfo toolkit = modules.get("toolkit");
                if (toolkit != null && (toolkit.openBeforeLogin() || !pending) && toolkit.access().test(source.getSender())) {
                    return toolkit.handler().suggest(source, args);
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

    private void sendHelp(CommandSourceStack source) {
        source.getSender().sendMessage(Messages.of(translator, TranslationKey.CMD_HELP_HEADER));
        boolean pending = loginGate.blocks(source.getSender());
        for (ModuleInfo info : modules.values().stream().distinct().toList()) {
            if ((info.openBeforeLogin() || !pending)
                    && info.access().test(source.getSender())
                    && (info.allowConsole() || source.getSender() instanceof Player)) {
                String desc = info.descriptionKey() != null ? translator.get(info.descriptionKey()) : info.module();
                source.getSender().sendMessage(Messages.of(translator, TranslationKey.CMD_HELP_ENTRY, info.module(), desc));
            }
        }
        if (!pending && source.getSender() instanceof Player) {
            source.getSender().sendMessage(Messages.of(translator, TranslationKey.CMD_HELP_ENTRY, "menu", "Menú principal"));
        }
        if (!pending && source.getSender().hasPermission("zn.admin")) {
            source.getSender().sendMessage(Messages.of(translator, TranslationKey.CMD_HELP_ENTRY, "reload", translator.get(TranslationKey.CMD_RELOAD_DONE)));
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
        if ("sethome".equals(sub) || "delhome".equals(sub)) {
            return "homes";
        }
        if ("setwarp".equals(sub) || "delwarp".equals(sub) || "warpinfo".equals(sub)) {
            return "warps";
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
