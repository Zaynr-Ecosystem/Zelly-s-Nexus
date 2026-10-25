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
package dev.zellys.nexus.toolkit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.zellys.nexus.command.LoginGate;
import dev.zellys.nexus.command.RootAliasCommand;
import dev.zellys.nexus.command.SubcommandHandler;
import dev.zellys.nexus.command.ZnRootCommand;
import dev.zellys.nexus.common.translation.TranslationKey;
import dev.zellys.nexus.common.translation.Translator;
import dev.zellys.nexus.config.NexusConfig;
import dev.zellys.nexus.toolkit.commands.DomainCommands;
import dev.zellys.nexus.toolkit.commands.KitCommands;
import dev.zellys.nexus.toolkit.commands.ModerationCommands;
import dev.zellys.nexus.toolkit.commands.PlayerCommands;
import dev.zellys.nexus.toolkit.commands.ServerCommands;
import dev.zellys.nexus.toolkit.commands.TeleportCommands;
import dev.zellys.nexus.text.Messages;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.lang.reflect.Proxy;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

public final class PlayerServerCommandsTest {

    private Translator translator;
    private ToolkitData data;
    private PlayerCommands playerCommands;
    private ServerCommands serverCommands;
    private KitCommands kitCommands;
    private ModerationCommands moderationCommands;
    private dev.zellys.nexus.toolkit.commands.ItemsCommands itemsCommands;
    private List<DomainCommands> domains;
    private List<Component> consoleMessages;
    private CommandSourceStack console;

    @BeforeEach
    void setUp() {
        translator = new Translator("en");
        data = createTestData();
        playerCommands = new PlayerCommands(null, data, translator);
        serverCommands = new ServerCommands(null, data, translator);
        kitCommands = new KitCommands(null, data, translator);
        moderationCommands = new ModerationCommands(null, data, translator);
        itemsCommands = new dev.zellys.nexus.toolkit.commands.ItemsCommands(null, data, translator);
        domains = List.of(new TeleportCommands(null, data, translator), playerCommands, serverCommands, kitCommands, moderationCommands, itemsCommands);
        consoleMessages = new ArrayList<>();
        console = createSource(createConsole(Set.of("zn.admin"), consoleMessages));
    }

    @Test
    void testTimeAndWeatherAutocompletion() {
        assertEquals(List.of("night", "noon"), List.copyOf(serverCommands.timeHandler().suggest(console, new String[] {"n"})));
        assertEquals(List.of("midnight"), List.copyOf(serverCommands.timeHandler().suggest(console, new String[] {"mi"})));
        assertEquals(
                List.of("0", "1000", "13000", "18000", "6000", "day", "midnight", "night", "noon"),
                List.copyOf(serverCommands.timeHandler().suggest(console, new String[] {""}))
        );
        assertEquals(List.of("rain"), List.copyOf(serverCommands.weatherHandler().suggest(console, new String[] {"r"})));
        assertEquals(List.of("thunder"), List.copyOf(serverCommands.weatherHandler().suggest(console, new String[] {"t"})));
        assertEquals(List.of("clear", "rain", "thunder"), List.copyOf(serverCommands.weatherHandler().suggest(console, new String[] {""})));
        assertEquals(List.of("weather"), List.copyOf(serverCommands.suggest(console, new String[] {"we"})));
        assertEquals(List.of("clear"), List.copyOf(serverCommands.suggest(console, new String[] {"weather", "c"})));
    }

    @Test
    void testServerCommandsAreConsoleEligibleExceptPowertool() {
        for (String name : List.of("time", "weather", "broadcast", "motd", "rules")) {
            assertTrue(serverCommands.handler(name).allowConsole(), name);
        }
        assertFalse(itemsCommands.powertoolHandler().allowConsole());
        assertEquals("zn.server.time", serverCommands.timeHandler().permission());
        assertEquals(List.of("backup", "broadcast", "broadcastworld", "gc", "motd", "rules", "thunder", "time", "weather"), List.copyOf(serverCommands.suggest(console, new String[] {""})));

        itemsCommands.execute(console, new String[] {"powertool", "list"});
        assertEquals(1, consoleMessages.size());
        assertEquals(plain(Messages.of(translator, TranslationKey.CMD_PLAYER_ONLY)), plain(consoleMessages.getFirst()));
    }

