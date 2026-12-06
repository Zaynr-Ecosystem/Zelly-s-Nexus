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

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.zellys.nexus.ZellysNexus;
import dev.zellys.nexus.common.store.YamlStore;
import dev.zellys.nexus.common.translation.Translator;
import dev.zellys.nexus.config.NexusConfig;
import dev.zellys.nexus.dialog.DialogBodyEntry;
import dev.zellys.nexus.dialog.DialogBridge;
import dev.zellys.nexus.dialog.DialogBridgeFactory;
import dev.zellys.nexus.dialog.DialogButton;
import dev.zellys.nexus.dialog.DialogFormField;
import dev.zellys.nexus.dialog.DialogFormValues;
import dev.zellys.nexus.dialog.DialogManager;
import dev.zellys.nexus.dialog.DialogOrigin;
import dev.zellys.nexus.dialog.DialogTextField;
import dev.zellys.nexus.dialog.AuthDialog;
import dev.zellys.nexus.integration.ClientModBridge;
import io.papermc.paper.threadedregions.scheduler.AsyncScheduler;
import io.papermc.paper.threadedregions.scheduler.EntityScheduler;
import io.papermc.paper.threadedregions.scheduler.ScheduledTask;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.lang.reflect.Field;
import java.lang.reflect.Proxy;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Consumer;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Server;
import org.bukkit.World;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.plugin.Plugin;
import org.bukkit.plugin.PluginManager;
import org.bukkit.plugin.java.JavaPlugin;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import sun.misc.Unsafe;

final class AuthHardeningPhase1Test {
    private static final String IP = "127.0.0.1";

    @TempDir
    Path tempDir;

