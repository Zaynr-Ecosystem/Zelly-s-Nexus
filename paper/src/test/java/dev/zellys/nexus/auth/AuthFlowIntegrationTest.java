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
package dev.zellys.nexus.auth;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.zellys.nexus.ZellysNexus;
import dev.zellys.nexus.common.store.YamlStore;
import dev.zellys.nexus.common.translation.TranslationKey;
import dev.zellys.nexus.common.translation.Translator;
import dev.zellys.nexus.config.NexusConfig;
import dev.zellys.nexus.dialog.DialogManager;
import java.io.File;
import java.lang.reflect.Field;
import java.lang.reflect.Proxy;
import java.net.InetSocketAddress;
import java.nio.file.Path;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Server;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.entity.Player;
import org.bukkit.event.block.Action;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.player.PlayerCommandPreprocessEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerMoveEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.plugin.java.JavaPlugin;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import sun.misc.Unsafe;

final class AuthFlowIntegrationTest {
    private static final String LOOPBACK_IP = "127.0.0.1";

    @TempDir
    Path tempDir;

    @Test
    void unauthenticatedPlayerBlockedOnCommandsMovementAndInteraction() throws Exception {
        AuthService service = new AuthService(new YamlStore(tempDir.resolve("auth-block.yml")));
        Translator translator = new Translator("en");
        Server server = mockServer(false, null, null);
        ZellysNexus plugin = allocatePlugin(translator, server, tempDir);
        NexusConfig.AuthSettings settings = authSettings(false, true, false);
        AuthListener listener = new AuthListener(
                plugin, service, PremiumVerifier.disabled(),
                new FloodgateSupport(false, null, msg -> {}),
                settings, 20L, Set.of(), null);

        UUID id = UUID.randomUUID();
        World world = proxyWorld("world");
        Location from = new Location(world, 0.5, 64.0, 0.5, 0.0f, 0.0f);
        List<String> messages = new ArrayList<>();
        Player player = proxyPlayer(
                id, "UnauthedUser", server, world, from, LOOPBACK_IP,
                messages, new ArrayList<>());

        PlayerCommandPreprocessEvent blockedCmd = new PlayerCommandPreprocessEvent(player, "/home base");
        listener.onCommand(blockedCmd);
        assertTrue(blockedCmd.isCancelled(), "Unauthenticated player must be blocked from non-auth commands");
        assertTrue(messages.stream().anyMatch(m -> m.equals(plain(translator, TranslationKey.AUTH_NEED_REGISTER))));

        PlayerCommandPreprocessEvent blockedRootRegister = new PlayerCommandPreprocessEvent(player, "/register Secret12 Secret12");
        listener.onCommand(blockedRootRegister);
        assertTrue(blockedRootRegister.isCancelled(), "Root /register alias must stay blocked before login");

        PlayerCommandPreprocessEvent allowedRegister = new PlayerCommandPreprocessEvent(player, "/zn auth register Secret12 Secret12");
        listener.onCommand(allowedRegister);
        assertFalse(allowedRegister.isCancelled(), "Auth command /zn auth register must be allowed before login");

        PlayerMoveEvent moveBlock = new PlayerMoveEvent(player, from, new Location(world, 1.5, 64.0, 0.5));
        listener.onMove(moveBlock);
        assertTrue(moveBlock.isCancelled(), "Block movement must be cancelled while unauthenticated");

        PlayerMoveEvent headRotationOnly = new PlayerMoveEvent(player, from, new Location(world, 0.5, 64.0, 0.5, 90.0f, 15.0f));
        listener.onMove(headRotationOnly);
        assertFalse(headRotationOnly.isCancelled(), "Head rotation on same block must remain allowed");

        Block block = proxyBlock(world, 2, 64, 2, Material.STONE);
        PlayerInteractEvent interact = new PlayerInteractEvent(
                player, Action.RIGHT_CLICK_BLOCK, null, block, BlockFace.UP, EquipmentSlot.HAND);
        BlockBreakEvent breakEvent = new BlockBreakEvent(block, player);
        BlockPlaceEvent placeEvent = new BlockPlaceEvent(block, null, null, null, player, true, EquipmentSlot.HAND);
        listener.onInteract(interact);
        listener.onBreak(breakEvent);
        listener.onPlace(placeEvent);
        assertTrue(interact.isCancelled());
        assertTrue(breakEvent.isCancelled());
        assertTrue(placeEvent.isCancelled());

        assertEquals(AuthService.AuthResult.OK, service.register(id, LOOPBACK_IP, "Secret12", "UnauthedUser"));
        PlayerCommandPreprocessEvent postLoginCmd = new PlayerCommandPreprocessEvent(player, "/home base");
        PlayerMoveEvent postLoginMove = new PlayerMoveEvent(player, from, new Location(world, 1.5, 64.0, 0.5));
        PlayerInteractEvent postLoginInteract = new PlayerInteractEvent(
                player, Action.RIGHT_CLICK_BLOCK, null, block, BlockFace.UP, EquipmentSlot.HAND);
        listener.onCommand(postLoginCmd);
        listener.onMove(postLoginMove);
        listener.onInteract(postLoginInteract);
        assertFalse(postLoginCmd.isCancelled());
        assertFalse(postLoginMove.isCancelled());
        assertFalse(postLoginInteract.isCancelled());
    }

