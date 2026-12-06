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

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.zellys.nexus.common.translation.Translator;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import java.lang.reflect.Proxy;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Queue;
import java.util.Set;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

public class CommandTabCompletionTreeWalkerTest {

    private Translator translator;
    private ZnRootCommand rootCommand;

    @BeforeEach
    void setUp() {
        translator = new Translator("en");
        rootCommand = new ZnRootCommand(translator);

        // Register default and key subcommands
        rootCommand.registerHandler("recommended", "rec", new RecommendedCommand(null));
        rootCommand.registerHandler("config", "cfg", "zn.admin", null, new ConfigCommand(null));
        rootCommand.registerHandler("testmod", "tm", new SubcommandHandler() {
            @Override
            public void execute(CommandSourceStack source, String[] args) {}

            @Override
            public Collection<String> suggest(CommandSourceStack source, String[] args) {
                if (args.length == 1) {
                    return SubcommandHandler.matching(List.of("alpha", "beta", "gamma"), args, 0);
                }
                if (args.length == 2) {
                    return SubcommandHandler.matching(List.of("one", "two", "three"), args, 1);
                }
                if (args.length == 3) {
                    return SubcommandHandler.matching(List.of("foo", "bar"), args, 2);
                }
                return List.of();
            }

            @Override
            public String permission() {
                return "zn.testmod";
            }
        });
    }

    @Test
    void testRootTreeWalkerAdmin() {
        CommandSourceStack adminSource = createSource(createPlayer(true, Set.of("zn.admin", "zn.testmod", "zn.recommended")));
        walkCommandTree(rootCommand, adminSource, 3);
    }

    @Test
    void testRootTreeWalkerUnprivilegedPlayer() {
        CommandSourceStack userSource = createSource(createPlayer(false, Set.of("zn.user")));
        walkCommandTree(rootCommand, userSource, 3);
    }

    @Test
    void testRootTreeWalkerConsole() {
        CommandSourceStack consoleSource = createSource(createConsoleSender(Set.of("zn.admin", "zn.testmod")));
        walkCommandTree(rootCommand, consoleSource, 3);
    }

    @Test
    void testSpecificSubcommandCompletions() {
        CommandSourceStack adminSource = createSource(createPlayer(true, Set.of("zn.admin", "zn.testmod", "zn.recommended")));

        // /zn help <tab>
        Collection<String> helpSuggestions = rootCommand.suggest(adminSource, new String[] { "help", "" });
        assertNotNull(helpSuggestions);
        assertTrue(helpSuggestions.contains("recommended"));
        assertTrue(helpSuggestions.contains("testmod"));

        // /zn recommended <tab>
        Collection<String> recSuggestions = rootCommand.suggest(adminSource, new String[] { "recommended", "" });
        assertNotNull(recSuggestions);
        assertTrue(recSuggestions.contains("undo"));
        assertTrue(recSuggestions.contains("all"));

        // /zn recommended undo <tab>
        Collection<String> recUndoSuggestions = rootCommand.suggest(adminSource, new String[] { "recommended", "undo", "" });
        assertNotNull(recUndoSuggestions);
        assertTrue(recUndoSuggestions.contains("all"));

        // /zn recommended all <tab>
        Collection<String> recAllSuggestions = rootCommand.suggest(adminSource, new String[] { "recommended", "all", "" });
        assertNotNull(recAllSuggestions);
        assertTrue(recAllSuggestions.contains("force"));

        // /zn menu <tab>
        Collection<String> menuSuggestions = rootCommand.suggest(adminSource, new String[] { "menu", "" });
        assertNotNull(menuSuggestions);
        assertTrue(menuSuggestions.isEmpty());

        // /zn config <tab>
        Collection<String> configSuggestions = rootCommand.suggest(adminSource, new String[] { "config", "" });
        assertNotNull(configSuggestions);
        assertTrue(configSuggestions.contains("core"));
    }