    @Test
    void testConsoleRunsServerCommandsWithoutPlayer() {
        serverCommands.execute(console, new String[] {"rules"});
        assertEquals(
                plain(Messages.of(translator, TranslationKey.TOOLKIT_RULES, translator.get(TranslationKey.TOOLKIT_RULES_TEXT))),
                plain(consoleMessages.getFirst())
        );

        consoleMessages.clear();
        serverCommands.execute(console, new String[] {"time", "abc"});
        assertEquals(plain(Messages.of(translator, TranslationKey.TOOLKIT_INVALID_TIME, "abc")), plain(consoleMessages.getFirst()));

        consoleMessages.clear();
        serverCommands.execute(console, new String[] {"weather", "hail"});
        assertEquals(1, consoleMessages.size());
        assertEquals(
                plain(Messages.of(translator, TranslationKey.TOOLKIT_USAGE_WEATHER)),
                plain(consoleMessages.getFirst())
        );

        consoleMessages.clear();
        serverCommands.execute(console, new String[] {"unknown"});
        assertEquals(plain(Messages.of(translator, TranslationKey.CMD_UNKNOWN_SUB, "unknown")), plain(consoleMessages.getFirst()));
    }

    @Test
    void testPlayerCommandsConsoleTargeting() {
        playerCommands.execute(console, new String[] {"heal"});
        assertEquals(plain(Messages.of(translator, TranslationKey.CMD_PLAYER_ONLY)), plain(consoleMessages.getFirst()));

        consoleMessages.clear();
        playerCommands.execute(console, new String[] {"feed", "Nobody"});
        assertEquals(plain(Messages.of(translator, TranslationKey.TOOLKIT_PLAYER_OFFLINE)), plain(consoleMessages.getFirst()));

        consoleMessages.clear();
        playerCommands.execute(console, new String[] {"speed", "11"});
        assertEquals(
                plain(Messages.of(translator, TranslationKey.TOOLKIT_USAGE_SPEED)),
                plain(consoleMessages.getFirst())
        );

        consoleMessages.clear();
        playerCommands.execute(console, new String[] {"speed", "5"});
        assertEquals(plain(Messages.of(translator, TranslationKey.CMD_PLAYER_ONLY)), plain(consoleMessages.getFirst()));

        consoleMessages.clear();
        itemsCommands.execute(console, new String[] {"workbench"});
        assertEquals(plain(Messages.of(translator, TranslationKey.CMD_PLAYER_ONLY)), plain(consoleMessages.getFirst()));

        consoleMessages.clear();
        playerCommands.execute(console, new String[] {"mail", "read"});
        assertEquals(plain(Messages.of(translator, TranslationKey.CMD_PLAYER_ONLY)), plain(consoleMessages.getFirst()));

        consoleMessages.clear();
        playerCommands.execute(console, new String[] {"mail", "send", "Nobody", "hello"});
        assertEquals(plain(Messages.of(translator, TranslationKey.TOOLKIT_PLAYER_OFFLINE)), plain(consoleMessages.getFirst()));

        assertTrue(playerCommands.healHandler().allowConsole());
        assertTrue(playerCommands.msgHandler().allowConsole());
        assertTrue(playerCommands.mailHandler().allowConsole());
        assertFalse(itemsCommands.hatHandler().allowConsole());
        assertFalse(playerCommands.suicideHandler().allowConsole());
        assertEquals(playerCommands.replyHandler(), playerCommands.handler("r"));
        assertEquals("zn.player.reply", playerCommands.handler("r").permission());
    }

    @Test
    void testPlayerSuggestions() {
        assertEquals(List.of("1", "10"), List.copyOf(playerCommands.speedHandler().suggest(console, new String[] {"1"})));
        assertEquals(List.of("clear", "read", "send"), List.copyOf(playerCommands.mailHandler().suggest(console, new String[] {""})));
        assertEquals(List.of("send"), List.copyOf(playerCommands.suggest(console, new String[] {"mail", "se"})));
        assertTrue(playerCommands.healHandler().suggest(console, new String[] {""}).isEmpty());
    }