    @Test
    void validLoginExitsNexusAuthWorldClearsEffectsAndRestoresOriginalLocation() throws Exception {
        World survivalWorld = proxyWorld("world");
        World authWorld = proxyWorld("nexus_auth");
        Server server = mockServer(false, survivalWorld, authWorld);
        Translator translator = new Translator("en");
        ZellysNexus plugin = allocatePlugin(translator, server, tempDir);

        AuthService service = new AuthService(new YamlStore(tempDir.resolve("auth-world.yml")));
        NexusConfig.AuthSettings settings = authSettings(false, true, true);

        Field bukkitServer = Bukkit.class.getDeclaredField("server");
        bukkitServer.setAccessible(true);
        Field worldMgrField = AuthModule.class.getDeclaredField("worldManagerInstance");
        worldMgrField.setAccessible(true);
        Field authServiceField = AuthModule.class.getDeclaredField("serviceInstance");
        authServiceField.setAccessible(true);
        Object prevBukkit = bukkitServer.get(null);
        Object prevMgr = worldMgrField.get(null);
        Object prevService = authServiceField.get(null);

        try {
            bukkitServer.set(null, server);
            AuthWorldManager worldManager = newWorldManager(
                    plugin, settings, tempDir.resolve("auth_locations_world.yml"), authWorld);
            worldMgrField.set(null, worldManager);
            authServiceField.set(null, service);

            assertTrue(worldManager.isAuthWorld(authWorld));
            assertFalse(worldManager.isAuthWorld(survivalWorld));

            UUID id = UUID.randomUUID();
            Location origin = new Location(survivalWorld, 120.5, 72.0, -45.5);
            List<Location> teleports = new ArrayList<>();
            Player player = proxyPlayer(id, "Traveler", server, survivalWorld, origin, LOOPBACK_IP,
                    new ArrayList<>(), teleports);

            assertFalse(AuthModule.isPlayerAuthed(player));
            worldManager.handleUnauthedJoin(player);
            assertEquals(1, teleports.size());
            assertTrue(worldManager.isAuthWorld(teleports.get(0).getWorld()));
            assertNotNull(worldManager.getSavedLocation(id));

            assertEquals(AuthService.AuthResult.OK, service.register(id, LOOPBACK_IP, "Pass1234", "Traveler"));
            service.logout(id);
            assertFalse(AuthModule.isPlayerAuthed(player));
            assertEquals(AuthService.AuthResult.OK, service.login(id, LOOPBACK_IP, "Pass1234", null, null));
            assertTrue(AuthModule.isPlayerAuthed(player));

            AuthModule.onLoginSuccess(plugin, player);
            assertEquals(2, teleports.size());
            assertEquals("world", teleports.get(1).getWorld().getName());
            assertEquals(120.5, teleports.get(1).getX(), 0.01);
            assertEquals(-45.5, teleports.get(1).getZ(), 0.01);
            assertNull(worldManager.getSavedLocation(id));
        } finally {
            authServiceField.set(null, prevService);
            worldMgrField.set(null, prevMgr);
            bukkitServer.set(null, prevBukkit);
        }
    }

    @Test
    void premiumPlayerWithOnlineUuidEntersWithoutPasswordPrompt() throws Exception {
        World survivalWorld = proxyWorld("world");
        World authWorld = proxyWorld("nexus_auth");
        Server server = mockServer(true, survivalWorld, authWorld);
        Translator translator = new Translator("en");
        ZellysNexus plugin = allocatePlugin(translator, server, tempDir);

        AuthService service = new AuthService(new YamlStore(tempDir.resolve("auth-premium.yml")));
        NexusConfig.AuthSettings settings = authSettings(false, true, true);
        PremiumVerifier onlineVerifier = new PremiumVerifier(
                false, false, false, DirectPremiumVerifier.disabled(msg -> {}));

        Field bukkitServer = Bukkit.class.getDeclaredField("server");
        bukkitServer.setAccessible(true);
        Object prevBukkit = bukkitServer.get(null);
        try {
            bukkitServer.set(null, server);
            AuthWorldManager worldManager = newWorldManager(
                    plugin, settings, tempDir.resolve("auth_locations_premium.yml"), authWorld);
            AuthListener listener = new AuthListener(
                    plugin, service, onlineVerifier, new FloodgateSupport(false, null, msg -> {}),
                    settings, 20L, Set.of("login", "register"), worldManager);

            UUID premiumId = UUID.randomUUID();
            List<String> messages = new ArrayList<>();
            List<Location> teleports = new ArrayList<>();
            Player premiumPlayer = proxyPlayer(
                    premiumId, "PremiumUser", server, survivalWorld, new Location(survivalWorld, 0, 64, 0),
                    LOOPBACK_IP, messages, teleports);

            boolean verifiedOnline = AuthModule.isVerifiedOnline(premiumPlayer, server, onlineVerifier);
            assertTrue(verifiedOnline, "Online-mode server player must be verified as online UUID");
            assertFalse(service.autoLoginIfPremium(premiumId, "PremiumUser", LOOPBACK_IP, verifiedOnline),
                    "Unregistered premium UUID requires initial registration first");

            assertEquals(AuthService.AuthResult.OK,
                    service.register(premiumId, LOOPBACK_IP, "InitialPass9", "PremiumUser"));
            service.logout(premiumId);
            assertFalse(service.isAuthed(premiumId, LOOPBACK_IP));

            listener.onJoin(new PlayerJoinEvent(premiumPlayer, Component.text("joined")));

            assertTrue(service.isAuthed(premiumId, LOOPBACK_IP),
                    "Registered verified online-UUID player must auto-login without password");
            assertEquals("premium", service.accountMode(premiumId));
            assertNull(worldManager.getSavedLocation(premiumId));
            assertEquals("world", teleports.get(teleports.size() - 1).getWorld().getName());
            assertFalse(messages.contains(plain(translator, TranslationKey.AUTH_NEED_REGISTER)));
            assertFalse(messages.contains(plain(translator, TranslationKey.AUTH_NEED_LOGIN)));
            assertTrue(messages.contains(plain(translator, TranslationKey.AUTH_PREMIUM_AUTOLOGIN)));
        } finally {
            bukkitServer.set(null, prevBukkit);
        }
    }