    @Test
    void c1StaffAndOperatorsRequirePasswordEvenWhenBedrockOrPremiumAutoLoginEnabled() throws Exception {
        YamlConfiguration shippedAuth;
        try (InputStream in = AuthHardeningPhase1Test.class.getClassLoader().getResourceAsStream("modules/auth/config.yml")) {
            assertNotNull(in, "modules/auth/config.yml must exist");
            shippedAuth = YamlConfiguration.loadConfiguration(new InputStreamReader(in, StandardCharsets.UTF_8));
        }
        assertTrue(shippedAuth.contains("require-password-for-staff"), "shipped auth config must define require-password-for-staff");
        assertTrue(shippedAuth.getBoolean("require-password-for-staff", false), "require-password-for-staff must default to true");

        World survivalWorld = proxyWorld("world");
        World authWorld = proxyWorld("nexus_auth");
        Server onlineServer = mockServer(true, survivalWorld, authWorld, null, null);
        Translator translator = new Translator("en");
        ZellysNexus plugin = allocatePlugin(translator, onlineServer, tempDir);
        AuthService service = new AuthService(new YamlStore(tempDir.resolve("c1-auth.yml")));

        NexusConfig.AuthSettings settings = new NexusConfig.AuthSettings(
                12, 3, 4, 64, 5, 60L, 20L,
                new NexusConfig.MojangSettings(Duration.ofSeconds(4), 3600L, 60L),
                new NexusConfig.PremiumSettings(false, false, NexusConfig.NameProtection.PASSWORD, true),
                true, true, true, true, true, 0, false, false, true, true,
                List.of("/zn auth", "/zn help"), false, "nexus_auth");

        UUID bedrockOpId = new UUID(0L, 1001L);
        UUID bedrockNormalId = new UUID(0L, 1002L);
        FloodgateSupport floodgate = new FloodgateSupport(true, new FloodgateSupport.Bridge() {
            @Override
            public boolean isFloodgatePlayer(UUID uuid) {
                return bedrockOpId.equals(uuid) || bedrockNormalId.equals(uuid);
            }

            @Override
            public boolean isFloodgateId(UUID uuid) {
                return bedrockOpId.equals(uuid) || bedrockNormalId.equals(uuid);
            }

            @Override
            public FloodgateSupport.BedrockIdentity player(UUID uuid) {
                if (bedrockOpId.equals(uuid)) {
                    return new FloodgateSupport.BedrockIdentity(bedrockOpId, "StaffBedrock", false, ".");
                }
                if (bedrockNormalId.equals(uuid)) {
                    return new FloodgateSupport.BedrockIdentity(bedrockNormalId, "PlayerBedrock", false, ".");
                }
                return null;
            }
        }, msg -> {});

        Field bukkitServer = Bukkit.class.getDeclaredField("server");
        bukkitServer.setAccessible(true);
        Object prevBukkit = bukkitServer.get(null);
        try {
            bukkitServer.set(null, onlineServer);
            AuthListener listener = new AuthListener(
                    plugin, service,
                    new PremiumVerifier(false, false, false, DirectPremiumVerifier.disabled(msg -> {})),
                    floodgate, settings, 20L, Set.of(), null);

            UUID opPremiumId = UUID.randomUUID();
            Player opPremium = proxyPlayer(opPremiumId, "OpPremium", onlineServer, survivalWorld, IP, true, Set.of(), new ArrayList<>(), null, null);
            listener.onJoin(new PlayerJoinEvent(opPremium, Component.text("join")));
            assertFalse(service.isAuthed(opPremiumId, IP), "OP must not auto-login via premium");

            UUID adminPermId = UUID.randomUUID();
            Player adminPerm = proxyPlayer(adminPermId, "AdminPerm", onlineServer, survivalWorld, IP, false, Set.of("zn.admin"), new ArrayList<>(), null, null);
            listener.onJoin(new PlayerJoinEvent(adminPerm, Component.text("join")));
            assertFalse(service.isAuthed(adminPermId, IP), "zn.admin holder must not auto-login via premium");

            UUID authAdminId = UUID.randomUUID();
            Player authAdmin = proxyPlayer(authAdminId, "AuthAdmin", onlineServer, survivalWorld, IP, false, Set.of("zn.auth.admin"), new ArrayList<>(), null, null);
            listener.onJoin(new PlayerJoinEvent(authAdmin, Component.text("join")));
            assertFalse(service.isAuthed(authAdminId, IP), "zn.auth.admin holder must not auto-login via premium");

            Player opBedrock = proxyPlayer(bedrockOpId, ".StaffBedrock", onlineServer, survivalWorld, "10.0.0.5", true, Set.of(), new ArrayList<>(), null, null);
            listener.onJoin(new PlayerJoinEvent(opBedrock, Component.text("join")));
            assertFalse(service.isAuthed(bedrockOpId, "10.0.0.5"), "OP Bedrock player must not auto-login");

            Player normalBedrock = proxyPlayer(bedrockNormalId, ".PlayerBedrock", onlineServer, survivalWorld, "10.0.0.6", false, Set.of(), new ArrayList<>(), null, null);
            listener.onJoin(new PlayerJoinEvent(normalBedrock, Component.text("join")));
            assertTrue(service.isAuthed(bedrockNormalId, "10.0.0.6"), "Regular Bedrock player must still auto-login");

            UUID regularPremiumId = UUID.randomUUID();
            Player regularPremium = proxyPlayer(regularPremiumId, "RegularPrem", onlineServer, survivalWorld, "10.0.0.7", false, Set.of(), new ArrayList<>(), null, null);
            listener.onJoin(new PlayerJoinEvent(regularPremium, Component.text("join")));
            assertTrue(service.isAuthed(regularPremiumId, "10.0.0.7"), "Regular premium player must still auto-login");

            NexusConfig.AuthSettings optOutStaffSettings = new NexusConfig.AuthSettings(
                    12, 3, 4, 64, 5, 60L, 20L,
                    new NexusConfig.MojangSettings(Duration.ofSeconds(4), 3600L, 60L),
                    new NexusConfig.PremiumSettings(false, false, NexusConfig.NameProtection.PASSWORD, true),
                    true, true, true, true, false, true, 0, false, false, true, true,
                    List.of("/zn auth", "/zn help"), false, "nexus_auth");
            listener.update(optOutStaffSettings);
            UUID opOptOutId = UUID.randomUUID();
            Player opOptOut = proxyPlayer(opOptOutId, "OpOptOut", onlineServer, survivalWorld, "10.0.0.8", true, Set.of(), new ArrayList<>(), null, null);
            listener.onJoin(new PlayerJoinEvent(opOptOut, Component.text("join")));
            assertTrue(service.isAuthed(opOptOutId, "10.0.0.8"), "Staff auto-login works when require-password-for-staff is false");
        } finally {
            bukkitServer.set(null, prevBukkit);
        }
    }