    @Test
    void testPlayerPermissionsAndToggles() {
        List<Component> messages = new ArrayList<>();
        UUID id = UUID.randomUUID();
        CommandSourceStack denied = createSource(createPlayer(id, "Denied", Set.of("zn.other"), messages));
        playerCommands.flyHandler().execute(denied, new String[] {});
        assertEquals(plain(Messages.of(translator, TranslationKey.CMD_NO_PERMISSION)), plain(messages.getFirst()));
        assertFalse(data.flyMode.containsKey(id));

        messages.clear();
        CommandSourceStack allowed = createSource(createPlayer(id, "Allowed", Set.of("zn.player.fly", "zn.player.god"), messages));
        playerCommands.flyHandler().execute(allowed, new String[] {});
        assertTrue(data.flyMode.get(id));
        assertEquals(plain(Messages.of(translator, TranslationKey.TOOLKIT_FLY_ON)), plain(messages.getFirst()));

        messages.clear();
        playerCommands.flyHandler().execute(allowed, new String[] {});
        assertFalse(data.flyMode.get(id));
        assertEquals(plain(Messages.of(translator, TranslationKey.TOOLKIT_FLY_OFF)), plain(messages.getFirst()));

        messages.clear();
        playerCommands.godHandler().execute(allowed, new String[] {});
        assertTrue(data.godMode.get(id));
        assertEquals(plain(Messages.of(translator, TranslationKey.TOOLKIT_GOD_ON)), plain(messages.getFirst()));

        messages.clear();
        CommandSourceStack moderator = createSource(createPlayer(id, "Mod", Set.of("zn.toolkit.mod"), messages));
        playerCommands.socialspyHandler().execute(moderator, new String[] {});
        assertTrue(data.socialSpy.get(id));
        playerCommands.socialspyHandler().execute(moderator, new String[] {});
        assertFalse(data.socialSpy.get(id));

        messages.clear();
        playerCommands.nearHandler().execute(createSource(createPlayer(id, "Near", Set.of("zn.player.near"), messages)), new String[] {});
        assertEquals(plain(Messages.of(translator, TranslationKey.TOOLKIT_NEAR_NONE)), plain(messages.getFirst()));

        messages.clear();
        playerCommands.execute(allowed, new String[] {"msgtoggle"});
        assertEquals(plain(Messages.of(translator, TranslationKey.CMD_NO_PERMISSION)), plain(messages.getFirst()));
    }

    @Test
    void testKitCommandsListAutocompleteAndCooldown() {
        kitCommands.execute(console, new String[] {"kits"});
        assertEquals(plain(Messages.of(translator, TranslationKey.TOOLKIT_KIT_NONE)), plain(consoleMessages.getFirst()));

        data.kits.put("starter", new ToolkitData.Kit("starter", 0L, new ItemStack[0], new ConcurrentHashMap<>()));
        data.kits.put("daily", new ToolkitData.Kit("daily", 3600L, new ItemStack[0], new ConcurrentHashMap<>()));

        assertEquals(List.of("daily", "starter"), List.copyOf(kitCommands.kitHandler().suggest(console, new String[] {""})));
        assertEquals(List.of("starter"), List.copyOf(kitCommands.kitHandler().suggest(console, new String[] {"st"})));
        assertEquals(List.of("kit", "kitreset", "kits"), List.copyOf(kitCommands.suggest(console, new String[] {"ki"})));

        consoleMessages.clear();
        kitCommands.execute(console, new String[] {"kit"});
        assertEquals(1, consoleMessages.size());
        assertTrue(plain(consoleMessages.getFirst()).contains("starter"));
        assertTrue(plain(consoleMessages.getFirst()).contains("daily"));

        consoleMessages.clear();
        kitCommands.execute(console, new String[] {"kit", "starter"});
        assertEquals(plain(Messages.of(translator, TranslationKey.CMD_PLAYER_ONLY)), plain(consoleMessages.getFirst()));

        List<Component> messages = new ArrayList<>();
        UUID id = UUID.randomUUID();
        CommandSourceStack player = createSource(createPlayer(id, "Kitter", Set.of("zn.kit.kit"), messages));

        kitCommands.kitHandler().execute(player, new String[] {"missing"});
        assertEquals(plain(Messages.of(translator, TranslationKey.TOOLKIT_KIT_NOT_FOUND, "missing")), plain(messages.getFirst()));

        messages.clear();
        kitCommands.kitHandler().execute(player, new String[] {"daily"});
        assertEquals(plain(Messages.of(translator, TranslationKey.TOOLKIT_KIT_RECEIVED, "daily")), plain(messages.getFirst()));
        assertNotNull(data.kits.get("daily").lastUsed().get(id));

        messages.clear();
        kitCommands.kitHandler().execute(player, new String[] {"daily"});
        assertEquals(1, messages.size());
        assertTrue(plain(messages.getFirst()).contains("daily"));
        assertFalse(plain(messages.getFirst()).equals(plain(Messages.of(translator, TranslationKey.TOOLKIT_KIT_RECEIVED, "daily"))));
    }