    @Test
    void offlinePlayerIsPromptedToRegisterThenLoginAndBedrockUsesNexusPasswordOnlyPerQ1() throws Exception {
        World survivalWorld = proxyWorld("world");
        World authWorld = proxyWorld("nexus_auth");
        Server offlineServer = mockServer(false, survivalWorld, authWorld);
        Translator translator = new Translator("en");
        ZellysNexus plugin = allocatePlugin(translator, offlineServer, tempDir);

        AuthService service = new AuthService(new YamlStore(tempDir.resolve("auth-offline-bedrock.yml")));
        NexusConfig.AuthSettings q1Settings = authSettings(false, true, true);

        UUID bedrockConnId = new UUID(0L, 4242L);
        FloodgateSupport bedrockFloodgate = new FloodgateSupport(true, new FloodgateSupport.Bridge() {
            @Override
            public boolean isFloodgatePlayer(UUID uuid) {
                return bedrockConnId.equals(uuid);
            }

            @Override
            public boolean isFloodgateId(UUID uuid) {
                return bedrockConnId.equals(uuid);
            }

            @Override
            public FloodgateSupport.BedrockIdentity player(UUID uuid) {
                if (!bedrockConnId.equals(uuid)) {
                    return null;
                }
                return new FloodgateSupport.BedrockIdentity(
                        UUID.randomUUID(), "BedrockUser", true, ".");
            }
        }, msg -> {});

        Field bukkitServer = Bukkit.class.getDeclaredField("server");
        bukkitServer.setAccessible(true);
        Object prevBukkit = bukkitServer.get(null);
        try {
            bukkitServer.set(null, offlineServer);
            AuthWorldManager worldManager = newWorldManager(
                    plugin, q1Settings, tempDir.resolve("auth_locations_bedrock.yml"), authWorld);
            AuthListener listener = new AuthListener(
                    plugin, service, PremiumVerifier.disabled(), bedrockFloodgate,
                    q1Settings, 20L, Set.of("login", "register"), worldManager);

            UUID offlineId = AuthService.offlineUuid("OfflinePlayer");
            List<String> offlineMessages = new ArrayList<>();
            List<Location> offlineTeleports = new ArrayList<>();
            Player offlinePlayer = proxyPlayer(
                    offlineId, "OfflinePlayer", offlineServer, survivalWorld, new Location(survivalWorld, 10, 65, 10),
                    LOOPBACK_IP, offlineMessages, offlineTeleports);

            listener.onJoin(new PlayerJoinEvent(offlinePlayer, Component.text("joined")));
            assertFalse(service.isAuthed(offlineId, LOOPBACK_IP));
            assertEquals(1, offlineTeleports.size());
            assertEquals("nexus_auth", offlineTeleports.get(0).getWorld().getName());
            assertTrue(offlineMessages.contains(plain(translator, TranslationKey.AUTH_NEED_REGISTER)));

            assertEquals(AuthService.AuthResult.OK, service.register(offlineId, LOOPBACK_IP, "OfflinePass1", "OfflinePlayer"));
            service.logout(offlineId);
            offlineMessages.clear();
            listener.onJoin(new PlayerJoinEvent(offlinePlayer, Component.text("rejoined")));
            assertFalse(service.isAuthed(offlineId, LOOPBACK_IP));
            assertTrue(offlineMessages.contains(plain(translator, TranslationKey.AUTH_NEED_LOGIN)));

            List<String> bedrockMessages = new ArrayList<>();
            List<Location> bedrockTeleports = new ArrayList<>();
            Player bedrockPlayer = proxyPlayer(
                    bedrockConnId, ".BedrockUser", offlineServer, survivalWorld, new Location(survivalWorld, 20, 65, 20),
                    "10.0.0.5", bedrockMessages, bedrockTeleports);

            assertFalse(AuthListener.autoLoginBedrock(service, bedrockFloodgate, bedrockConnId, "10.0.0.5", false, true));
            listener.onJoin(new PlayerJoinEvent(bedrockPlayer, Component.text("joined")));
            assertFalse(service.isAuthed(bedrockConnId, "10.0.0.5"),
                    "Q1 requires Nexus password even for linked Floodgate Bedrock players");
            assertEquals(1, bedrockTeleports.size());
            assertEquals("nexus_auth", bedrockTeleports.get(0).getWorld().getName());
            assertTrue(bedrockMessages.contains(plain(translator, TranslationKey.AUTH_NEED_REGISTER)));

            assertEquals(AuthService.AuthResult.OK, service.register(bedrockConnId, "10.0.0.5", "BedrockPass9", ".BedrockUser"));
            service.logout(bedrockConnId);
            assertEquals(AuthService.AuthResult.WRONG_PASSWORD,
                    service.login(bedrockConnId, "10.0.0.5", "WrongPass", null, null));
            assertFalse(service.isAuthed(bedrockConnId, "10.0.0.5"));
            assertEquals(AuthService.AuthResult.OK,
                    service.login(bedrockConnId, "10.0.0.5", "BedrockPass9", null, null));
            assertTrue(service.isAuthed(bedrockConnId, "10.0.0.5"));
        } finally {
            bukkitServer.set(null, prevBukkit);
        }
    }

