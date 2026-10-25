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

import dev.zellys.nexus.command.SubcommandHandler;
import dev.zellys.nexus.common.translation.TranslationKey;
import dev.zellys.nexus.common.translation.Translator;
import dev.zellys.nexus.toolkit.commands.TeleportCommands;
import dev.zellys.nexus.text.Messages;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.lang.reflect.Proxy;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicReference;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

public final class TeleportCommandsTest {

    private Translator translator;
    private ToolkitData data;
    private TeleportCommands teleportCommands;
    private UUID playerUuid;

    @BeforeEach
    void setUp() {
        translator = new Translator("en");
        data = createTestData();
        teleportCommands = new TeleportCommands(null, data, translator);
        playerUuid = UUID.randomUUID();
    }

    @Test
    void testHomeAutocompletionReturnsExistingHomes() {
        Map<String, Object> homes = new ConcurrentHashMap<>();
        World mockWorld = createMockWorld("world");
        homes.put("base", new Location(mockWorld, 10, 64, 10));
        homes.put("farm", new Location(mockWorld, 20, 64, 20));
        homes.put("nether", new Location(mockWorld, 30, 64, 30));
        data.homesData.put(playerUuid.toString(), homes);

        Player player = createPlayer(playerUuid, "TestPlayer", Set.of("zn.teleport.home"), new ArrayList<>());
        CommandSourceStack source = createSource(player);

        Collection<String> allHomeSuggestions = teleportCommands.homeHandler().suggest(source, new String[] {""});
        assertEquals(List.of("base", "farm", "nether"), new ArrayList<>(allHomeSuggestions));

        Collection<String> filteredHomeSuggestions = teleportCommands.homeHandler().suggest(source, new String[] {"fa"});
        assertEquals(List.of("farm"), new ArrayList<>(filteredHomeSuggestions));

        Collection<String> delHomeSuggestions = teleportCommands.delhomeHandler().suggest(source, new String[] {"n"});
        assertEquals(List.of("nether"), new ArrayList<>(delHomeSuggestions));

        Collection<String> nonMatchingSuggestions = teleportCommands.homeHandler().suggest(source, new String[] {"xyz"});
        assertTrue(nonMatchingSuggestions.isEmpty());

        Collection<String> routerHomeSuggestions = teleportCommands.suggest(source, new String[] {"home", "b"});
        assertEquals(List.of("base"), new ArrayList<>(routerHomeSuggestions));
    }

    @Test
    void testWarpAutocompletionReturnsExistingWarps() {
        World mockWorld = createMockWorld("world");
        data.warpsData.put("pvp", new Location(mockWorld, 100, 70, 100));
        data.warpsData.put("shop", new Location(mockWorld, 200, 70, 200));
        data.warpsData.put("spawn", new Location(mockWorld, 0, 70, 0));

        Player player = createPlayer(playerUuid, "TestPlayer", Set.of("zn.teleport.warp"), new ArrayList<>());
        CommandSourceStack source = createSource(player);

        Collection<String> allWarps = teleportCommands.warpHandler().suggest(source, new String[] {""});
        assertEquals(List.of("pvp", "shop", "spawn"), new ArrayList<>(allWarps));

        Collection<String> filteredWarps = teleportCommands.warpHandler().suggest(source, new String[] {"sh"});
        assertEquals(List.of("shop"), new ArrayList<>(filteredWarps));

        Collection<String> delWarpSuggestions = teleportCommands.delwarpHandler().suggest(source, new String[] {"pv"});
        assertEquals(List.of("pvp"), new ArrayList<>(delWarpSuggestions));

        Collection<String> warpInfoSuggestions = teleportCommands.warpinfoHandler().suggest(source, new String[] {"sp"});
        assertEquals(List.of("spawn"), new ArrayList<>(warpInfoSuggestions));

        Collection<String> routerWarpSuggestions = teleportCommands.suggest(source, new String[] {"warp", "p"});
        assertEquals(List.of("pvp"), new ArrayList<>(routerWarpSuggestions));
    }

