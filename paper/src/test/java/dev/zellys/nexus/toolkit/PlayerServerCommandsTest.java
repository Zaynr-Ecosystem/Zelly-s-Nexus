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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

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
        assertEquals(List.of("backup", "broadcast", "broadcastworld", "motd", "rules", "time", "weather"), List.copyOf(serverCommands.suggest(console, new String[] {""})));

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

        consoleMessages.clear();
        playerCommands.execute(console, new String[] {"mail", "sendall", "hello"});
        assertEquals(plain(Messages.of(translator, TranslationKey.CMD_NO_PERMISSION)), plain(consoleMessages.getFirst()));
        assertTrue(dev.zellys.nexus.toolkit.commands.player.MailCommand.format(console.getSender(), new String[] {"sendall", "hi", "all"}, 1)
            .matches("\\[\\d{4}-\\d{2}-\\d{2} \\d{2}:\\d{2}] " + java.util.regex.Pattern.quote(console.getSender().getName()) + ": hi all"));

        assertTrue(playerCommands.healHandler().allowConsole());
        assertTrue(playerCommands.msgHandler().allowConsole());
        assertTrue(playerCommands.mailHandler().allowConsole());
        assertFalse(itemsCommands.hatHandler().allowConsole());
        assertNull(playerCommands.handler("r"));
        assertEquals("zn.player.reply", playerCommands.replyHandler().permission());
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
        dev.zellys.nexus.text.Unthrottled.apply();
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
        assertEquals(plain(Messages.of(translator, TranslationKey.TOOLKIT_USAGE_TARGET, "mute <player>")), plain(consoleMessages.getFirst()));

        consoleMessages.clear();
        moderationCommands.execute(console, new String[] {"kick", "Nobody", "spam"});
        assertEquals(plain(Messages.of(translator, TranslationKey.TOOLKIT_BAN_DISABLED)), plain(consoleMessages.getFirst()));

        consoleMessages.clear();
        moderationCommands.execute(console, new String[] {"vanish"});
        assertEquals(plain(Messages.of(translator, TranslationKey.CMD_PLAYER_ONLY)), plain(consoleMessages.getFirst()));

        assertNull(moderationCommands.handler("ext"));
        assertNull(moderationCommands.handler("extinguish"));
        assertEquals("zn.moderation.kick", moderationCommands.handler("kick").permission());
        assertFalse(moderationCommands.handler("vanish").allowConsole());
        assertEquals(List.of("kick", "kickall"), List.copyOf(moderationCommands.suggest(console, new String[] {"ki"})));

        Player mod = createPlayer(UUID.randomUUID(), "Mod", Set.of("zn.toolkit.mod"), new ArrayList<>());
        assertTrue(moderationCommands.hasPermission(mod, "kick"));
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
                "spawn", "setspawn", "home", "sethome", "delhome", "homes", "renamehome",
                "tpa", "tpahere", "tpaccept", "tpdeny", "tpacancel", "tptoggle", "rtp",
                "settpr", "back", "top", "bottom", "jump", "tphere", "tpall", "tppos",
                "heal", "feed", "fly", "god", "workbench", "enderchest", "disposal", "hat", "ping", "getpos",
                "speed", "nick", "realname", "msg", "reply", "msgtoggle", "socialspy", "near", "mail", "seen", "helpop",
                "more", "repair", "unlimited", "gamemode",
                "time", "weather", "motd", "rules", "broadcast", "powertool",
                "kit", "kits", "createkit", "delkit", "showkit", "kitreset",
                "kick", "kickall", "vanish", "mute", "unmute", "sudo", "whois"
        );
        for (String name : previousSubcommands) {
            assertNotNull(coordinator.domainOf(name), name);
        }
        assertNull(coordinator.domainOf("tpr"));
        assertNull(coordinator.domainOf("r"));
        assertNull(coordinator.domainOf("ext"));
        for (String removed : List.of("warp", "jail", "burn", "kill", "tpo", "suicide", "give", "list")) {
            assertNull(coordinator.domainOf(removed), removed);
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
    void testToolkitRootAliasesAreRemovedAndHandlersRemainUnderZn() {
        assertFalse(java.util.Arrays.stream(ToolkitModule.class.getDeclaredMethods())
                .anyMatch(m -> m.getName().equals("rootAliases")));
        assertNotNull(itemsCommands.enderchestHandler());
        assertNotNull(itemsCommands.workbenchHandler());
    }

    @Test
    void testOuterGatesAcceptLegacyGrants() throws Exception {
        SubcommandHandler rules = serverCommands.rulesHandler();
        ZnRootCommand root = new ZnRootCommand(translator);
        root.registerHandler("rules", "rl", rules);
        root.registerHandler("mute", null, moderationCommands.handler("mute"));
        String expected = plain(Messages.of(translator, TranslationKey.TOOLKIT_RULES, translator.get(TranslationKey.TOOLKIT_RULES_TEXT)));

        for (String grant : List.of("zn.toolkit.rules", "zn.toolkit.admin", "zn.admin", "zn.server.rules")) {
            List<Component> received = new ArrayList<>();
            CommandSender sender = createPlayer(UUID.randomUUID(), "Legacy", Set.of(grant), received);
            assertTrue(rules.canUse(sender), grant);
            root.execute(createSource(sender), new String[] {"rules"});
            assertEquals(expected, plain(received.getFirst()), grant);
        }

        List<Component> received = new ArrayList<>();
        CommandSender mod = createPlayer(UUID.randomUUID(), "Mod", Set.of("zn.toolkit.mod"), received);
        root.execute(createSource(mod), new String[] {"mute"});
        assertEquals(plain(Messages.of(translator, TranslationKey.TOOLKIT_USAGE_TARGET, "mute <player>")), plain(received.getFirst()));

        received.clear();
        CommandSender nobody = createPlayer(UUID.randomUUID(), "Nobody", Set.of(), received);
        assertFalse(rules.canUse(nobody));
        root.execute(createSource(nobody), new String[] {"rules"});
        assertEquals(plain(Messages.of(translator, TranslationKey.CMD_NO_PERMISSION)), plain(received.getFirst()));
    }

    @Test
    void testPrankCommand() {
        assertTrue(playerCommands.prankHandler().allowConsole());
        assertEquals("zn.player.prank", playerCommands.prankHandler().permission());

        playerCommands.execute(console, new String[] {"prank"});
        assertEquals(plain(Messages.of(translator, TranslationKey.CLIENTMOD_FEATURE_DISABLED)), plain(consoleMessages.getFirst()));
        assertTrue(playerCommands.prankHandler().suggest(console, new String[] {"Nobody", "1"}).isEmpty());

        dev.zellys.nexus.integration.ClientModBridge.activateClientMod(null, dev.zellys.nexus.api.ClientModEnvironment.clientmodDefault());
        try {
            consoleMessages.clear();
            playerCommands.execute(console, new String[] {"prank"});
            assertEquals(plain(Messages.of(translator, TranslationKey.TOOLKIT_PRANK_USAGE)), plain(consoleMessages.getFirst()));

            consoleMessages.clear();
            playerCommands.execute(console, new String[] {"prank", "OfflineTarget", "1"});
            assertEquals(plain(Messages.of(translator, TranslationKey.TOOLKIT_PLAYER_OFFLINE)), plain(consoleMessages.getFirst()));

            assertEquals(List.of("1"), List.copyOf(playerCommands.prankHandler().suggest(console, new String[] {"Nobody", "1"})));
            assertEquals(List.of("5", "5.5"), List.copyOf(playerCommands.prankHandler().suggest(console, new String[] {"Nobody", "5"})));
        } finally {
            dev.zellys.nexus.integration.ClientModBridge.activateClientMod(null, null);
        }
    }

    @Test
    void testBanListAndMenuRoutingDoNotBanKeywords() throws Exception {
        dev.zellys.nexus.ban.BanAudit audit = new dev.zellys.nexus.ban.BanAudit(Files.createTempDirectory("banaudit").resolve("ban-audit.yml"), 50);
        dev.zellys.nexus.ban.BanService banService = new dev.zellys.nexus.ban.BanService(null, new NexusConfig.BanSettings(), audit);
        ModerationCommands modWithBans = new ModerationCommands(null, data, translator, 100, banService);

        consoleMessages.clear();
        modWithBans.execute(console, new String[] {"ban", "list"});
        assertEquals(plain(Messages.of(translator, TranslationKey.BAN_LIST_EMPTY)), plain(consoleMessages.getFirst()));
        assertTrue(banService.activeBans().isEmpty());

        consoleMessages.clear();
        modWithBans.execute(console, new String[] {"ban", "menu"});
        assertEquals(plain(Messages.of(translator, TranslationKey.TOOLKIT_USAGE_TARGET, "ban <player|ip|list|menu> [duration] [reason] [--ip]")), plain(consoleMessages.getFirst()));
        assertFalse(banService.activeBans().containsKey("menu"));

        consoleMessages.clear();
        modWithBans.execute(console, new String[] {"ban", "Griefer", "Cheating"});
        assertEquals(plain(Messages.of(translator, TranslationKey.TOOLKIT_BANNED, "Griefer", "Cheating")), plain(consoleMessages.getFirst()));
        assertTrue(banService.activeBans().containsKey("Griefer"));

        consoleMessages.clear();
        modWithBans.execute(console, new String[] {"ban", "list"});
        assertEquals(2, consoleMessages.size());
        assertEquals(plain(Messages.of(translator, TranslationKey.BAN_LIST_HEADER, 1)), plain(consoleMessages.get(0)));
        assertTrue(plain(consoleMessages.get(1)).contains("Griefer"));
        assertFalse(banService.activeBans().containsKey("list"));

        assertTrue(modWithBans.handler("ban").suggest(console, new String[] {"l"}).contains("list"));
        assertTrue(modWithBans.handler("ban").suggest(console, new String[] {"m"}).contains("menu"));
    }

    @Test
    void testToolkitSubcommandGatesAdminMenuAndAllowsAuthorizedConvenience() throws Exception {
        ToolkitSubcommand coordinator = new ToolkitSubcommand(null, data, domains);
        assertEquals("zn.toolkit.admin", coordinator.permission());
        String noPerm = plain(Messages.of(translator, TranslationKey.CMD_NO_PERMISSION));

        List<Component> nobodyMsgs = new ArrayList<>();
        CommandSender nobody = createPlayer(UUID.randomUUID(), "Nobody", Set.of(), nobodyMsgs);
        CommandSourceStack nobodySource = createSource(nobody);
        assertFalse(coordinator.canUse(nobody));

        dev.zellys.nexus.text.Unthrottled.apply();
        coordinator.execute(nobodySource, new String[] {});
        assertEquals(noPerm, plain(nobodyMsgs.getLast()));

        coordinator.execute(nobodySource, new String[] {"menu"});
        assertEquals(noPerm, plain(nobodyMsgs.getLast()));

        coordinator.execute(nobodySource, new String[] {"bogus"});
        assertEquals(noPerm, plain(nobodyMsgs.getLast()));

        dev.zellys.nexus.command.ZnRootCommand root = new dev.zellys.nexus.command.ZnRootCommand(translator);
        root.registerCommand("toolkit", "tools", coordinator);

        nobodyMsgs.clear();
        root.execute(nobodySource, new String[] {"toolkit"});
        assertEquals(noPerm, plain(nobodyMsgs.getLast()));
        assertFalse(root.suggest(nobodySource, new String[] {""}).contains("toolkit"));

        nobodyMsgs.clear();
        root.execute(nobodySource, new String[] {"rules"});
        assertEquals(noPerm, plain(nobodyMsgs.getLast()));

        List<Component> rulesMsgs = new ArrayList<>();
        CommandSender rulesPlayer = createPlayer(UUID.randomUUID(), "Reader", Set.of("zn.toolkit.rules"), rulesMsgs);
        assertFalse(coordinator.canUse(rulesPlayer));
        assertTrue(coordinator.canUseAction(rulesPlayer, "rules"));
        root.execute(createSource(rulesPlayer), new String[] {"rules"});
        assertEquals(
                plain(Messages.of(translator, TranslationKey.TOOLKIT_RULES, translator.get(TranslationKey.TOOLKIT_RULES_TEXT))),
                plain(rulesMsgs.getFirst())
        );

        List<Component> adminMsgs = new ArrayList<>();
        CommandSender admin = createPlayer(UUID.randomUUID(), "Admin", Set.of("zn.toolkit.admin"), adminMsgs);
        assertTrue(coordinator.canUse(admin));
        root.execute(createSource(admin), new String[] {"toolkit"});
        assertEquals(plain(Messages.of(translator, TranslationKey.TOOLKIT_USAGE)), plain(adminMsgs.getFirst()));
        assertTrue(root.suggest(createSource(admin), new String[] {""}).contains("toolkit"));
        assertTrue(coordinator.suggest(nobodySource, new String[] {""}).isEmpty());
        assertTrue(coordinator.suggest(nobodySource, new String[] {"heal", ""}).isEmpty());
        assertEquals(List.of("rules"), coordinator.suggest(createSource(rulesPlayer), new String[] {""}).stream().toList());
        assertTrue(coordinator.suggest(createSource(rulesPlayer), new String[] {"heal", ""}).isEmpty());
    }

    @Test
    void testDefaultModerationReasonIsLocalized() {
        Translator spanish = new Translator("es");
        ModerationCommands esMod = new ModerationCommands(null, data, spanish, 100, null);
        List<Component> msgs = new ArrayList<>();
        CommandSourceStack esConsole = createSource(createConsole(Set.of("zn.admin"), msgs));
        esMod.execute(esConsole, new String[] {"kickall"});
        assertEquals(
                plain(Messages.of(spanish, TranslationKey.TOOLKIT_KICKED_ALL, spanish.get(TranslationKey.TOOLKIT_DEFAULT_KICK_REASON))),
                plain(msgs.getFirst())
        );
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
                        case "sendActionBar":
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
                        case "sendActionBar":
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
