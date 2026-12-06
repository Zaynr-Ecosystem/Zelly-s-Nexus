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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.zellys.nexus.ZellysNexus;
import dev.zellys.nexus.common.translation.TranslationKey;
import dev.zellys.nexus.common.translation.Translator;
import dev.zellys.nexus.config.NexusConfig;
import dev.zellys.nexus.homes.HomesService;
import dev.zellys.nexus.homes.HomesSubcommand;
import dev.zellys.nexus.text.Messages;
import dev.zellys.nexus.toolkit.ToolkitData;
import dev.zellys.nexus.toolkit.ToolkitSubcommand;
import dev.zellys.nexus.toolkit.commands.ItemsCommands;
import dev.zellys.nexus.toolkit.commands.KitCommands;
import dev.zellys.nexus.toolkit.commands.ModerationCommands;
import dev.zellys.nexus.toolkit.commands.PlayerCommands;
import dev.zellys.nexus.toolkit.commands.ServerCommands;
import dev.zellys.nexus.toolkit.commands.TeleportCommands;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import java.io.InputStream;
import java.lang.reflect.Field;
import java.lang.reflect.Proxy;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.List;
import java.util.Set;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;
import java.util.logging.Logger;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import sun.misc.Unsafe;

class RootAliasCommandTest {

    private Translator translator;

    @BeforeEach
    void setUp() {
        translator = new Translator("en");
    }

    @Test
    void rootAliasCommandAndPluginRegistrationAreRemoved() {
        assertThrows(ClassNotFoundException.class, () -> Class.forName("dev.zellys.nexus.command.RootAliasCommand"));
        assertFalse(Arrays.stream(ZellysNexus.class.getDeclaredMethods())
                .anyMatch(m -> m.getName().contains("RootAlias")));
    }