    @Test
    void testPermissionCheckingPermitsAuthorizedAndRejectsUnauthorized() {
        List<Component> deniedMessages = new ArrayList<>();
        Player unauthorizedPlayer = createPlayer(playerUuid, "TestPlayer", Set.of("zn.other"), deniedMessages);
        CommandSourceStack unauthorizedSource = createSource(unauthorizedPlayer);

        teleportCommands.spawnHandler().execute(unauthorizedSource, new String[] {});
        assertEquals(1, deniedMessages.size());
        assertEquals(
                PlainTextComponentSerializer.plainText().serialize(Messages.of(translator, TranslationKey.CMD_NO_PERMISSION)),
                PlainTextComponentSerializer.plainText().serialize(deniedMessages.getFirst())
        );

        deniedMessages.clear();
        teleportCommands.execute(unauthorizedSource, new String[] {"spawn"});
        assertEquals(1, deniedMessages.size());
        assertEquals(
                PlainTextComponentSerializer.plainText().serialize(Messages.of(translator, TranslationKey.CMD_NO_PERMISSION)),
                PlainTextComponentSerializer.plainText().serialize(deniedMessages.getFirst())
        );

        List<Component> authorizedMessages = new ArrayList<>();
        Player authorizedPlayer = createPlayer(playerUuid, "TestPlayer", Set.of("zn.teleport.spawn"), authorizedMessages);
        CommandSourceStack authorizedSource = createSource(authorizedPlayer);

        World mockWorld = createMockWorld("world");
        data.spawnData.put("spawn", new Location(mockWorld, 0, 64, 0));

        teleportCommands.spawnHandler().execute(authorizedSource, new String[] {});
        assertEquals(1, authorizedMessages.size());
        assertEquals(
                PlainTextComponentSerializer.plainText().serialize(Messages.of(translator, TranslationKey.TOOLKIT_SPAWN_TELEPORT)),
                PlainTextComponentSerializer.plainText().serialize(authorizedMessages.getFirst())
        );

        assertTrue(teleportCommands.hasPermission(authorizedPlayer, "spawn"));
        assertFalse(teleportCommands.hasPermission(unauthorizedPlayer, "spawn"));

        Player adminPlayer = createPlayer(UUID.randomUUID(), "AdminPlayer", Set.of("zn.admin"), new ArrayList<>());
        assertTrue(teleportCommands.hasPermission(adminPlayer, "setspawn"));
        assertTrue(teleportCommands.hasPermission(adminPlayer, "tpo"));

        Player legacyAdminPlayer = createPlayer(UUID.randomUUID(), "LegacyAdmin", Set.of("zn.toolkit.admin"), new ArrayList<>());
        assertTrue(teleportCommands.hasPermission(legacyAdminPlayer, "setspawn"));
        assertTrue(teleportCommands.hasPermission(legacyAdminPlayer, "tphere"));

        Player legacyNodePlayer = createPlayer(UUID.randomUUID(), "LegacyPlayer", Set.of("zn.toolkit.home"), new ArrayList<>());
        assertTrue(teleportCommands.hasPermission(legacyNodePlayer, "home"));
        assertFalse(teleportCommands.hasPermission(legacyNodePlayer, "warp"));
    }

    @Test
    void testConsoleSenderRejectedOnPlayerOnlyCommands() {
        List<Component> consoleMessages = new ArrayList<>();
        CommandSender consoleSender = createConsole(Set.of("zn.admin"), consoleMessages);
        CommandSourceStack consoleSource = createSource(consoleSender);

        teleportCommands.execute(consoleSource, new String[] {"spawn"});
        assertEquals(1, consoleMessages.size());
        assertEquals(
                PlainTextComponentSerializer.plainText().serialize(Messages.of(translator, TranslationKey.CMD_PLAYER_ONLY)),
                PlainTextComponentSerializer.plainText().serialize(consoleMessages.getFirst())
        );

        consoleMessages.clear();
        teleportCommands.homeHandler().execute(consoleSource, new String[] {});
        assertEquals(1, consoleMessages.size());
        assertEquals(
                PlainTextComponentSerializer.plainText().serialize(Messages.of(translator, TranslationKey.CMD_PLAYER_ONLY)),
                PlainTextComponentSerializer.plainText().serialize(consoleMessages.getFirst())
        );

        consoleMessages.clear();
        teleportCommands.settprHandler().execute(consoleSource, new String[] {"-500", "500"});
        assertEquals(1, consoleMessages.size());
        assertEquals(new ToolkitData.TprRange(-500, 500), data.tprRange());
    }

