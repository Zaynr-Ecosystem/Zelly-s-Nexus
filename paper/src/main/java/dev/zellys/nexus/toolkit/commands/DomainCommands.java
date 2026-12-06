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
package dev.zellys.nexus.toolkit.commands;

import dev.zellys.nexus.ZellysNexus;
import dev.zellys.nexus.command.SubcommandHandler;
import dev.zellys.nexus.common.translation.TranslationKey;
import dev.zellys.nexus.common.translation.Translator;
import dev.zellys.nexus.toolkit.ToolkitData;
import dev.zellys.nexus.text.Messages;
import dev.zellys.nexus.thread.ThreadRouter;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import java.util.Arrays;
import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.BiConsumer;
import java.util.function.BiFunction;
import org.bukkit.Bukkit;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.permissions.PermissionDefault;

public abstract class DomainCommands implements SubcommandHandler {

    protected final ZellysNexus plugin;
    protected final ToolkitData data;
    private final Translator translator;
    private final String domain;
    private final Map<String, SubcommandHandler> handlers = new LinkedHashMap<>();

    protected DomainCommands(ZellysNexus plugin, ToolkitData data, Translator translator, String domain) {
        this.plugin = plugin;
        this.data = Objects.requireNonNull(data, "data must not be null");
        this.translator = Objects.requireNonNull(translator, "translator must not be null");
        this.domain = domain;
    }

    public String domain() {
        return domain;
    }

    public ToolkitData data() {
        return data;
    }

    public Translator translator() {
        return plugin != null && plugin.translator() != null ? plugin.translator() : translator;
    }

    public SubcommandHandler handler(String name) {
        return name != null ? handlers.get(name.toLowerCase()) : null;
    }

    public Map<String, SubcommandHandler> handlers() {
        return Collections.<String, SubcommandHandler>unmodifiableMap(handlers);
    }

    @Override
    public void execute(CommandSourceStack source, String[] args) {
        if (args == null || args.length == 0) {
            Messages.send(source.getSender(), translator(), TranslationKey.TOOLKIT_USAGE);
            return;
        }
        String sub = args[0].toLowerCase();
        SubcommandHandler handler = handlers.get(sub);
        if (handler == null) {
            Messages.send(source.getSender(), translator(), TranslationKey.CMD_UNKNOWN_SUB, sub);
            return;
        }
        handler.execute(source, Arrays.copyOfRange(args, 1, args.length));
    }

    @Override
    public Collection<String> suggest(CommandSourceStack source, String[] args) {
        if (args == null || args.length <= 1) {
            String prefix = args != null && args.length == 1 ? args[0].toLowerCase() : "";
            return handlers.entrySet().stream()
                    .filter(e -> hasPermission(source.getSender(), e.getKey()))
                    .filter(e -> e.getValue().allowConsole() || source.getSender() instanceof Player)
                    .map(Map.Entry::getKey)
                    .filter(name -> name.startsWith(prefix))
                    .sorted()
                    .toList();
        }
        SubcommandHandler handler = handlers.get(args[0].toLowerCase());
        if (handler != null && hasPermission(source.getSender(), args[0])) {
            return handler.suggest(source, Arrays.copyOfRange(args, 1, args.length));
        }
        return List.of();
    }

    @Override
    public String permission() {
        return "zn." + domain;
    }

    @Override
    public boolean allowConsole() {
        return true;
    }

    public boolean hasPermission(CommandSender sender, String action) {
        if (sender == null) {
            return false;
        }
        if (sender.hasPermission("zn.admin") || sender.hasPermission("zn.toolkit.admin")) {
            return true;
        }
        String name = action.toLowerCase();
        return sender.hasPermission("zn." + domain + "." + name)
                || sender.hasPermission("zn.toolkit." + name)
                || legacyNodes(name).stream().anyMatch(sender::hasPermission);
    }

    protected List<String> legacyNodes(String action) {
        return List.of();
    }

    public ZellysNexus plugin() {
        return plugin;
    }

    public void declarePermissions(Set<String> openToAll) {
        if (plugin == null) {
            return;
        }
        for (String handlerName : handlers.keySet()) {
            plugin.permission(
                    "zn." + domain + "." + handlerName,
                    openToAll.contains(handlerName) ? PermissionDefault.TRUE : PermissionDefault.OP
            );
            plugin.permission(
                    "zn.toolkit." + handlerName,
                    openToAll.contains(handlerName) ? PermissionDefault.TRUE : PermissionDefault.OP
            );
        }
    }