    @Test
    void testModerationConsoleUsageAndLegacyPermissions() {
        moderationCommands.execute(console, new String[] {"mute"});
        assertEquals(plain(Messages.of(translator, TranslationKey.TOOLKIT_USAGE_TARGET, "mute")), plain(consoleMessages.getFirst()));

        consoleMessages.clear();
        moderationCommands.execute(console, new String[] {"kick", "Nobody", "spam"});
        assertEquals(plain(Messages.of(translator, TranslationKey.TOOLKIT_BAN_DISABLED)), plain(consoleMessages.getFirst()));

        consoleMessages.clear();
        moderationCommands.execute(console, new String[] {"vanish"});
        assertEquals(plain(Messages.of(translator, TranslationKey.CMD_PLAYER_ONLY)), plain(consoleMessages.getFirst()));

        consoleMessages.clear();
        moderationCommands.execute(console, new String[] {"jails"});
        assertEquals(plain(Messages.of(translator, TranslationKey.TOOLKIT_JAIL_NONE)), plain(consoleMessages.getFirst()));

        assertEquals(moderationCommands.handler("extinguish"), moderationCommands.handler("ext"));
        assertEquals("zn.moderation.kick", moderationCommands.handler("kick").permission());
        assertFalse(moderationCommands.handler("vanish").allowConsole());
        assertEquals(List.of("kick", "kickall", "kill"), List.copyOf(moderationCommands.suggest(console, new String[] {"ki"})));

        Player mod = createPlayer(UUID.randomUUID(), "Mod", Set.of("zn.toolkit.mod"), new ArrayList<>());
        assertTrue(moderationCommands.hasPermission(mod, "kick"));
        assertTrue(moderationCommands.hasPermission(mod, "jail"));
        assertFalse(moderationCommands.hasPermission(mod, "sudo"));
        assertFalse(moderationCommands.hasPermission(mod, "vanish"));

        Player muter = createPlayer(UUID.randomUUID(), "Muter", Set.of("zn.moderation.mute"), new ArrayList<>());
        assertTrue(moderationCommands.hasPermission(muter, "unmute"));
        assertFalse(moderationCommands.hasPermission(muter, "kick"));
    }