    @Test
    void testHandlerBridgesAndSubcommandRouting() {
        assertNotNull(teleportCommands.spawnHandler());
        assertNotNull(teleportCommands.setspawnHandler());
        assertNotNull(teleportCommands.homeHandler());
        assertNotNull(teleportCommands.sethomeHandler());
        assertNotNull(teleportCommands.delhomeHandler());
        assertNotNull(teleportCommands.homesHandler());
        assertNotNull(teleportCommands.warpHandler());
        assertNotNull(teleportCommands.setwarpHandler());
        assertNotNull(teleportCommands.delwarpHandler());
        assertNotNull(teleportCommands.warpsHandler());
        assertNotNull(teleportCommands.tpaHandler());
        assertNotNull(teleportCommands.tpahereHandler());
        assertNotNull(teleportCommands.tpacceptHandler());
        assertNotNull(teleportCommands.tpdenyHandler());
        assertNotNull(teleportCommands.tpacancelHandler());
        assertNotNull(teleportCommands.tpaallHandler());
        assertNotNull(teleportCommands.tprHandler());
        assertNotNull(teleportCommands.rtpHandler());
        assertNotNull(teleportCommands.settprHandler());
        assertNotNull(teleportCommands.backHandler());
        assertNotNull(teleportCommands.topHandler());
        assertNotNull(teleportCommands.bottomHandler());
        assertNotNull(teleportCommands.jumpHandler());
        assertNotNull(teleportCommands.tpoHandler());
        assertNotNull(teleportCommands.tphereHandler());
        assertNotNull(teleportCommands.tpallHandler());
        assertNotNull(teleportCommands.tpposHandler());

        assertEquals(teleportCommands.tprHandler(), teleportCommands.handler("rtp"));
        assertEquals(teleportCommands.spawnHandler(), teleportCommands.handler("spawn"));

        SubcommandHandler spawnHandler = teleportCommands.spawnHandler();
        assertEquals("zn.teleport.spawn", spawnHandler.permission());
        assertFalse(spawnHandler.allowConsole());

        SubcommandHandler settprHandler = teleportCommands.settprHandler();
        assertEquals("zn.teleport.settpr", settprHandler.permission());
        assertTrue(settprHandler.allowConsole());
    }

    @Test
    void testExpiredTpaRequestIsTreatedAsAbsent() {
        TeleportCommands shortLived = new TeleportCommands(null, data, translator, 1L);
        List<Component> messages = new ArrayList<>();
        Player target = createPlayer(playerUuid, "Target", Set.of("zn.teleport.tpa"), messages);
        CommandSourceStack source = createSource(target);

        data.tpaRequests.put(playerUuid, new ToolkitData.TpaRequest(UUID.randomUUID(), playerUuid, false, System.currentTimeMillis() - 5_000L));
        shortLived.tpacceptHandler().execute(source, new String[] {});
        assertEquals(
                PlainTextComponentSerializer.plainText().serialize(Messages.of(translator, TranslationKey.TOOLKIT_REQUEST_EXPIRED)),
                PlainTextComponentSerializer.plainText().serialize(messages.getFirst())
        );
        assertFalse(data.tpaRequests.containsKey(playerUuid));

        messages.clear();
        data.tpaRequests.put(playerUuid, new ToolkitData.TpaRequest(UUID.randomUUID(), playerUuid, false, System.currentTimeMillis()));
        shortLived.tpdenyHandler().execute(source, new String[] {});
        assertEquals(
                PlainTextComponentSerializer.plainText().serialize(Messages.of(translator, TranslationKey.TOOLKIT_REQUEST_DENIED)),
                PlainTextComponentSerializer.plainText().serialize(messages.getFirst())
        );

        messages.clear();
        shortLived.tpdenyHandler().execute(source, new String[] {});
        assertEquals(
                PlainTextComponentSerializer.plainText().serialize(Messages.of(translator, TranslationKey.TOOLKIT_NO_REQUEST)),
                PlainTextComponentSerializer.plainText().serialize(messages.getFirst())
        );
    }