    @Test
    void firstJoinPremiumAutoCreatesAccountNotifiesPasswordRouteAndRespectsOptOut() throws Exception {
        World survivalWorld = proxyWorld("world");
        World authWorld = proxyWorld("nexus_auth");
        Server onlineServer = mockServer(true, survivalWorld, authWorld);
        Translator translator = new Translator("en");
        ZellysNexus plugin = allocatePlugin(translator, onlineServer, tempDir);
        AuthService service = new AuthService(new YamlStore(tempDir.resolve("auth-premium-autoreg.yml")));

        NexusConfig.AuthSettings enabledSettings = authSettings(false, true, true, true, false);
        NexusConfig.AuthSettings optOutSettings = authSettings(false, true, false, false, true);

        Field bukkitServer = Bukkit.class.getDeclaredField("server");
        bukkitServer.setAccessible(true);
        Object prevBukkit = bukkitServer.get(null);
        try {
            bukkitServer.set(null, onlineServer);
            AuthWorldManager worldManager = newWorldManager(
                    plugin, enabledSettings, tempDir.resolve("auth_loc_prem_auto.yml"), authWorld);

            AuthListener autoListener = new AuthListener(
                    plugin, service, PremiumVerifier.disabled(),
                    new FloodgateSupport(false, null, msg -> {}),
                    enabledSettings, 20L, Set.of("login", "register"), worldManager);
            UUID firstPremiumId = UUID.randomUUID();
            List<String> firstMessages = new ArrayList<>();
            List<Location> firstTeleports = new ArrayList<>();
            Player firstPremium = proxyPlayer(
                    firstPremiumId, "AutoPrem", onlineServer, survivalWorld, new Location(survivalWorld, 12, 70, 12),
                    LOOPBACK_IP, firstMessages, firstTeleports);

            autoListener.onJoin(new PlayerJoinEvent(firstPremium, Component.text("joined")));
            assertTrue(service.hasAccount(firstPremiumId));
            assertTrue(service.isAuthed(firstPremiumId, LOOPBACK_IP));
            assertEquals("premium", service.accountMode(firstPremiumId));
            assertFalse(service.hasConfiguredPassword(firstPremiumId));
            assertFalse(firstMessages.contains(plain(translator, TranslationKey.AUTH_NEED_REGISTER)));
            String createdMsg = plain(translator, TranslationKey.AUTH_PREMIUM_AUTO_CREATED);
            assertTrue(firstMessages.contains(createdMsg));
            assertTrue(createdMsg.contains("/zn auth setpassword"), "Auto-create notice must show setpassword command");
            assertTrue(createdMsg.contains("/zn"), "Auto-create notice must show dialog route");

            AuthListener optOutListener = new AuthListener(
                    plugin, service, PremiumVerifier.disabled(),
                    new FloodgateSupport(false, null, msg -> {}),
                    optOutSettings, 20L, Set.of("login", "register"), worldManager);
            UUID optOutId = UUID.randomUUID();
            List<String> optOutMessages = new ArrayList<>();
            List<Location> optOutTeleports = new ArrayList<>();
            Player optOutPlayer = proxyPlayer(
                    optOutId, "OptOutPrem", onlineServer, survivalWorld, new Location(survivalWorld, 12, 70, 12),
                    LOOPBACK_IP, optOutMessages, optOutTeleports);

            optOutListener.onJoin(new PlayerJoinEvent(optOutPlayer, Component.text("joined")));
            assertFalse(service.hasAccount(optOutId));
            assertFalse(service.isAuthed(optOutId, LOOPBACK_IP));
            assertTrue(optOutMessages.contains(plain(translator, TranslationKey.AUTH_NEED_REGISTER)));
        } finally {
            bukkitServer.set(null, prevBukkit);
        }
    }