    @Test
    void c2LockoutCoversChangePasswordUnregisterVerifyPinAndReloadBounds() {
        AuthService service = new AuthService(new YamlStore(tempDir.resolve("c2-lockout.yml")));

        UUID cpId = UUID.randomUUID();
        assertEquals(AuthService.AuthResult.OK, service.register(cpId, "10.1.0.1", "GoodPass1"));
        for (int i = 0; i < 5; i++) {
            assertEquals(AuthService.AuthResult.WRONG_PASSWORD, service.changePassword(cpId, "BadOld" + i, "NewPass99"));
        }
        assertEquals(AuthService.AuthResult.LOCKED_OUT, service.changePassword(cpId, "GoodPass1", "NewPass99"));

        UUID unregId = UUID.randomUUID();
        assertEquals(AuthService.AuthResult.OK, service.register(unregId, "10.1.0.2", "GoodPass1"));
        for (int i = 0; i < 5; i++) {
            assertEquals(AuthService.AuthResult.WRONG_PASSWORD, service.unregister(unregId, "BadPass" + i));
        }
        assertEquals(AuthService.AuthResult.LOCKED_OUT, service.unregister(unregId, "GoodPass1"));

        UUID pinId = UUID.randomUUID();
        assertEquals(AuthService.AuthResult.OK, service.register(pinId, "10.1.0.3", "GoodPass1"));
        service.setPin(pinId, "2468");
        for (int i = 0; i < 5; i++) {
            assertFalse(service.verifyPin(pinId, "000" + i));
        }
        assertTrue(service.security().checkLock(pinId, "10.1.0.3").locked());
        assertFalse(service.verifyPin(pinId, "2468"));

        NexusConfig.AuthSettings tighter = new NexusConfig.AuthSettings(
                12, 3, 6, 32, 2, 120L, 20L,
                new NexusConfig.MojangSettings(Duration.ofSeconds(4), 3600L, 60L));
        service.update(tighter);
        UUID reloadId = UUID.randomUUID();
        assertEquals(AuthService.AuthResult.SHORT_PASSWORD, service.register(reloadId, "10.1.0.4", "12345"));
        assertEquals(AuthService.AuthResult.OK, service.register(reloadId, "10.1.0.4", "ValidPass1"));
        service.logout(reloadId);
        assertEquals(AuthService.AuthResult.WRONG_PASSWORD, service.login(reloadId, "10.1.0.4", "wrong1"));
        assertEquals(AuthService.AuthResult.WRONG_PASSWORD, service.login(reloadId, "10.1.0.4", "wrong2"));
        assertEquals(AuthService.AuthResult.LOCKED_OUT, service.login(reloadId, "10.1.0.4", "ValidPass1"));

        AtomicLong epochSec = new AtomicLong(1_000_000L);
        java.time.Clock mutableClock = new java.time.Clock() {
            @Override
            public java.time.ZoneId getZone() {
                return java.time.ZoneOffset.UTC;
            }

            @Override
            public java.time.Clock withZone(java.time.ZoneId zone) {
                return this;
            }

            @Override
            public java.time.Instant instant() {
                return java.time.Instant.ofEpochSecond(epochSec.get());
            }
        };
        AuthSecurity expiring = new AuthSecurity(4, 64, 2, 30L, mutableClock);
        UUID staleUuid = UUID.randomUUID();
        expiring.recordFailure(staleUuid, "10.1.0.99");
        assertEquals(2, expiring.trackedCount());
        epochSec.addAndGet(31L);
        assertFalse(expiring.checkLock(staleUuid, "10.1.0.99").locked());
        assertEquals(0, expiring.trackedCount(), "Stale attempt entries must be purged once lockout window expires");
    }