    @Test
    void testMissingArgumentsShowUsage() {
        List<Component> messages = new ArrayList<>();
        CommandSourceStack admin = createSource(createPlayer(playerUuid, "Admin", Set.of("zn.admin"), messages));
        Map<String, Component> expected = new java.util.LinkedHashMap<>();
        expected.put("tpa", Messages.of(translator, TranslationKey.TOOLKIT_USAGE_TARGET, "tpa"));
        expected.put("tpahere", Messages.of(translator, TranslationKey.TOOLKIT_USAGE_TARGET, "tpahere"));
        expected.put("tpo", Messages.of(translator, TranslationKey.TOOLKIT_USAGE_TARGET, "tpo"));
        expected.put("tphere", Messages.of(translator, TranslationKey.TOOLKIT_USAGE_TARGET, "tphere"));
        expected.put("delhome", Messages.of(translator, TranslationKey.TOOLKIT_USAGE_HOME, "delhome"));
        expected.put("renamehome", Messages.of(translator, TranslationKey.TOOLKIT_USAGE_RENAMEHOME));
        expected.put("setwarp", Messages.of(translator, TranslationKey.TOOLKIT_USAGE_WARP, "setwarp"));
        expected.put("delwarp", Messages.of(translator, TranslationKey.TOOLKIT_USAGE_WARP, "delwarp"));
        expected.put("warpinfo", Messages.of(translator, TranslationKey.TOOLKIT_USAGE_WARP, "warpinfo"));
        expected.put("settpr", Messages.of(translator, TranslationKey.TOOLKIT_USAGE_SETTPR));
        expected.put("tppos", Messages.of(translator, TranslationKey.TOOLKIT_USAGE_TPPOS));
        for (Map.Entry<String, Component> entry : expected.entrySet()) {
            messages.clear();
            teleportCommands.execute(admin, new String[] {entry.getKey()});
            assertEquals(1, messages.size(), entry.getKey());
            assertEquals(
                    PlainTextComponentSerializer.plainText().serialize(entry.getValue()),
                    PlainTextComponentSerializer.plainText().serialize(messages.getFirst()),
                    entry.getKey()
            );
        }

        messages.clear();
        teleportCommands.execute(admin, new String[] {"tppos", "1", "x", "3"});
        assertEquals(
                PlainTextComponentSerializer.plainText().serialize(Messages.of(translator, TranslationKey.TOOLKIT_USAGE_TPPOS)),
                PlainTextComponentSerializer.plainText().serialize(messages.getFirst())
        );
    }

    @Test
    void testFamilyNodesCoverRelatedTeleportActions() {
        Player homeOnly = createPlayer(playerUuid, "Home", Set.of("zn.teleport.home"), new ArrayList<>());
        assertTrue(teleportCommands.hasPermission(homeOnly, "sethome"));
        assertTrue(teleportCommands.hasPermission(homeOnly, "homes"));
        assertFalse(teleportCommands.hasPermission(homeOnly, "setwarp"));

        Player tpaOnly = createPlayer(playerUuid, "Tpa", Set.of("zn.teleport.tpa"), new ArrayList<>());
        assertTrue(teleportCommands.hasPermission(tpaOnly, "tpaccept"));
        assertFalse(teleportCommands.hasPermission(tpaOnly, "tpaall"));

        Player rtpOnly = createPlayer(playerUuid, "Rtp", Set.of("zn.teleport.rtp"), new ArrayList<>());
        assertTrue(teleportCommands.hasPermission(rtpOnly, "rtp"));
        assertTrue(teleportCommands.rtpHandler().canUse(rtpOnly));
    }