    @Test
    void bedrockAutoCreateRespectsAutoRegisterAndAllowsUnifiedAccountDialog() throws Exception {
        World survivalWorld = proxyWorld("world");
        World authWorld = proxyWorld("nexus_auth");
        Server offlineServer = mockServer(false, survivalWorld, authWorld);
        Translator translator = new Translator("en");
        ZellysNexus plugin = allocatePlugin(translator, offlineServer, tempDir);
        AuthService service = new AuthService(new YamlStore(tempDir.resolve("auth-bedrock-auto.yml")));
        NexusConfig.AuthSettings bedrockAutoSettings = authSettings(true, false, false, true, true);

        UUID bedrockConnId = new UUID(0L, 9001L);
        UUID linkedJavaId = UUID.randomUUID();
        FloodgateSupport floodgate = new FloodgateSupport(true, new FloodgateSupport.Bridge() {
            @Override
            public boolean isFloodgatePlayer(UUID uuid) {
                return bedrockConnId.equals(uuid);
            }

            @Override
            public boolean isFloodgateId(UUID uuid) {
                return bedrockConnId.equals(uuid);
            }

            @Override
            public FloodgateSupport.BedrockIdentity player(UUID uuid) {
                return bedrockConnId.equals(uuid)
                        ? new FloodgateSupport.BedrockIdentity(linkedJavaId, "BedrockAuto", true, ".")
                        : null;
            }
        }, msg -> {});

        Field bukkitServer = Bukkit.class.getDeclaredField("server");
        bukkitServer.setAccessible(true);
        Object prevBukkit = bukkitServer.get(null);
        try {
            bukkitServer.set(null, offlineServer);
            AuthWorldManager worldManager = newWorldManager(
                    plugin, bedrockAutoSettings, tempDir.resolve("auth_loc_br_auto.yml"), authWorld);
            AuthListener listener = new AuthListener(
                    plugin, service, PremiumVerifier.disabled(), floodgate,
                    bedrockAutoSettings, 20L, Set.of("login", "register"), worldManager);

            List<String> messages = new ArrayList<>();
            List<Location> teleports = new ArrayList<>();
            Player bedrock = proxyPlayer(
                    bedrockConnId, ".BedrockAuto", offlineServer, survivalWorld, new Location(survivalWorld, 0, 64, 0),
                    LOOPBACK_IP, messages, teleports);

            listener.onJoin(new PlayerJoinEvent(bedrock, Component.text("joined")));
            assertTrue(service.hasAccount(linkedJavaId));
            assertTrue(service.isAuthed(bedrockConnId, LOOPBACK_IP));
            assertFalse(service.hasConfiguredPassword(linkedJavaId));
            assertTrue(messages.contains(plain(translator, TranslationKey.AUTH_BEDROCK_AUTO_CREATED)));

            assertTrue(AuthListener.allowedBeforeLogin(Set.of("login", "register"), "/zn auth recovery reset ABCDEF12 NewPass1"));
            assertTrue(AuthListener.allowedBeforeLogin(Set.of("login", "register"), "/zn auth setpassword MyPass12"));
        } finally {
            bukkitServer.set(null, prevBukkit);
        }
    }

    @Test
    void d06BedrockFirstJoinNoticeAllLocalesExistingLoginAndOfflineImpostorIsolation() throws Exception {
        World survivalWorld = proxyWorld("world");
        World authWorld = proxyWorld("nexus_auth");
        Server offlineServer = mockServer(false, survivalWorld, authWorld);
        NexusConfig.AuthSettings d06Settings = authSettings(true, true, true, true, true);

        Field bukkitServer = Bukkit.class.getDeclaredField("server");
        bukkitServer.setAccessible(true);
        Object prevBukkit = bukkitServer.get(null);
        try {
            bukkitServer.set(null, offlineServer);
            for (String locale : List.of("en", "es")) {
                Translator translator = new Translator(locale);
                ZellysNexus plugin = allocatePlugin(translator, offlineServer, tempDir);
                AuthService service = new AuthService(new YamlStore(tempDir.resolve("auth-d06-" + locale + ".yml")));
                UUID bedrockUuid = new UUID(0L, 5500L + locale.hashCode());
                FloodgateSupport floodgate = new FloodgateSupport(true, new FloodgateSupport.Bridge() {
                    @Override
                    public boolean isFloodgatePlayer(UUID uuid) {
                        return bedrockUuid.equals(uuid);
                    }

                    @Override
                    public boolean isFloodgateId(UUID uuid) {
                        return bedrockUuid.equals(uuid);
                    }

                    @Override
                    public FloodgateSupport.BedrockIdentity player(UUID uuid) {
                        return bedrockUuid.equals(uuid)
                                ? new FloodgateSupport.BedrockIdentity(bedrockUuid, "BedrockPlayer", false, ".")
                                : null;
                    }
                }, msg -> {});

                AuthWorldManager worldManager = newWorldManager(
                        plugin, d06Settings, tempDir.resolve("auth_loc_d06_" + locale + ".yml"), authWorld);
                AuthListener listener = new AuthListener(
                        plugin, service, PremiumVerifier.disabled(), floodgate,
                        d06Settings, 20L, Set.of("login", "register"), worldManager);

                List<String> firstJoinMessages = new ArrayList<>();
                List<Location> firstJoinTeleports = new ArrayList<>();
                Player bedrockPlayer = proxyPlayer(
                        bedrockUuid, ".BedrockPlayer", offlineServer, survivalWorld,
                        new Location(survivalWorld, 5, 65, 5), "10.0.0.10",
                        firstJoinMessages, firstJoinTeleports);

                listener.onJoin(new PlayerJoinEvent(bedrockPlayer, Component.text("joined")));
                assertTrue(service.hasAccount(bedrockUuid));
                assertTrue(service.isAuthed(bedrockUuid, "10.0.0.10"));
                assertEquals("bedrock", service.accountMode(bedrockUuid));
                String expectedNotice = plain(translator, TranslationKey.AUTH_BEDROCK_AUTO_CREATED);
                assertTrue(firstJoinMessages.contains(expectedNotice), "Missing first-join notice in locale " + locale);
                assertTrue(expectedNotice.toLowerCase(java.util.Locale.ROOT).contains("bedrock"));
                assertFalse(expectedNotice.contains(" /setpassword"));
                assertTrue(expectedNotice.contains("/zn auth setpassword"));
                assertFalse(firstJoinMessages.contains(plain(translator, TranslationKey.AUTH_BEDROCK_AUTOLOGIN)));

                service.logout(bedrockUuid);
                List<String> secondJoinMessages = new ArrayList<>();
                Player returningBedrock = proxyPlayer(
                        bedrockUuid, ".BedrockPlayer", offlineServer, survivalWorld,
                        new Location(survivalWorld, 5, 65, 5), "10.0.0.11",
                        secondJoinMessages, new ArrayList<>());
                listener.onJoin(new PlayerJoinEvent(returningBedrock, Component.text("rejoined")));
                assertTrue(service.isAuthed(bedrockUuid, "10.0.0.11"));
                assertFalse(secondJoinMessages.contains(expectedNotice),
                        "Creation notice must only be sent on first join in locale " + locale);
                assertTrue(secondJoinMessages.contains(plain(translator, TranslationKey.AUTH_BEDROCK_AUTOLOGIN)));

                UUID impostorUuid = AuthService.offlineUuid(".BedrockPlayer");
                List<String> impostorMessages = new ArrayList<>();
                List<Location> impostorTeleports = new ArrayList<>();
                Player javaOfflineImpostor = proxyPlayer(
                        impostorUuid, ".BedrockPlayer", offlineServer, survivalWorld,
                        new Location(survivalWorld, 5, 65, 5), "10.0.0.99",
                        impostorMessages, impostorTeleports);
                listener.onJoin(new PlayerJoinEvent(javaOfflineImpostor, Component.text("joined")));
                assertFalse(service.isAuthed(impostorUuid, "10.0.0.99"),
                        "Java offline client with Floodgate-prefixed name must not auto-login");
                assertFalse(service.hasAccount(impostorUuid));
                assertEquals("nexus_auth", impostorTeleports.get(0).getWorld().getName());
                assertTrue(impostorMessages.contains(plain(translator, TranslationKey.AUTH_NEED_REGISTER)));

                AuthListener noFloodgateListener = new AuthListener(
                        plugin, service, PremiumVerifier.disabled(),
                        new FloodgateSupport(false, null, msg -> {}),
                        d06Settings, 20L, Set.of("login", "register"), worldManager);
                UUID spoofedUuid = new UUID(0L, 7777L);
                List<String> absentMessages = new ArrayList<>();
                Player absentPlayer = proxyPlayer(
                        spoofedUuid, ".NoFloodgate", offlineServer, survivalWorld,
                        new Location(survivalWorld, 5, 65, 5), "10.0.0.12",
                        absentMessages, new ArrayList<>());
                noFloodgateListener.onJoin(new PlayerJoinEvent(absentPlayer, Component.text("joined")));
                assertFalse(service.isAuthed(spoofedUuid, "10.0.0.12"),
                        "Absent Floodgate must never allow Bedrock auto-login");
                assertFalse(service.hasAccount(spoofedUuid));
            }
        } finally {
            bukkitServer.set(null, prevBukkit);
        }
    }