    @Test
    void testCoordinatorReachesEveryToolkitCommandOnce() {
        ToolkitSubcommand coordinator = new ToolkitSubcommand(null, data, domains);
        List<String> previousSubcommands = List.of(
                "spawn", "setspawn", "home", "sethome", "delhome", "homes", "renamehome", "warp", "setwarp", "delwarp",
                "warps", "warpinfo", "tpa", "tpahere", "tpaccept", "tpdeny", "tpacancel", "tpaall", "tptoggle", "tpr",
                "settpr", "back", "top", "bottom", "jump", "tpo", "tphere", "tpall", "tppos",
                "heal", "feed", "fly", "god", "suicide", "workbench", "enderchest", "disposal", "hat", "ping", "getpos",
                "speed", "nick", "realname", "msg", "r", "msgtoggle", "socialspy", "near", "mail", "seen", "helpop",
                "more", "repair", "unlimited", "gamemode",
                "time", "weather", "thunder", "motd", "rules", "broadcast", "powertool",
                "kit", "kits", "createkit", "delkit", "showkit", "kitreset",
                "kick", "kickall", "kill", "vanish", "mute", "unmute", "jail", "togglejail", "unjail", "setjail",
                "deljail", "jails", "jailedplayers", "sudo", "burn", "ext", "lightning", "whois"
        );
        for (String name : previousSubcommands) {
            assertNotNull(coordinator.domainOf(name), name);
        }

        int total = 0;
        Set<String> unique = new HashSet<>();
        for (DomainCommands domain : domains) {
            total += domain.handlers().size();
            unique.addAll(domain.handlers().keySet());
        }
        assertEquals(total, unique.size());

        coordinator.execute(console, new String[] {});
        assertEquals(plain(Messages.of(translator, TranslationKey.TOOLKIT_USAGE)), plain(consoleMessages.getFirst()));

        consoleMessages.clear();
        coordinator.execute(console, new String[] {"rules"});
        assertEquals(
                plain(Messages.of(translator, TranslationKey.TOOLKIT_RULES, translator.get(TranslationKey.TOOLKIT_RULES_TEXT))),
                plain(consoleMessages.getFirst())
        );

        consoleMessages.clear();
        coordinator.execute(console, new String[] {"bogus"});
        assertEquals(plain(Messages.of(translator, TranslationKey.CMD_UNKNOWN_SUB, "bogus")), plain(consoleMessages.getFirst()));

        assertEquals(List.of("whois"), List.copyOf(coordinator.suggest(console, new String[] {"wh"})));
        assertEquals(List.of("clear"), List.copyOf(coordinator.suggest(console, new String[] {"weather", "c"})));
    }

    @Test
    void testRootAliasesFollowConfig() {
        Map<String, SubcommandHandler> aliases = new NexusConfig.CommandsSettings(true, Set.of("kill")).enabled(ToolkitModule.rootAliases(domains));
        for (String name : List.of("spawn", "home", "tpa", "rtp", "fly", "heal", "ec", "wb", "kit", "kick", "r", "ext")) {
            assertTrue(aliases.containsKey(name), name);
        }
        assertFalse(aliases.containsKey("kill"));
        assertEquals(itemsCommands.enderchestHandler(), aliases.get("ec"));
        assertEquals(itemsCommands.workbenchHandler(), aliases.get("wb"));
        assertTrue(new NexusConfig.CommandsSettings(false, Set.of()).enabled(ToolkitModule.rootAliases(domains)).isEmpty());
    }

    @Test
    void testOuterGatesAcceptLegacyGrants() throws Exception {
        SubcommandHandler rules = serverCommands.rulesHandler();
        RootAliasCommand alias = new RootAliasCommand(rules, translator, new LoginGate());
        ZnRootCommand root = new ZnRootCommand(translator);
        root.registerHandler("rules", "rl", rules);
        String expected = plain(Messages.of(translator, TranslationKey.TOOLKIT_RULES, translator.get(TranslationKey.TOOLKIT_RULES_TEXT)));

        for (String grant : List.of("zn.toolkit.rules", "zn.toolkit.admin", "zn.admin", "zn.server.rules")) {
            List<Component> received = new ArrayList<>();
            CommandSender sender = createPlayer(UUID.randomUUID(), "Legacy", Set.of(grant), received);
            assertTrue(alias.canUse(sender), grant);
            alias.execute(createSource(sender), new String[] {});
            assertEquals(expected, plain(received.getFirst()), grant);
            received.clear();
            root.execute(createSource(sender), new String[] {"rules"});
            assertEquals(expected, plain(received.getFirst()), grant);
        }

        List<Component> received = new ArrayList<>();
        CommandSender mod = createPlayer(UUID.randomUUID(), "Mod", Set.of("zn.toolkit.mod"), received);
        new RootAliasCommand(moderationCommands.handler("mute"), translator, new LoginGate()).execute(createSource(mod), new String[] {});
        assertEquals(plain(Messages.of(translator, TranslationKey.TOOLKIT_USAGE_TARGET, "mute")), plain(received.getFirst()));

        received.clear();
        CommandSender nobody = createPlayer(UUID.randomUUID(), "Nobody", Set.of(), received);
        assertFalse(alias.canUse(nobody));
        alias.execute(createSource(nobody), new String[] {});
        assertEquals(plain(Messages.of(translator, TranslationKey.CMD_NO_PERMISSION)), plain(received.getFirst()));
    }