    @Test
    void shippedConfigAndNexusConfigExposeNoRootAliasSettings() throws Exception {
        assertFalse(Arrays.stream(NexusConfig.class.getDeclaredMethods())
                .anyMatch(m -> m.getName().equals("registerRootAliases") || m.getName().equals("disabledRootAliases")));
        assertFalse(Arrays.stream(NexusConfig.class.getRecordComponents())
                .anyMatch(c -> c.getName().equals("registerRootAliases") || c.getName().equals("disabledRootAliases")));

        for (String resource : List.of("config.yml", "paper-plugin.yml")) {
            try (InputStream in = RootAliasCommandTest.class.getClassLoader().getResourceAsStream(resource)) {
                assertNotNull(in, resource + " resource must exist");
                String content = new String(in.readAllBytes(), StandardCharsets.UTF_8);
                assertFalse(content.contains("register-root-aliases"), resource + " must not contain register-root-aliases");
                assertFalse(content.contains("disabled-root-aliases"), resource + " must not contain disabled-root-aliases");
            }
        }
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

        ZnRootCommand root = new ZnRootCommand(translator);
        root.registerHandler("testnull", "tn", handler);
        Collection<String> rootSuggestions = root.suggest(source, new String[] {"testnull", "sub"});
        assertNotNull(rootSuggestions);
        assertTrue(rootSuggestions.isEmpty());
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
    void testForwardPrependsTheSubcommandAndUsesItsOwnPermission() throws Exception {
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

        ZnRootCommand root = new ZnRootCommand(translator);
        root.registerHandler("auth", "a", SubcommandHandler.forward(module, null, "login"));
        root.execute(source, new String[] {"auth", "secret"});
        assertEquals(List.of("login", "secret"), List.of(executedArgs.get()));
        assertEquals(List.of("on", "off"), new ArrayList<>(inherited.suggest(source, new String[] {""})));
        assertEquals(List.of("login", ""), List.of(suggestedArgs.get()));
        assertTrue(inherited.canUse(source.getSender()));
        assertFalse(own.canUse(source.getSender()));
        assertEquals("zn.module.clear", own.permission());
        assertEquals(List.of("off", "on"), SubcommandHandler.matching(List.of("on", "off"), new String[] {"x", "O"}, 1));
    }

    @Test
    void testLoginGateBlocksModulesUntilLogin() throws Exception {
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
        assertFalse(authRan.get());
        root.execute(player, new String[] {"auth", "login", "secret"});
        assertTrue(authRan.get());
        assertEquals(List.of("auth"), new ArrayList<>(root.suggest(player, new String[] {""})));
        assertTrue(root.suggest(player, new String[] {"toolkit", ""}).isEmpty());

        CommandSourceStack console = createSource(createSender(false, Set.of(), new ArrayList<>()));
        root.execute(console, new String[] {"toolkit"});
        assertTrue(moduleRan.get());

        moduleRan.set(false);
        pending.set(false);
        root.execute(player, new String[] {"toolkit"});
        assertTrue(moduleRan.get());
    }

    @Test
    void testAuthSubcommandEnforcesPermissionAndConsoleRulesWithoutShortcuts() throws Exception {
        AtomicBoolean authRan = new AtomicBoolean(false);
        SubcommandHandler auth = new SubcommandHandler() {
            @Override
            public void execute(CommandSourceStack source, String[] args) {
                authRan.set(true);
            }

            @Override
            public String permission() {
                return "zn.auth.use";
            }

            @Override
            public boolean allowConsole() {
                return false;
            }

            @Override
            public boolean openBeforeLogin() {
                return true;
            }
        };
        ZnRootCommand root = new ZnRootCommand(translator);
        root.registerHandler("auth", null, auth);

        List<Component> noPermMsgs = new ArrayList<>();
        CommandSourceStack noPermPlayer = createSource(createSender(true, Set.of(), noPermMsgs));
        dev.zellys.nexus.text.Unthrottled.apply();
        root.execute(noPermPlayer, new String[] {"auth", "login", "secret"});
        assertFalse(authRan.get());
        assertEquals(
                PlainTextComponentSerializer.plainText().serialize(Messages.of(translator, TranslationKey.CMD_NO_PERMISSION)),
                PlainTextComponentSerializer.plainText().serialize(noPermMsgs.getFirst())
        );

        List<Component> consoleMsgs = new ArrayList<>();
        CommandSourceStack consoleWithPerm = createSource(createSender(false, Set.of("zn.auth.use"), consoleMsgs));
        root.execute(consoleWithPerm, new String[] {"auth", "login", "secret"});
        assertFalse(authRan.get());
        assertEquals(
                PlainTextComponentSerializer.plainText().serialize(Messages.of(translator, TranslationKey.CMD_PLAYER_ONLY)),
                PlainTextComponentSerializer.plainText().serialize(consoleMsgs.getFirst())
        );

        CommandSourceStack allowedPlayer = createSource(createSender(true, Set.of("zn.auth.use"), new ArrayList<>()));
        root.execute(allowedPlayer, new String[] {"login", "secret"});
        assertFalse(authRan.get());
        root.execute(allowedPlayer, new String[] {"l", "secret"});
        assertFalse(authRan.get());
        root.execute(allowedPlayer, new String[] {"auth", "login", "secret"});
        assertTrue(authRan.get());
    }

    @Test
    void adminCommandsWithoutPermissionAnswerWithTheMissingPermission(@TempDir Path tempDir) throws Exception {
        Translator translator = new Translator("en");
        ZnRootCommand root = new ZnRootCommand(translator);
        for (String verb : List.of("admin", "reload")) {
            List<Component> replies = new ArrayList<>();
            dev.zellys.nexus.text.Unthrottled.apply();
            root.execute(createSource(createSender(true, Set.of(), replies)), new String[] {verb});
            assertEquals(1, replies.size(), verb);
            String text = PlainTextComponentSerializer.plainText().serialize(replies.getFirst());
            assertTrue(text.contains("/zn " + verb) && text.contains("zn.admin"), text);
        }
    }

    @Test
    void zeroAliasesRegisteredAndShortAliasesFailAsUnknown(@TempDir Path tempDir) throws Exception {
        Field unsafeField = Unsafe.class.getDeclaredField("theUnsafe");
        unsafeField.setAccessible(true);
        Unsafe unsafe = (Unsafe) unsafeField.get(null);
        ZellysNexus plugin = (ZellysNexus) unsafe.allocateInstance(ZellysNexus.class);
        Field translatorField = ZellysNexus.class.getDeclaredField("translator");
        translatorField.setAccessible(true);
        translatorField.set(plugin, translator);
        Field dataFolderField = JavaPlugin.class.getDeclaredField("dataFolder");
        dataFolderField.setAccessible(true);
        dataFolderField.set(plugin, tempDir.toFile());
        Field loggerField = JavaPlugin.class.getDeclaredField("logger");
        loggerField.setAccessible(true);
        loggerField.set(plugin, Logger.getLogger("RootAliasTest"));

        ToolkitData data = new ToolkitData(plugin);
        ToolkitSubcommand toolkit = new ToolkitSubcommand(null, data, List.of(
                new TeleportCommands(null, data, translator),
                new PlayerCommands(null, data, translator),
                new ServerCommands(null, data, translator),
                new KitCommands(null, data, translator),
                new ModerationCommands(null, data, translator),
                new ItemsCommands(null, data, translator)
        ));
        HomesSubcommand homes = new HomesSubcommand(plugin, new HomesService(plugin));

        ZnRootCommand root = new ZnRootCommand(translator);
        root.register("regtest", "rt", (s, a) -> {});
        root.registerHandler("auth", "a", (s, a) -> {});
        root.registerHandler("homes", "home", homes);
        root.registerCommand("toolkit", "tools", toolkit);

        assertEquals(Set.of("regtest", "auth", "homes", "toolkit"), root.modules().keySet());

        List<Component> msgs = new ArrayList<>();
        CommandSourceStack admin = createSource(createSender(true, Set.of("zn.admin", "zn.homes.use"), msgs));

        root.execute(admin, new String[] {"a", "login"});
        assertEquals(
                PlainTextComponentSerializer.plainText().serialize(Messages.of(translator, TranslationKey.CMD_UNKNOWN_SUB, "a")),
                PlainTextComponentSerializer.plainText().serialize(msgs.getLast())
        );

        root.execute(admin, new String[] {"l", "secret"});
        assertEquals(
                PlainTextComponentSerializer.plainText().serialize(Messages.of(translator, TranslationKey.CMD_UNKNOWN_SUB, "l")),
                PlainTextComponentSerializer.plainText().serialize(msgs.getLast())
        );

        root.execute(admin, new String[] {"sethome", "base"});
        assertEquals(
                PlainTextComponentSerializer.plainText().serialize(Messages.of(translator, TranslationKey.CMD_UNKNOWN_SUB, "sethome")),
                PlainTextComponentSerializer.plainText().serialize(msgs.getLast())
        );

        root.execute(admin, new String[] {"toolkit", "tpr"});
        assertEquals(
                PlainTextComponentSerializer.plainText().serialize(Messages.of(translator, TranslationKey.CMD_UNKNOWN_SUB, "tpr")),
                PlainTextComponentSerializer.plainText().serialize(msgs.getLast())
        );

        root.execute(admin, new String[] {"toolkit", "i"});
        assertEquals(
                PlainTextComponentSerializer.plainText().serialize(Messages.of(translator, TranslationKey.CMD_UNKNOWN_SUB, "i")),
                PlainTextComponentSerializer.plainText().serialize(msgs.getLast())
        );

        root.execute(admin, new String[] {"homes", "delete", "base"});
        assertEquals(
                PlainTextComponentSerializer.plainText().serialize(Messages.of(translator, TranslationKey.CMD_UNKNOWN_SUB, "delete")),
                PlainTextComponentSerializer.plainText().serialize(msgs.getLast())
        );
    }

    @Test
    void testHelpUsesTranslatedGroupTitles() throws Exception {
        ZnRootCommand englishRoot = new ZnRootCommand(new Translator("en"));
        List<Component> enMsgs = new ArrayList<>();
        englishRoot.execute(createSource(createSender(true, Set.of(), enMsgs)), new String[] {"help"});
        String enJoined = enMsgs.stream().map(c -> PlainTextComponentSerializer.plainText().serialize(c)).reduce("", (a, b) -> a + "\n" + b);
        assertTrue(enJoined.contains("Click a command to run it"));
        assertFalse(enJoined.contains("Haz clic en un comando"));

        ZnRootCommand spanishRoot = new ZnRootCommand(new Translator("es"));
        List<Component> esMsgs = new ArrayList<>();
        spanishRoot.execute(createSource(createSender(true, Set.of(), esMsgs)), new String[] {"help"});
        String esJoined = esMsgs.stream().map(c -> PlainTextComponentSerializer.plainText().serialize(c)).reduce("", (a, b) -> a + "\n" + b);
        assertTrue(esJoined.contains("Haz clic en un comando"));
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
                    if ((name.equals("sendMessage") || name.equals("sendActionBar")) && args != null && args.length > 0) {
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