    @Test
    void unifiedAccountDialogAndSubcommandSupportSetPasswordRecoveryAndPreLoginReset() throws Exception {
        World survivalWorld = proxyWorld("world");
        World authWorld = proxyWorld("nexus_auth");
        Server server = mockServer(true, survivalWorld, authWorld);
        Translator translator = new Translator("en");
        ZellysNexus plugin = allocatePlugin(translator, server, tempDir);
        AuthService service = new AuthService(new YamlStore(tempDir.resolve("auth-dialog-test.yml")));
        dev.zellys.nexus.dialog.RecordingDialogBridge bridge = new dev.zellys.nexus.dialog.RecordingDialogBridge();
        dev.zellys.nexus.dialog.DialogBridgeFactory.setTestBridge(bridge);

        Field bukkitServer = Bukkit.class.getDeclaredField("server");
        bukkitServer.setAccessible(true);
        Object prevBukkit = bukkitServer.get(null);
        Field authServiceField = AuthModule.class.getDeclaredField("serviceInstance");
        authServiceField.setAccessible(true);
        Object prevService = authServiceField.get(null);
        Field pluginField = AuthModule.class.getDeclaredField("pluginInstance");
        pluginField.setAccessible(true);
        Object prevPlugin = pluginField.get(null);
        Field wmField = AuthModule.class.getDeclaredField("worldManagerInstance");
        wmField.setAccessible(true);
        Object prevWm = wmField.get(null);
        try {
            bukkitServer.set(null, server);
            AuthModule.setTestState(plugin, service, null);

            UUID playerId = UUID.randomUUID();
            List<String> messages = new ArrayList<>();
            Player player = proxyPlayer(
                    playerId, "DialogUser", server, survivalWorld, new Location(survivalWorld, 0, 64, 0),
                    LOOPBACK_IP, messages, new ArrayList<>());

            assertEquals(AuthService.AutoLoginOutcome.AUTO_CREATED,
                    service.autoLoginPremiumAccount(playerId, "DialogUser", LOOPBACK_IP, true, true));

            dev.zellys.nexus.dialog.AuthDialog.show(plugin, player, dev.zellys.nexus.dialog.DialogOrigin.ROOT_MENU);
            var authedScreen = bridge.lastInvocation();
            assertNotNull(authedScreen);
            assertTrue(authedScreen.actions().stream().anyMatch(b -> "setpassword".equals(b.id())));
            assertTrue(authedScreen.actions().stream().anyMatch(b -> "recovery".equals(b.id())));
            assertTrue(authedScreen.actions().stream().anyMatch(b -> "pin".equals(b.id())));
            assertTrue(authedScreen.actions().stream().anyMatch(b -> "remember".equals(b.id())));

            var recoveryBtn = authedScreen.actions().stream().filter(b -> "recovery".equals(b.id())).findFirst().orElseThrow();
            recoveryBtn.onClick().handle(player);
            var passwordStep = bridge.lastInvocation();
            assertEquals("value_input", passwordStep.type(), "creating a code first asks the current password");
            assertFalse(service.hasRecoveryCode(playerId));

            AuthSubcommand cmd = new AuthSubcommand(() -> translator, service, server, null, PremiumVerifier.disabled());
            io.papermc.paper.command.brigadier.CommandSourceStack source = (io.papermc.paper.command.brigadier.CommandSourceStack) Proxy.newProxyInstance(
                    io.papermc.paper.command.brigadier.CommandSourceStack.class.getClassLoader(),
                    new Class<?>[]{io.papermc.paper.command.brigadier.CommandSourceStack.class},
                    (p, m, a) -> "getSender".equals(m.getName()) ? player : defaultValue(m.getReturnType()));
            cmd.execute(source, new String[]{"setpassword", "InitPass9"});
            assertTrue(service.hasConfiguredPassword(playerId));

            dev.zellys.nexus.dialog.AuthDialog.show(plugin, player, dev.zellys.nexus.dialog.DialogOrigin.NONE);
            var updatedScreen = bridge.lastInvocation();
            assertTrue(updatedScreen.actions().stream().anyMatch(b -> "changepassword".equals(b.id())));
            assertFalse(updatedScreen.actions().stream().anyMatch(b -> "setpassword".equals(b.id())));

            cmd.execute(source, new String[]{"recovery", "generate", "InitPass9"});
            String issuedPrefix = plain(translator, TranslationKey.AUTH_RECOVERY_GENERATED).replace("%s", "").strip();
            String recoveryLine = messages.stream().filter(m -> m.contains(issuedPrefix)).reduce((a, b) -> b).orElse(null);
            assertNotNull(recoveryLine);
            String code = recoveryLine.substring(recoveryLine.lastIndexOf(':') + 1).strip();

            service.logout(playerId);
            assertFalse(service.isAuthed(playerId, LOOPBACK_IP));
            dev.zellys.nexus.dialog.AuthDialog.show(plugin, player, dev.zellys.nexus.dialog.DialogOrigin.NONE);
            var preLoginScreen = bridge.lastInvocation();
            assertTrue(preLoginScreen.actions().stream().anyMatch(b -> "recover_code".equals(b.id())));

            preLoginScreen.actions().stream().filter(b -> "recover_code".equals(b.id())).findFirst().orElseThrow()
                    .onClick().handle(player);
            assertEquals("form", bridge.lastInvocation().type());
            bridge.lastFormSubmit().accept(dev.zellys.nexus.dialog.DialogFormValues.of(java.util.Map.of(
                    "code", code, "new", "RecoveredPass9", "repeat", "RecoveredPass9")));
            assertEquals(AuthService.AuthResult.OK,
                    service.login(playerId, LOOPBACK_IP, "RecoveredPass9", null, null));
        } finally {
            dev.zellys.nexus.dialog.DialogBridgeFactory.setTestBridge(null);
            pluginField.set(null, prevPlugin);
            authServiceField.set(null, prevService);
            wmField.set(null, prevWm);
            bukkitServer.set(null, prevBukkit);
        }
    }