    public void register(ToolkitCommand command) {
        handlers.put(command.name(), command);
    }

    public void register(String name, SubcommandHandler handler) {
        handlers.put(name.toLowerCase(), handler);
    }

    public void register(
            String name,
            BiConsumer<CommandSourceStack, String[]> executor,
            BiFunction<CommandSourceStack, String[], Collection<String>> suggester,
            boolean consoleAllowed
    ) {
        String key = name.toLowerCase();
        handlers.put(key, new Handler(this, key, executor, suggester, consoleAllowed));
    }

    public void alias(String alias, String name) {
        handlers.put(alias.toLowerCase(), handlers.get(name.toLowerCase()));
    }

    public void send(CommandSender sender, TranslationKey key, Object... values) {
        Messages.send(sender, translator(), key, values);
    }

    public Player targetOrSelf(CommandSourceStack source, String[] args, int index) {
        CommandSender sender = source.getSender();
        if (args.length > index) {
            Player target = findPlayer(args[index]);
            if (target == null) {
                send(sender, TranslationKey.TOOLKIT_PLAYER_OFFLINE);
            }
            return target;
        }
        if (sender instanceof Player self) {
            return self;
        }
        send(sender, TranslationKey.CMD_PLAYER_ONLY);
        return null;
    }

    public void runOnOwner(Player target, Runnable action) {
        if (plugin != null) {
            ThreadRouter.owner(plugin, target, action);
        } else {
            action.run();
        }
    }

    public void runGlobal(Runnable action) {
        if (plugin != null) {
            ThreadRouter.global(plugin, action);
        } else {
            action.run();
        }
    }

    public Player findPlayer(String name) {
        return Bukkit.getServer() == null || name == null ? null : Bukkit.getPlayerExact(name);
    }

    public Player findAuthedPlayer(CommandSender sender, String name) {
        Player target = findPlayer(name);
        if (target == null) {
            send(sender, TranslationKey.TOOLKIT_PLAYER_OFFLINE);
            return null;
        }
        if (!dev.zellys.nexus.auth.AuthModule.isPlayerAuthed(target)) {
            send(sender, TranslationKey.AUTH_TARGET_NOT_AUTHENTICATED, target.getName());
            return null;
        }
        return target;
    }

    public Collection<? extends Player> onlinePlayers() {
        return Bukkit.getServer() == null ? List.of() : Bukkit.getOnlinePlayers();
    }

    /** True, after telling the sender, when the receiver ignores them. */
    public boolean refusedByIgnore(CommandSender sender, java.util.UUID receiver, String receiverName) {
        if (sender instanceof Player player && data.isIgnoring(receiver, player.getUniqueId())) {
            send(sender, TranslationKey.TOOLKIT_IGNORED_BY, receiverName);
            return true;
        }
        return false;
    }

    public List<? extends Player> authedOnlinePlayers() {
        return onlinePlayers().stream()
                .filter(dev.zellys.nexus.auth.AuthModule::isPlayerAuthed)
                .toList();
    }

    public Collection<String> playerNames(String[] args, int index) {
        return SubcommandHandler.players(args, index);
    }

    public Collection<String> startingWith(Collection<String> options, String[] args, int index) {
        return SubcommandHandler.matching(options, args, index);
    }

    private record Handler(
            DomainCommands owner,
            String name,
            BiConsumer<CommandSourceStack, String[]> executor,
            BiFunction<CommandSourceStack, String[], Collection<String>> suggester,
            boolean consoleAllowed
    ) implements SubcommandHandler {

        @Override
        public void execute(CommandSourceStack source, String[] args) {
            CommandSender sender = source.getSender();
            if (!owner.hasPermission(sender, name)) {
                owner.send(sender, TranslationKey.CMD_NO_PERMISSION);
                return;
            }
            if (!consoleAllowed && !(sender instanceof Player)) {
                owner.send(sender, TranslationKey.CMD_PLAYER_ONLY);
                return;
            }
            executor.accept(source, args);
        }

        @Override
        public Collection<String> suggest(CommandSourceStack source, String[] args) {
            return suggester.apply(source, args);
        }

        @Override
        public boolean canUse(CommandSender sender) {
            return owner.hasPermission(sender, name);
        }

        @Override
        public String permission() {
            return "zn." + owner.domain + "." + name;
        }

        @Override
        public boolean allowConsole() {
            return consoleAllowed;
        }
    }
}