    @Test
    void testPrankCommand() {
        assertTrue(playerCommands.prankHandler().allowConsole());
        assertEquals("zn.player.prank", playerCommands.prankHandler().permission());
        playerCommands.execute(console, new String[] {"prank"});
        assertEquals(plain(Messages.of(translator, TranslationKey.TOOLKIT_PRANK_USAGE)), plain(consoleMessages.getFirst()));

        consoleMessages.clear();
        playerCommands.execute(console, new String[] {"prank", "OfflineTarget", "1"});
        assertEquals(plain(Messages.of(translator, TranslationKey.TOOLKIT_PLAYER_OFFLINE)), plain(consoleMessages.getFirst()));

        assertEquals(List.of("1"), List.copyOf(playerCommands.prankHandler().suggest(console, new String[] {"Nobody", "1"})));
        assertEquals(List.of("5", "5.5"), List.copyOf(playerCommands.prankHandler().suggest(console, new String[] {"Nobody", "5"})));
    }

    private static String plain(Component component) {
        return PlainTextComponentSerializer.plainText().serialize(component);
    }

    private static ToolkitData createTestData() {
        try {
            return new ToolkitData(null, Files.createTempDirectory("toolkit"));
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private static Player createPlayer(UUID uuid, String name, Set<String> permissions, List<Component> received) {
        return (Player) Proxy.newProxyInstance(
                Player.class.getClassLoader(),
                new Class<?>[] {Player.class},
                (proxy, method, args) -> {
                    switch (method.getName()) {
                        case "getUniqueId":
                            return uuid;
                        case "getName":
                            return name;
                        case "hasPermission":
                            return permissions.contains(args[0]);
                        case "sendMessage":
                            if (args != null && args.length > 0 && args[0] instanceof Component c) {
                                received.add(c);
                            }
                            return null;
                        case "equals":
                            return proxy == args[0];
                        case "hashCode":
                            return uuid.hashCode();
                        case "toString":
                            return "MockPlayer[" + name + "]";
                        default:
                            return defaultValue(method.getReturnType());
                    }
                }
        );
    }

    private static CommandSender createConsole(Set<String> permissions, List<Component> received) {
        return (CommandSender) Proxy.newProxyInstance(
                CommandSender.class.getClassLoader(),
                new Class<?>[] {CommandSender.class},
                (proxy, method, args) -> {
                    switch (method.getName()) {
                        case "getName":
                            return "CONSOLE";
                        case "hasPermission":
                            return permissions.contains(args[0]);
                        case "sendMessage":
                            if (args != null && args.length > 0 && args[0] instanceof Component c) {
                                received.add(c);
                            }
                            return null;
                        case "equals":
                            return proxy == args[0];
                        case "hashCode":
                            return System.identityHashCode(proxy);
                        case "toString":
                            return "MockConsole";
                        default:
                            return defaultValue(method.getReturnType());
                    }
                }
        );
    }

    private static CommandSourceStack createSource(CommandSender sender) {
        return (CommandSourceStack) Proxy.newProxyInstance(
                CommandSourceStack.class.getClassLoader(),
                new Class<?>[] {CommandSourceStack.class},
                (proxy, method, args) -> {
                    switch (method.getName()) {
                        case "getSender":
                            return sender;
                        case "equals":
                            return proxy == args[0];
                        case "hashCode":
                            return System.identityHashCode(proxy);
                        case "toString":
                            return "MockCommandSourceStack";
                        default:
                            return defaultValue(method.getReturnType());
                    }
                }
        );
    }

    private static Object defaultValue(Class<?> type) {
        if (type == boolean.class) {
            return false;
        }
        if (type == int.class) {
            return 0;
        }
        if (type == long.class) {
            return 0L;
        }
        if (type == double.class) {
            return 0.0;
        }
        return null;
    }
}