    @Test
    void c3AuthDialogAndAuthMenuInvokeAsyncAuthDirectlyWithoutPerformCommand() throws Exception {
        World survivalWorld = proxyWorld("world");
        Server server = mockServer(false, survivalWorld, null, null, null);
        Translator translator = new Translator("en");
        ZellysNexus plugin = allocatePlugin(translator, server, tempDir);
        AuthService service = new AuthService(new YamlStore(tempDir.resolve("c3-dialog.yml")));

        CapturingDialogBridge bridge = new CapturingDialogBridge();
        DialogBridgeFactory.setTestBridge(bridge);

        Field bukkitServer = Bukkit.class.getDeclaredField("server");
        bukkitServer.setAccessible(true);
        Object prevBukkit = bukkitServer.get(null);
        Field serviceField = AuthModule.class.getDeclaredField("serviceInstance");
        serviceField.setAccessible(true);
        Object prevService = serviceField.get(null);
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
            List<String> performed = new ArrayList<>();
            Player player = proxyPlayer(playerId, "DialogSafe", server, survivalWorld, IP, false, Set.of(), performed, null, null);

            assertEquals(AuthService.AutoLoginOutcome.AUTO_CREATED,
                    service.autoLoginPremiumAccount(playerId, "DialogSafe", IP, true, true));
            assertFalse(service.hasConfiguredPassword(playerId));

            AuthDialog.show(plugin, player, DialogOrigin.NONE);
            bridge.clickAction("setpassword", player);
            bridge.submitValue("InitialSec9!");
            assertTrue(service.hasConfiguredPassword(playerId), "AuthDialog setpassword must update AuthService directly");

            AuthDialog.show(plugin, player, DialogOrigin.NONE);
            bridge.clickAction("changepassword", player);
            bridge.submitValue("InitialSec9!");
            bridge.submitValue("UpdatedSec9!");
            service.logout(playerId);
            assertEquals(AuthService.AuthResult.OK, service.login(playerId, IP, "UpdatedSec9!"));

            AuthDialog.show(plugin, player, DialogOrigin.NONE);
            bridge.clickAction("pin", player);
            bridge.submitValue("7391");
            assertTrue(service.verifyPin(playerId, "7391"), "AuthDialog pin must set PIN directly");

            AuthDialog.show(plugin, player, DialogOrigin.NONE);
            assertThrows(java.util.NoSuchElementException.class, () -> bridge.clickAction("email", player),
                    "the menu has no email button");

            String recoveryCode = service.issueRecoveryCode(playerId, IP, "UpdatedSec9!").code();
            service.logout(playerId);
            AuthDialog.show(plugin, player, DialogOrigin.NONE);
            bridge.clickAction("recover_code", player);
            bridge.submitForm(java.util.Map.of("code", recoveryCode, "new", "RecoveredSec9!", "repeat", "RecoveredSec9!"));
            assertEquals(AuthService.AuthResult.OK, service.login(playerId, IP, "RecoveredSec9!"),
                    "the recovery code removes the PIN, so the new password alone signs in");

            assertTrue(performed.isEmpty(), "AuthDialog must never call player.performCommand with secrets, got: " + performed);

            for (Class<?> screen : List.of(AuthDialog.class, AuthForm.class)) {
                try (InputStream stream = screen.getResourceAsStream(screen.getSimpleName() + ".class")) {
                    assertNotNull(stream);
                    String bytes = new String(stream.readAllBytes(), StandardCharsets.ISO_8859_1);
                    assertFalse(bytes.contains("zn auth changepassword "), screen.getSimpleName() + " must not call performCommand with passwords");
                    assertFalse(bytes.contains("zn auth pin set "), screen.getSimpleName() + " must not call performCommand with PINs");
                    assertFalse(bytes.contains("zn auth email add "), screen.getSimpleName() + " must not call performCommand with emails");
                }
            }
        } finally {
            DialogBridgeFactory.setTestBridge(null);
            pluginField.set(null, prevPlugin);
            serviceField.set(null, prevService);
            wmField.set(null, prevWm);
            bukkitServer.set(null, prevBukkit);
        }
    }

    @Test
    void c4ClientModBridgeAuthSubmitOffloadsBcryptOffEntityThread() throws Exception {
        ExecutorService asyncExec = Executors.newSingleThreadExecutor(r -> new Thread(r, "hk-test-async"));
        ExecutorService ownerExec = Executors.newSingleThreadExecutor(r -> new Thread(r, "hk-test-owner"));
        Field bukkitServer = Bukkit.class.getDeclaredField("server");
        bukkitServer.setAccessible(true);
        Field serviceField = AuthModule.class.getDeclaredField("serviceInstance");
        serviceField.setAccessible(true);
        Field pluginField = AuthModule.class.getDeclaredField("pluginInstance");
        pluginField.setAccessible(true);
        Field instanceField = ClientModBridge.class.getDeclaredField("instance");
        instanceField.setAccessible(true);

        Object prevBukkit = bukkitServer.get(null);
        Object prevService = serviceField.get(null);
        Object prevPlugin = pluginField.get(null);
        Object prevBridge = instanceField.get(null);

        try {
            AtomicInteger asyncCount = new AtomicInteger();
            AtomicLong ownerBusyNanos = new AtomicLong();
            AtomicReference<String> lastCallbackThread = new AtomicReference<>();
            CountDownLatch registerDone = new CountDownLatch(1);
            CountDownLatch loginDone = new CountDownLatch(1);
            AtomicInteger phase = new AtomicInteger(0);

            AsyncScheduler asyncScheduler = (AsyncScheduler) Proxy.newProxyInstance(
                    AsyncScheduler.class.getClassLoader(),
                    new Class<?>[]{AsyncScheduler.class},
                    (p, m, args) -> {
                        if ("runNow".equals(m.getName()) && args != null && args.length >= 2) {
                            @SuppressWarnings("unchecked")
                            Consumer<ScheduledTask> task = (Consumer<ScheduledTask>) args[1];
                            asyncCount.incrementAndGet();
                            asyncExec.execute(() -> task.accept(null));
                        }
                        return null;
                    });

            EntityScheduler entityScheduler = (EntityScheduler) Proxy.newProxyInstance(
                    EntityScheduler.class.getClassLoader(),
                    new Class<?>[]{EntityScheduler.class},
                    (p, m, args) -> {
                        if ("run".equals(m.getName()) && args != null && args.length >= 2) {
                            @SuppressWarnings("unchecked")
                            Consumer<ScheduledTask> task = (Consumer<ScheduledTask>) args[1];
                            ownerExec.execute(() -> {
                                long t0 = System.nanoTime();
                                task.accept(null);
                                ownerBusyNanos.addAndGet(System.nanoTime() - t0);
                                lastCallbackThread.set(Thread.currentThread().getName());
                            });
                        }
                        return null;
                    });

            World world = proxyWorld("world");
            Plugin[] pluginHolder = new Plugin[1];
            PluginManager pm = (PluginManager) Proxy.newProxyInstance(
                    PluginManager.class.getClassLoader(),
                    new Class<?>[]{PluginManager.class},
                    (p, m, args) -> {
                        if ("getPlugin".equals(m.getName()) && args != null && "ZellysNexus".equals(args[0])) {
                            return pluginHolder[0];
                        }
                        return defaultValue(m.getReturnType());
                    });
            Server server = mockServer(false, world, null, asyncScheduler, pm);
            ZellysNexus plugin = allocatePlugin(new Translator("en"), server, tempDir);
            Field enabledField = JavaPlugin.class.getDeclaredField("isEnabled");
            enabledField.setAccessible(true);
            enabledField.setBoolean(plugin, true);
            pluginHolder[0] = plugin;

            AuthService service = new AuthService(new YamlStore(tempDir.resolve("c4-bridge.yml")));
            bukkitServer.set(null, server);
            AuthModule.setTestState(plugin, service, null);
            ClientModBridge bridge = new ClientModBridge(plugin);
            instanceField.set(null, bridge);

            UUID playerId = UUID.randomUUID();
            List<byte[]> payloads = Collections.synchronizedList(new ArrayList<>());
            Player player = proxyPlayer(playerId, "ModPlayer", server, world, IP, false, Set.of(), new ArrayList<>(), entityScheduler, bytes -> {
                payloads.add(bytes);
                String raw = new String(bytes, StandardCharsets.UTF_8);
                if (raw.contains("auth_status") && raw.contains("\"authenticated\":true")) {
                    if (phase.get() == 0) {
                        registerDone.countDown();
                    } else {
                        loginDone.countDown();
                    }
                }
            });

            bridge.onPluginMessageReceived(ClientModBridge.CHANNEL, player,
                    encodePacket("auth_submit", "{\"action\":\"register\",\"password\":\"StrongModPw9!\"}"));
            assertTrue(registerDone.await(5, TimeUnit.SECONDS), "register auth_submit must complete");
            assertEquals(1, asyncCount.get(), "register BCrypt must execute on AsyncScheduler, not EntityScheduler");
            assertTrue(service.isAuthed(playerId, IP));
            assertEquals("hk-test-owner", lastCallbackThread.get());

            service.logout(playerId);
            phase.set(1);
            ownerBusyNanos.set(0);
            bridge.onPluginMessageReceived(ClientModBridge.CHANNEL, player,
                    encodePacket("auth_submit", "{\"action\":\"login\",\"password\":\"StrongModPw9!\"}"));
            assertTrue(loginDone.await(5, TimeUnit.SECONDS), "login auth_submit must complete");
            assertEquals(2, asyncCount.get(), "login BCrypt must execute on AsyncScheduler, not EntityScheduler");
            assertTrue(service.isAuthed(playerId, IP));
            double ownerLoginMs = ownerBusyNanos.get() / 1_000_000.0;
            System.out.println("C4_MEASURED_OWNER_LOGIN_MS=" + String.format(java.util.Locale.ROOT, "%.3f", ownerLoginMs));
            assertTrue(ownerLoginMs < 25.0, "Owner thread must not block on BCrypt, took " + ownerLoginMs + " ms");
        } finally {
            instanceField.set(null, prevBridge);
            pluginField.set(null, prevPlugin);
            serviceField.set(null, prevService);
            bukkitServer.set(null, prevBukkit);
            asyncExec.shutdownNow();
            ownerExec.shutdownNow();
        }
    }

    private static final class CapturingDialogBridge implements DialogBridge {
        private List<DialogButton> lastActions = List.of();
        private Consumer<String> lastSubmit;
        private List<DialogFormField> lastFields = List.of();
        private Consumer<DialogFormValues> lastFormSubmit;

        void submitForm(java.util.Map<String, String> values) {
            assertNotNull(lastFormSubmit, "Expected form dialog to be open");
            java.util.Map<String, Object> typed = new java.util.LinkedHashMap<>();
            for (DialogFormField field : lastFields) {
                typed.put(field.key(), values.getOrDefault(field.key(), ""));
            }
            Consumer<DialogFormValues> cb = lastFormSubmit;
            lastFormSubmit = null;
            cb.accept(DialogFormValues.of(typed));
        }

        @Override
        public void showForm(Player player, Component title, List<DialogBodyEntry> body, List<DialogFormField> fields,
                             Component submitLabel, Consumer<DialogFormValues> onSubmit, DialogButton back) {
            this.lastFields = fields;
            this.lastFormSubmit = onSubmit;
        }

        void clickAction(String id, Player player) {
            DialogButton btn = lastActions.stream().filter(b -> id.equals(b.id())).findFirst().orElseThrow();
            btn.onClick().handle(player);
        }

        void submitValue(String value) {
            assertNotNull(lastSubmit, "Expected value input dialog to be open");
            Consumer<String> cb = lastSubmit;
            lastSubmit = null;
            cb.accept(value);
        }

        @Override
        public void closeDialog(Player player) {}

        @Override
        public void showNotice(Player player, Component title, List<Component> body, DialogButton ok) {}

        @Override
        public void showConfirmation(Player player, Component title, List<Component> body, DialogButton yes, DialogButton no) {
            this.lastActions = List.of(yes, no);
        }

        @Override
        public void showMultiAction(Player player, Component title, List<Component> body, List<DialogButton> actions) {
            this.lastActions = actions;
        }

        @Override
        public void showMultiAction(Player player, Component title, List<DialogBodyEntry> body, List<DialogButton> actions, DialogButton exit, int columns) {
            this.lastActions = actions;
        }

        @Override
        public void showValueInput(Player player, Component title, List<DialogBodyEntry> body, DialogTextField field, Consumer<String> onSubmit, DialogButton back) {
            this.lastSubmit = onSubmit;
        }

        @Override
        public void showSearchDialog(Player player, Component title, List<DialogBodyEntry> body, DialogTextField field, List<DialogButton> actions, DialogButton exit, int columns, Consumer<String> onSearch) {
            this.lastActions = actions;
        }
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

    private static Server mockServer(boolean onlineMode, World survivalWorld, World authWorld,
                                     AsyncScheduler asyncScheduler, PluginManager pm) {
        return (Server) Proxy.newProxyInstance(
                Server.class.getClassLoader(),
                new Class<?>[]{Server.class},
                (proxy, method, args) -> switch (method.getName()) {
                    case "getOnlineMode" -> onlineMode;
                    case "isOwnedByCurrentRegion" -> asyncScheduler == null;
                    case "getOnlinePlayers" -> Collections.emptyList();
                    case "getAsyncScheduler" -> asyncScheduler;
                    case "getPluginManager" -> pm;
                    case "getWorlds" -> survivalWorld != null ? List.of(survivalWorld) : Collections.emptyList();
                    case "getWorld" -> {
                        if (args != null && args.length == 1 && args[0] instanceof String name) {
                            if (authWorld != null && "nexus_auth".equals(name)) yield authWorld;
                            if (survivalWorld != null && "world".equals(name)) yield survivalWorld;
                        }
                        yield null;
                    }
                    default -> defaultValue(method.getReturnType());
                });
    }

    private static World proxyWorld(String name) {
        UUID uid = UUID.nameUUIDFromBytes(name.getBytes(StandardCharsets.UTF_8));
        return (World) Proxy.newProxyInstance(
                World.class.getClassLoader(),
                new Class<?>[]{World.class},
                (proxy, method, args) -> switch (method.getName()) {
                    case "getName" -> name;
                    case "getUID" -> uid;
                    case "getPlayers" -> Collections.emptyList();
                    case "equals" -> proxy == args[0];
                    case "hashCode" -> uid.hashCode();
                    default -> defaultValue(method.getReturnType());
                });
    }

    private static Player proxyPlayer(UUID uuid, String name, Server server, World world, String ip,
                                      boolean op, Set<String> perms, List<String> performed,
                                      EntityScheduler scheduler, Consumer<byte[]> outgoing) {
        InetSocketAddress addr = new InetSocketAddress(ip, 25565);
        Location loc = new Location(world, 0.5, 64.0, 0.5);
        return (Player) Proxy.newProxyInstance(
                Player.class.getClassLoader(),
                new Class<?>[]{Player.class},
                (proxy, method, args) -> switch (method.getName()) {
                    case "getUniqueId" -> uuid;
                    case "getName" -> name;
                    case "getAddress" -> addr;
                    case "getServer" -> server;
                    case "getWorld" -> world;
                    case "getLocation" -> loc;
                    case "isOnline" -> true;
                    case "isOp" -> op;
                    case "hasPermission" -> op || (args != null && args.length == 1 && perms.contains(String.valueOf(args[0])));
                    case "getScheduler" -> scheduler;
                    case "performCommand" -> {
                        if (args != null && args.length == 1) {
                            performed.add(String.valueOf(args[0]));
                        }
                        yield true;
                    }
                    case "sendPluginMessage" -> {
                        if (outgoing != null && args != null && args.length >= 3 && args[2] instanceof byte[] bytes) {
                            outgoing.accept(bytes);
                        }
                        yield null;
                    }
                    case "equals" -> proxy == args[0];
                    case "hashCode" -> uuid.hashCode();
                    case "toString" -> "MockPlayer[" + name + "]";
                    default -> defaultValue(method.getReturnType());
                });
    }

    private static byte[] encodePacket(String messageType, String data) throws Exception {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        writeUtf(out, ClientModBridge.SUBPROTOCOL);
        writeUtf(out, messageType);
        writeUtf(out, data);
        return out.toByteArray();
    }

    private static void writeUtf(ByteArrayOutputStream out, String s) throws Exception {
        byte[] bytes = s.getBytes(StandardCharsets.UTF_8);
        int value = bytes.length;
        while ((value & -128) != 0) {
            out.write(value & 127 | 128);
            value >>>= 7;
        }
        out.write(value & 127);
        out.write(bytes);
    }

    private static Object defaultValue(Class<?> rt) {
        if (rt == boolean.class) return false;
        if (rt == int.class) return 0;
        if (rt == long.class) return 0L;
        if (rt == double.class) return 0.0;
        if (rt == float.class) return 0.0f;
        return null;
    }
}