    private static ToolkitData createTestData() {
        try {
            return new ToolkitData(null, Files.createTempDirectory("toolkit"));
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private static World createMockWorld(String name) {
        return (World) Proxy.newProxyInstance(
                World.class.getClassLoader(),
                new Class<?>[] { World.class },
                (proxy, method, args) -> {
                    if (method.getName().equals("getName")) return name;
                    if (method.getName().equals("equals")) return proxy == args[0];
                    if (method.getName().equals("hashCode")) return name.hashCode();
                    if (method.getName().equals("toString")) return "MockWorld[" + name + "]";
                    Class<?> returnType = method.getReturnType();
                    if (returnType == boolean.class) return false;
                    if (returnType == int.class) return 0;
                    if (returnType == long.class) return 0L;
                    if (returnType == double.class) return 0.0;
                    return null;
                }
        );
    }

    private static Player createPlayer(UUID uuid, String name, Set<String> permissions, List<Component> receivedMessages) {
        World mockWorld = createMockWorld("world");
        AtomicReference<Location> playerLocation = new AtomicReference<>(new Location(mockWorld, 0, 64, 0));

        return (Player) Proxy.newProxyInstance(
                Player.class.getClassLoader(),
                new Class<?>[] { Player.class },
                (proxy, method, args) -> {
                    String methodName = method.getName();
                    if (methodName.equals("getUniqueId")) return uuid;
                    if (methodName.equals("getName")) return name;
                    if (methodName.equals("hasPermission") && args != null && args.length > 0) {
                        return permissions.contains(args[0]);
                    }
                    if (methodName.equals("sendMessage") && args != null && args.length > 0) {
                        if (args[0] instanceof Component c) {
                            receivedMessages.add(c);
                        }
                        return null;
                    }
                    if (methodName.equals("getLocation")) return playerLocation.get();
                    if (methodName.equals("getWorld")) return playerLocation.get().getWorld();
                    if (methodName.equals("teleportAsync") && args != null && args.length > 0) {
                        if (args[0] instanceof Location loc) {
                            playerLocation.set(loc);
                        }
                        return CompletableFuture.completedFuture(true);
                    }
                    if (methodName.equals("equals")) return proxy == args[0];
                    if (methodName.equals("hashCode")) return uuid.hashCode();
                    if (methodName.equals("toString")) return "MockPlayer[" + name + "]";
                    Class<?> returnType = method.getReturnType();
                    if (returnType == boolean.class) return false;
                    if (returnType == int.class) return 0;
                    if (returnType == long.class) return 0L;
                    if (returnType == double.class) return 0.0;
                    return null;
                }
        );
    }

    private static CommandSender createConsole(Set<String> permissions, List<Component> receivedMessages) {
        return (CommandSender) Proxy.newProxyInstance(
                CommandSender.class.getClassLoader(),
                new Class<?>[] { CommandSender.class },
                (proxy, method, args) -> {
                    String methodName = method.getName();
                    if (methodName.equals("getName")) return "CONSOLE";
                    if (methodName.equals("hasPermission") && args != null && args.length > 0) {
                        return permissions.contains(args[0]);
                    }
                    if (methodName.equals("sendMessage") && args != null && args.length > 0) {
                        if (args[0] instanceof Component c) {
                            receivedMessages.add(c);
                        }
                        return null;
                    }
                    if (methodName.equals("equals")) return proxy == args[0];
                    if (methodName.equals("hashCode")) return System.identityHashCode(proxy);
                    if (methodName.equals("toString")) return "MockConsole";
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
                    if (method.getName().equals("getSender")) return sender;
                    if (method.getName().equals("equals")) return proxy == args[0];
                    if (method.getName().equals("hashCode")) return System.identityHashCode(proxy);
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