    private static NexusConfig.AuthSettings authSettings(
            boolean autoLoginBedrock, boolean autoLoginPremium, boolean isolatedWorld) {
        return authSettings(autoLoginBedrock, autoLoginPremium, true, true, isolatedWorld);
    }

    private static NexusConfig.AuthSettings authSettings(
            boolean autoLoginBedrock, boolean autoLoginPremium,
            boolean autoRegisterPremium, boolean autoRegisterBedrock, boolean isolatedWorld) {
        return new NexusConfig.AuthSettings(
                12,
                3,
                4,
                64,
                5,
                60L,
                20L,
                new NexusConfig.MojangSettings(Duration.ofSeconds(4), 3600L, 60L),
                new NexusConfig.PremiumSettings(false, false, NexusConfig.NameProtection.PASSWORD, true),
                autoLoginBedrock,
                autoLoginPremium,
                autoRegisterBedrock,
                autoRegisterPremium,
                true,
                0,
                false,
                false,
                true,
                true,
                List.of("/zn auth", "/zn help"),
                isolatedWorld,
                "nexus_auth");
    }

    private static ZellysNexus allocatePlugin(Translator translator, Server server, Path dataDir) throws Exception {
        Field unsafeField = Unsafe.class.getDeclaredField("theUnsafe");
        unsafeField.setAccessible(true);
        Unsafe unsafe = (Unsafe) unsafeField.get(null);
        ZellysNexus plugin = (ZellysNexus) unsafe.allocateInstance(ZellysNexus.class);

        Field trField = ZellysNexus.class.getDeclaredField("translator");
        trField.setAccessible(true);
        trField.set(plugin, translator);

        DialogManager dialogs = (DialogManager) unsafe.allocateInstance(DialogManager.class);
        Field dlgField = ZellysNexus.class.getDeclaredField("dialogs");
        dlgField.setAccessible(true);
        dlgField.set(plugin, dialogs);

        Field serverField = JavaPlugin.class.getDeclaredField("server");
        serverField.setAccessible(true);
        serverField.set(plugin, server);

        File folder = dataDir.toFile();
        Field dataField = JavaPlugin.class.getDeclaredField("dataFolder");
        dataField.setAccessible(true);
        dataField.set(plugin, folder);
        return plugin;
    }

