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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.zellys.nexus.common.translation.TranslationKey;
import dev.zellys.nexus.common.translation.Translator;
import dev.zellys.nexus.text.Messages;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Set;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class RootAliasCommandTest {

    private Translator translator;

    @BeforeEach
    void setUp() {
        translator = new Translator("en");
    }

    @Test
    void testRejectionOfConsoleSenderWhenConsoleNotAllowed() {
        List<Component> messages = new ArrayList<>();
        CommandSourceStack consoleSource = createSource(createSender(false, Set.of("zn.test"), messages));

        AtomicBoolean executed = new AtomicBoolean(false);
        SubcommandHandler handler = new SubcommandHandler() {
            @Override
            public void execute(CommandSourceStack source, String[] args) {
                executed.set(true);
            }

            @Override
            public boolean allowConsole() {
                return false;
            }

            @Override
            public String permission() {
                return "zn.test";
            }
        };

        RootAliasCommand cmd = new RootAliasCommand(handler, translator, new LoginGate());
        cmd.execute(consoleSource, new String[] {});

        assertFalse(executed.get());
        assertEquals(1, messages.size());
        assertEquals(
                PlainTextComponentSerializer.plainText().serialize(Messages.of(translator, TranslationKey.CMD_PLAYER_ONLY)),
                PlainTextComponentSerializer.plainText().serialize(messages.getFirst())
        );
    }

    @Test
    void testRejectionWhenPermissionIsMissing() {
        List<Component> messages = new ArrayList<>();
        CommandSourceStack playerSource = createSource(createSender(true, Set.of("other.perm"), messages));

        AtomicBoolean executed = new AtomicBoolean(false);
        SubcommandHandler handler = new SubcommandHandler() {
            @Override
            public void execute(CommandSourceStack source, String[] args) {
                executed.set(true);
            }

            @Override
            public String permission() {
                return "zn.test";
            }
        };

        RootAliasCommand cmd = new RootAliasCommand(handler, translator, new LoginGate());
        cmd.execute(playerSource, new String[] {"foo"});

        assertFalse(executed.get());
        assertEquals(1, messages.size());
        assertEquals(
                PlainTextComponentSerializer.plainText().serialize(Messages.of(translator, TranslationKey.CMD_NO_PERMISSION)),
                PlainTextComponentSerializer.plainText().serialize(messages.getFirst())
        );
    }

    @Test
    void testSuccessfulExecutionWhenPermittedForPlayer() {
        List<Component> messages = new ArrayList<>();
        CommandSourceStack playerSource = createSource(createSender(true, Set.of("zn.test"), messages));

        AtomicBoolean executed = new AtomicBoolean(false);
        AtomicReference<String[]> receivedArgs = new AtomicReference<>();
        SubcommandHandler handler = new SubcommandHandler() {
            @Override
            public void execute(CommandSourceStack source, String[] args) {
                executed.set(true);
                receivedArgs.set(args);
            }

            @Override
            public boolean allowConsole() {
                return false;
            }

            @Override
            public String permission() {
                return "zn.test";
            }
        };

        RootAliasCommand cmd = new RootAliasCommand(handler, translator, new LoginGate());
        cmd.execute(playerSource, new String[] {"hello", "world"});

        assertTrue(executed.get());
        assertEquals(0, messages.size());
        assertNotNull(receivedArgs.get());
        assertEquals(2, receivedArgs.get().length);
        assertEquals("hello", receivedArgs.get()[0]);
        assertEquals("world", receivedArgs.get()[1]);
    }

    @Test
    void testSuccessfulExecutionWhenPermittedForConsole() {
        List<Component> messages = new ArrayList<>();
        CommandSourceStack consoleSource = createSource(createSender(false, Set.of("zn.server"), messages));

        AtomicBoolean executed = new AtomicBoolean(false);
        SubcommandHandler handler = new SubcommandHandler() {
            @Override
            public void execute(CommandSourceStack source, String[] args) {
                executed.set(true);
            }

            @Override
            public boolean allowConsole() {
                return true;
            }

            @Override
            public String permission() {
                return "zn.server";
            }
        };

        RootAliasCommand cmd = new RootAliasCommand(handler, translator, new LoginGate());
        cmd.execute(consoleSource, new String[] {});

        assertTrue(executed.get());
        assertEquals(0, messages.size());
    }

    @Test
    void testCorrectDelegationOfSuggest() {
        CommandSourceStack source = createSource(createSender(true, Set.of(), new ArrayList<>()));

        SubcommandHandler handler = new SubcommandHandler() {
            @Override
            public void execute(CommandSourceStack source, String[] args) {
            }

            @Override
            public Collection<String> suggest(CommandSourceStack source, String[] args) {
                if (args.length == 1 && args[0].equals("su")) {
                    return List.of("sub1", "sub2");
                }
                return List.of("default");
            }
        };

        RootAliasCommand cmd = new RootAliasCommand(handler, translator, new LoginGate());
        Collection<String> suggestions = cmd.suggest(source, new String[] {"su"});

        assertEquals(List.of("sub1", "sub2"), new ArrayList<>(suggestions));
    }

    @Test
    void testNullSuggestionsHandledSafely() {
        CommandSourceStack source = createSource(createSender(true, Set.of("zn.handler"), new ArrayList<>()));

        SubcommandHandler handler = new SubcommandHandler() {
            @Override
            public void execute(CommandSourceStack source, String[] args) {
            }

            @Override
            public Collection<String> suggest(CommandSourceStack source, String[] args) {
                return null;
            }

            @Override
            public String permission() {
                return "zn.handler";
            }
        };

        RootAliasCommand cmd = new RootAliasCommand(handler, translator, new LoginGate());
        Collection<String> cmdSuggestions = cmd.suggest(source, new String[] {"sub"});
        assertNotNull(cmdSuggestions);
        assertTrue(cmdSuggestions.isEmpty());

        ZnRootCommand root = new ZnRootCommand(translator);
        root.registerHandler("testnull", "tn", handler);
        Collection<String> rootSuggestions = root.suggest(source, new String[] {"testnull", "sub"});
        assertNotNull(rootSuggestions);
        assertTrue(rootSuggestions.isEmpty());
    }

    @Test
    void testPermissionComesFromHandler() {
        SubcommandHandler handler = new SubcommandHandler() {
            @Override
            public void execute(CommandSourceStack source, String[] args) {
            }

            @Override
            public String permission() {
                return "zn.custom";
            }
        };

        RootAliasCommand cmd = new RootAliasCommand(handler, translator, new LoginGate());
        assertEquals("zn.custom", cmd.permission());
    }

    @Test
    void testZnRootCommandDelegationToSubcommandHandler() throws Exception {
        ZnRootCommand root = new ZnRootCommand(translator);

        AtomicBoolean executed = new AtomicBoolean(false);
        SubcommandHandler handler = new SubcommandHandler() {
            @Override
            public void execute(CommandSourceStack source, String[] args) {
                executed.set(true);
            }

            @Override
            public Collection<String> suggest(CommandSourceStack source, String[] args) {
                return List.of("tab1", "tab2");
            }

            @Override
            public String permission() {
                return "zn.handler";
            }

            @Override
            public boolean allowConsole() {
                return false;
            }
        };

        root.registerHandler("mytest", "mt", handler);

        List<Component> consoleMsgs = new ArrayList<>();
        CommandSourceStack consoleSource = createSource(createSender(false, Set.of("zn.handler"), consoleMsgs));
        root.execute(consoleSource, new String[] {"mytest"});
        assertFalse(executed.get());
        assertEquals(1, consoleMsgs.size());
        assertEquals(
                PlainTextComponentSerializer.plainText().serialize(Messages.of(translator, TranslationKey.CMD_PLAYER_ONLY)),
                PlainTextComponentSerializer.plainText().serialize(consoleMsgs.getFirst())
        );

        List<Component> noPermMsgs = new ArrayList<>();
        CommandSourceStack unprivilegedPlayer = createSource(createSender(true, Set.of(), noPermMsgs));
        root.execute(unprivilegedPlayer, new String[] {"mytest"});
        assertFalse(executed.get());
        assertEquals(1, noPermMsgs.size());
        assertEquals(
                PlainTextComponentSerializer.plainText().serialize(Messages.of(translator, TranslationKey.CMD_NO_PERMISSION)),
                PlainTextComponentSerializer.plainText().serialize(noPermMsgs.getFirst())
        );

        List<Component> playerMsgs = new ArrayList<>();
        CommandSourceStack privilegedPlayer = createSource(createSender(true, Set.of("zn.handler"), playerMsgs));
        root.execute(privilegedPlayer, new String[] {"mytest", "action"});
        assertTrue(executed.get());
        assertEquals(0, playerMsgs.size());

        Collection<String> suggestions = root.suggest(privilegedPlayer, new String[] {"mytest", "ac"});
        assertEquals(List.of("tab1", "tab2"), new ArrayList<>(suggestions));

        Collection<String> rootSuggestions = root.suggest(privilegedPlayer, new String[] {"my"});
        assertTrue(rootSuggestions.contains("mytest"));

        Collection<String> consoleRootSuggestions = root.suggest(consoleSource, new String[] {"my"});
        assertFalse(consoleRootSuggestions.contains("mytest"));
    }

    @Test
    void testForwardPrependsTheSubcommandAndUsesItsOwnPermission() {
        AtomicReference<String[]> executedArgs = new AtomicReference<>();
        AtomicReference<String[]> suggestedArgs = new AtomicReference<>();
        SubcommandHandler module = new SubcommandHandler() {
            @Override
            public void execute(CommandSourceStack source, String[] args) {
                executedArgs.set(args);
            }

            @Override
            public Collection<String> suggest(CommandSourceStack source, String[] args) {
                suggestedArgs.set(args);
                return List.of("on", "off");
            }

            @Override
            public String permission() {
                return "zn.module";
            }
        };
        SubcommandHandler inherited = SubcommandHandler.forward(module, null, "login");
        SubcommandHandler own = SubcommandHandler.forward(module, "zn.module.clear", "clear");
        CommandSourceStack source = createSource(createSender(true, Set.of("zn.module"), new ArrayList<>()));

        new RootAliasCommand(inherited, translator, new LoginGate()).execute(source, new String[] {"secret"});
        assertEquals(List.of("login", "secret"), List.of(executedArgs.get()));
        assertEquals(List.of("on", "off"), new ArrayList<>(inherited.suggest(source, new String[] {""})));
        assertEquals(List.of("login", ""), List.of(suggestedArgs.get()));
        assertTrue(inherited.canUse(source.getSender()));
        assertFalse(own.canUse(source.getSender()));
        assertEquals("zn.module.clear", own.permission());
        assertEquals(List.of("off", "on"), SubcommandHandler.matching(List.of("on", "off"), new String[] {"x", "O"}, 1));
    }

    @Test
    void testLoginGateBlocksModulesAndAliasesUntilLogin() throws Exception {
        AtomicBoolean pending = new AtomicBoolean(true);
        AtomicBoolean prompted = new AtomicBoolean(false);
        AtomicBoolean moduleRan = new AtomicBoolean(false);
        AtomicBoolean authRan = new AtomicBoolean(false);
        SubcommandHandler module = (source, args) -> moduleRan.set(true);
        SubcommandHandler auth = new SubcommandHandler() {
            @Override
            public void execute(CommandSourceStack source, String[] args) {
                authRan.set(true);
            }

            @Override
            public boolean openBeforeLogin() {
                return true;
            }
        };
        ZnRootCommand root = new ZnRootCommand(translator);
        root.loginGate().install(player -> pending.get(), player -> prompted.set(true));
        root.registerHandler("toolkit", "tools", module);
        root.registerHandler("auth", "a", auth);
        List<Component> messages = new ArrayList<>();
        CommandSourceStack player = createSource(createSender(true, Set.of(), messages));
        String needLogin = PlainTextComponentSerializer.plainText().serialize(Messages.of(translator, TranslationKey.AUTH_NEED_LOGIN));

        root.execute(player, new String[] {});
        assertTrue(prompted.get());
        root.execute(player, new String[] {"toolkit", "spawn"});
        assertFalse(moduleRan.get());
        assertEquals(needLogin, PlainTextComponentSerializer.plainText().serialize(messages.getLast()));
        root.execute(player, new String[] {"reload"});
        assertEquals(needLogin, PlainTextComponentSerializer.plainText().serialize(messages.getLast()));
        root.execute(player, new String[] {"a", "login", "secret"});
        assertTrue(authRan.get());
        assertEquals(List.of("auth"), new ArrayList<>(root.suggest(player, new String[] {""})));
        assertTrue(root.suggest(player, new String[] {"toolkit", ""}).isEmpty());

        new RootAliasCommand(module, translator, root.loginGate()).execute(player, new String[] {});
        assertFalse(moduleRan.get());
        authRan.set(false);
        new RootAliasCommand(SubcommandHandler.forward(auth, null, "login"), translator, root.loginGate()).execute(player, new String[] {"secret"});
        assertTrue(authRan.get());

        CommandSourceStack console = createSource(createSender(false, Set.of(), new ArrayList<>()));
        root.execute(console, new String[] {"toolkit"});
        assertTrue(moduleRan.get());

        moduleRan.set(false);
        pending.set(false);
        new RootAliasCommand(module, translator, root.loginGate()).execute(player, new String[] {});
        assertTrue(moduleRan.get());
    }

    private static CommandSender createSender(boolean isPlayer, Set<String> permissions, List<Component> receivedMessages) {
        Class<?>[] interfaces = isPlayer
                ? new Class<?>[] { Player.class }
                : new Class<?>[] { CommandSender.class };
        return (CommandSender) Proxy.newProxyInstance(
                CommandSender.class.getClassLoader(),
                interfaces,
                (proxy, method, args) -> {
                    String name = method.getName();
                    if (name.equals("hasPermission") && args != null && args.length > 0) {
                        return permissions.contains(args[0]);
                    }
                    if (name.equals("sendMessage") && args != null && args.length > 0) {
                        if (args[0] instanceof Component c) {
                            receivedMessages.add(c);
                        }
                        return null;
                    }
                    if (name.equals("equals")) {
                        return proxy == args[0];
                    }
                    if (name.equals("hashCode")) {
                        return System.identityHashCode(proxy);
                    }
                    if (name.equals("toString")) {
                        return isPlayer ? "MockPlayer" : "MockConsole";
                    }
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
                    if (method.getName().equals("equals")) {
                        return proxy == args[0];
                    }
                    if (method.getName().equals("hashCode")) {
                        return System.identityHashCode(proxy);
                    }
                    if (method.getName().equals("toString")) {
                        return "MockCommandSourceStack";
                    }
                    Class<?> returnType = method.getReturnType();
                    if (returnType == boolean.class) return false;
                    if (returnType == int.class) return 0;
                    if (returnType == long.class) return 0L;
                    return null;
                }
        );
    }
}