    @Test
    void testPrefixFilteringAtEveryNode() {
        CommandSourceStack adminSource = createSource(createPlayer(true, Set.of("zn.admin", "zn.testmod", "zn.recommended")));
        Collection<String> rootNodes = rootCommand.suggest(adminSource, new String[] { "" });
        assertNotNull(rootNodes, "Root completions must not be null");
        assertFalse(rootNodes.isEmpty(), "Root completions must not be empty for admin");

        for (String node : rootNodes) {
            assertNotNull(node, "Node name must not be null");
            if (node.length() > 1) {
                String prefix = node.substring(0, 1).toLowerCase();
                Collection<String> filtered = rootCommand.suggest(adminSource, new String[] { prefix });
                assertNotNull(filtered, "Filtered completions must not be null");
                for (String item : filtered) {
                    assertNotNull(item, "Filtered item must not be null");
                    assertTrue(item.toLowerCase().startsWith(prefix),
                            "Item '" + item + "' should start with prefix '" + prefix + "'");
                }
            }

            // Test depth 1
            Collection<String> depth1 = rootCommand.suggest(adminSource, new String[] { node, "" });
            assertNotNull(depth1, "Depth 1 suggestions for " + node + " must not be null");
            for (String sub : depth1) {
                assertNotNull(sub, "Sub-suggestion must not be null");
                if (sub.length() > 1) {
                    String prefix = sub.substring(0, 1).toLowerCase();
                    Collection<String> filteredSub = rootCommand.suggest(adminSource, new String[] { node, prefix });
                    assertNotNull(filteredSub, "Filtered sub-completions must not be null");
                    for (String fItem : filteredSub) {
                        assertTrue(fItem.toLowerCase().startsWith(prefix),
                                "Sub-item '" + fItem + "' should start with prefix '" + prefix + "'");
                    }
                }
            }
        }
    }

    private void walkCommandTree(ZnRootCommand cmd, CommandSourceStack source, int maxDepth) {
        record PathNode(List<String> path) {}
        Queue<PathNode> queue = new ArrayDeque<>();
        queue.add(new PathNode(List.of()));

        Set<List<String>> visited = new HashSet<>();

        while (!queue.isEmpty()) {
            PathNode current = queue.poll();
            List<String> path = current.path();

            if (path.size() >= maxDepth) {
                continue;
            }

            String[] args = new String[path.size() + 1];
            for (int i = 0; i < path.size(); i++) {
                args[i] = path.get(i);
            }
            args[args.length - 1] = "";

            Collection<String> suggestions = cmd.suggest(source, args);
            assertNotNull(suggestions, "Suggestions must not be null for path: " + Arrays.toString(args));

            for (String suggestion : suggestions) {
                assertNotNull(suggestion, "Suggestion item must not be null for path: " + Arrays.toString(args));
                List<String> nextPath = new ArrayList<>(path);
                nextPath.add(suggestion);

                if (visited.add(nextPath) && nextPath.size() < maxDepth) {
                    queue.add(new PathNode(nextPath));
                }
            }
        }
    }

    private static Player createPlayer(boolean op, Set<String> permissions) {
        return (Player) Proxy.newProxyInstance(
                Player.class.getClassLoader(),
                new Class<?>[] { Player.class },
                (proxy, method, args) -> {
                    String name = method.getName();
                    if (name.equals("hasPermission") && args != null && args.length > 0) {
                        return op || permissions.contains(args[0]) || permissions.contains("*");
                    }
                    if (name.equals("isOp")) return op;
                    if (name.equals("getName")) return "TestPlayer";
                    if (name.equals("toString")) return "TestPlayer";
                    if (name.equals("hashCode")) return 1;
                    if (name.equals("equals")) return proxy == args[0];
                    Class<?> returnType = method.getReturnType();
                    if (returnType == boolean.class) return false;
                    if (returnType == int.class) return 0;
                    if (returnType == long.class) return 0L;
                    return null;
                }
        );
    }

    private static CommandSender createConsoleSender(Set<String> permissions) {
        return (CommandSender) Proxy.newProxyInstance(
                CommandSender.class.getClassLoader(),
                new Class<?>[] { CommandSender.class },
                (proxy, method, args) -> {
                    String name = method.getName();
                    if (name.equals("hasPermission") && args != null && args.length > 0) {
                        return permissions.contains(args[0]) || permissions.contains("*");
                    }
                    if (name.equals("isOp")) return true;
                    if (name.equals("getName")) return "CONSOLE";
                    if (name.equals("toString")) return "CONSOLE";
                    if (name.equals("hashCode")) return 1;
                    if (name.equals("equals")) return proxy == args[0];
                    Class<?> returnType = method.getReturnType();
                    if (returnType == boolean.class) return false;
                    if (returnType == int.class) return 0;
                    if (returnType == long.class) return 0L;
                    return null;
                }
        );
    }

    private static CommandSourceStack createSource(CommandSender sender) {
        return (CommandSourceStack) Proxy.newProxyInstance(
                CommandSourceStack.class.getClassLoader(),
                new Class<?>[] { CommandSourceStack.class },
                (proxy, method, args) -> {
                    if (method.getName().equals("getSender")) {
                        return sender;
                    }
                    if (method.getName().equals("equals")) return proxy == args[0];
                    if (method.getName().equals("hashCode")) return 1;
                    if (method.getName().equals("toString")) return "MockCommandSourceStack";
                    Class<?> returnType = method.getReturnType();
                    if (returnType == boolean.class) return false;
                    if (returnType == int.class) return 0;
                    if (returnType == long.class) return 0L;
                    return null;
                }
        );
    }
}