    private static AuthWorldManager newWorldManager(
            ZellysNexus plugin, NexusConfig.AuthSettings settings, Path storePath, World authWorld) throws Exception {
        AuthWorldManager manager = new AuthWorldManager(settings, storePath);
        Field pluginField = AuthWorldManager.class.getDeclaredField("plugin");
        pluginField.setAccessible(true);
        pluginField.set(manager, plugin);
        Field worldField = AuthWorldManager.class.getDeclaredField("authWorld");
        worldField.setAccessible(true);
        worldField.set(manager, authWorld);
        Field spawnField = AuthWorldManager.class.getDeclaredField("spawnLocation");
        spawnField.setAccessible(true);
        spawnField.set(manager, new Location(authWorld, 0.5, 65.0, 0.5, 0.0f, 0.0f));
        return manager;
    }

    private static Server mockServer(boolean onlineMode, World survivalWorld, World authWorld) {
        return (Server) Proxy.newProxyInstance(
                Server.class.getClassLoader(),
                new Class<?>[]{Server.class},
                (proxy, method, args) -> switch (method.getName()) {
                    case "getOnlineMode" -> onlineMode;
                    case "isOwnedByCurrentRegion" -> true;
                    case "getOnlinePlayers" -> Collections.emptyList();
                    case "getWorlds" -> survivalWorld != null ? List.of(survivalWorld) : Collections.emptyList();
                    case "getWorld" -> {
                        if (args != null && args.length == 1 && args[0] instanceof String name) {
                            if (authWorld != null && "nexus_auth".equals(name)) {
                                yield authWorld;
                            }
                            if (survivalWorld != null && "world".equals(name)) {
                                yield survivalWorld;
                            }
                        }
                        yield null;
                    }
                    default -> defaultValue(method.getReturnType());
                });
    }

    private static World proxyWorld(String name) {
        UUID uid = UUID.nameUUIDFromBytes(name.getBytes(java.nio.charset.StandardCharsets.UTF_8));
        final Location[] spawn = new Location[1];
        World world = (World) Proxy.newProxyInstance(
                World.class.getClassLoader(),
                new Class<?>[]{World.class},
                (proxy, method, args) -> switch (method.getName()) {
                    case "getName" -> name;
                    case "getUID" -> uid;
                    case "getSpawnLocation" -> spawn[0];
                    case "getPlayers" -> Collections.emptyList();
                    case "equals" -> proxy == args[0];
                    case "hashCode" -> uid.hashCode();
                    default -> defaultValue(method.getReturnType());
                });
        spawn[0] = new Location(world, 0.5, 65.0, 0.5);
        return world;
    }

    private static Player proxyPlayer(
            UUID id,
            String name,
            Server server,
            World world,
            Location location,
            String ip,
            List<String> messages,
            List<Location> teleports) {
        InetSocketAddress addr = new InetSocketAddress(ip, 25565);
        return (Player) Proxy.newProxyInstance(
                Player.class.getClassLoader(),
                new Class<?>[]{Player.class},
                (proxy, method, args) -> switch (method.getName()) {
                    case "getUniqueId" -> id;
                    case "getName" -> name;
                    case "getServer" -> server;
                    case "isOnline" -> true;
                    case "getWorld" -> world;
                    case "getLocation" -> location;
                    case "getAddress" -> addr;
                    case "teleportAsync" -> {
                        if (args != null && args.length > 0 && args[0] instanceof Location dest) {
                            teleports.add(dest);
                        }
                        yield CompletableFuture.completedFuture(true);
                    }
                    case "sendMessage", "sendActionBar" -> {
                        if (args != null && args.length > 0 && args[0] instanceof Component comp) {
                            messages.add(PlainTextComponentSerializer.plainText().serialize(comp));
                        }
                        yield null;
                    }
                    case "equals" -> proxy == args[0];
                    case "hashCode" -> id.hashCode();
                    default -> defaultValue(method.getReturnType());
                });
    }

    private static Block proxyBlock(World world, int x, int y, int z, Material material) {
        return (Block) Proxy.newProxyInstance(
                Block.class.getClassLoader(),
                new Class<?>[]{Block.class},
                (proxy, method, args) -> switch (method.getName()) {
                    case "getWorld" -> world;
                    case "getX" -> x;
                    case "getY" -> y;
                    case "getZ" -> z;
                    case "getType" -> material;
                    default -> defaultValue(method.getReturnType());
                });
    }

    private static String plain(Translator translator, TranslationKey key) {
        return PlainTextComponentSerializer.plainText().serialize(
                dev.zellys.nexus.text.Messages.of(translator, key));
    }

    private static Object defaultValue(Class<?> type) {
        if (type == boolean.class) return false;
        if (type == int.class) return 0;
        if (type == long.class) return 0L;
        if (type == double.class) return 0.0d;
        return null;
    }
}
