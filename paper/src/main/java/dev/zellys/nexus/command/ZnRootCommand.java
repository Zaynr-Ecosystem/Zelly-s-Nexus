/*
 * Copyright (c) 2026 Zar
 *
 * This file is part of Zelly's Nexus <https://github.com/VictorGugug/Zelly-s-Nexus>.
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
import dev.zellys.nexus.text.Messages;
import io.papermc.paper.command.brigadier.BasicCommand;
import io.papermc.paper.command.brigadier.CommandSourceStack;

import java.util.Arrays;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Predicate;
import java.util.stream.Collectors;

import dev.zellys.nexus.dialog.DialogManager;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

public final class ZnRootCommand implements BasicCommand {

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
        if (loginGate.blocks(source.getSender()) && (args.length == 0 || args[0].equalsIgnoreCase("menu"))) {
            loginGate.prompt((Player) source.getSender());
            return;
        }
        if (args.length == 0 || args[0].equalsIgnoreCase("menu")) {
            if (source.getSender() instanceof Player player && dialogs != null && dialogs.useDialogs()) {
                RootMenu.show(translator, menuRegistry, player);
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

        String sub = args[0].toLowerCase();
        ModuleInfo info = modules.get(sub);

        if (info == null) {
            source.getSender().sendMessage(Messages.of(translator, TranslationKey.CMD_UNKNOWN_SUB, sub));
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
            return list;
        }

        String sub = args[0].toLowerCase();
        ModuleInfo info = modules.get(sub);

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

    private static Predicate<CommandSender> holds(String permission) {
        return sender -> permission == null || permission.isBlank() || sender.hasPermission(permission);
    }

    private record ModuleInfo(String module, String alias, Predicate<CommandSender> access, TranslationKey descriptionKey, boolean allowConsole, boolean openBeforeLogin, ModuleHandler handler) {
    }
}
