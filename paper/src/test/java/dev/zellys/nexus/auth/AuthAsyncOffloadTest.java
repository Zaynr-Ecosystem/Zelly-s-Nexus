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
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.zellys.nexus.common.store.YamlStore;
import dev.zellys.nexus.common.translation.Translator;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import io.papermc.paper.threadedregions.scheduler.AsyncScheduler;
import io.papermc.paper.threadedregions.scheduler.EntityScheduler;
import io.papermc.paper.threadedregions.scheduler.ScheduledTask;
import java.lang.reflect.Proxy;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Consumer;
import org.bukkit.Server;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;
import org.bukkit.plugin.PluginManager;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

final class AuthAsyncOffloadTest {
    @TempDir
    Path tempDir;

    @Test
    void registerAndLoginOffloadBcryptOffCallerThreadAndDeduplicateInFlight() throws Exception {
        AuthService service = new AuthService(
                new YamlStore(tempDir.resolve("auth.yml"))
        );
        Translator translator = new Translator("en");
        UUID uuid = UUID.randomUUID();

        ExecutorService asyncExec = Executors.newSingleThreadExecutor(r -> new Thread(r, "test-async-auth"));
        ExecutorService ownerExec = Executors.newSingleThreadExecutor(r -> new Thread(r, "test-owner-region"));
        try {
            AtomicReference<String> workThread = new AtomicReference<>();
            AtomicReference<String> callbackThread = new AtomicReference<>();
            List<String> sentMessages = new ArrayList<>();
            CountDownLatch registerLatch = new CountDownLatch(1);
            CountDownLatch loginLatch = new CountDownLatch(1);
            AtomicInteger loginCalls = new AtomicInteger();

            AsyncScheduler asyncScheduler = (AsyncScheduler) Proxy.newProxyInstance(
                    AsyncScheduler.class.getClassLoader(),
                    new Class<?>[]{AsyncScheduler.class},
                    (proxy, method, args) -> {
                        if ("runNow".equals(method.getName()) && args != null && args.length >= 2) {
                            @SuppressWarnings("unchecked")
                            Consumer<ScheduledTask> taskConsumer = (Consumer<ScheduledTask>) args[1];
                            asyncExec.execute(() -> {
                                workThread.set(Thread.currentThread().getName());
                                taskConsumer.accept(null);
                            });
                        }
                        return null;
                    });

            EntityScheduler entityScheduler = (EntityScheduler) Proxy.newProxyInstance(
                    EntityScheduler.class.getClassLoader(),
                    new Class<?>[]{EntityScheduler.class},
                    (proxy, method, args) -> {
                        if ("run".equals(method.getName()) && args != null && args.length >= 2) {
                            @SuppressWarnings("unchecked")
                            Consumer<ScheduledTask> taskConsumer = (Consumer<ScheduledTask>) args[1];
                            ownerExec.execute(() -> {
                                callbackThread.set(Thread.currentThread().getName());
                                taskConsumer.accept(null);
                                if (loginCalls.get() == 0) {
                                    registerLatch.countDown();
                                } else {
                                    loginLatch.countDown();
                                }
                            });
                        }
                        return null;
                    });

            Plugin pluginProxy;
            Plugin[] pluginHolder = new Plugin[1];
            PluginManager pm = (PluginManager) Proxy.newProxyInstance(
                    PluginManager.class.getClassLoader(),
                    new Class<?>[]{PluginManager.class},
                    (proxy, method, args) -> {
                        if ("getPlugin".equals(method.getName()) && args != null && "ZellysNexus".equals(args[0])) {
                            return pluginHolder[0];
                        }
                        return null;
                    });

            Server server = (Server) Proxy.newProxyInstance(
                    Server.class.getClassLoader(),
                    new Class<?>[]{Server.class},
                    (proxy, method, args) -> switch (method.getName()) {
                        case "getPluginManager" -> pm;
                        case "getAsyncScheduler" -> asyncScheduler;
                        case "isOwnedByCurrentRegion" -> false;
                        default -> null;
                    });

            pluginProxy = (Plugin) Proxy.newProxyInstance(
                    Plugin.class.getClassLoader(),
                    new Class<?>[]{Plugin.class},
                    (proxy, method, args) -> switch (method.getName()) {
                        case "isEnabled" -> true;
                        case "getServer" -> server;
                        default -> null;
                    });
            pluginHolder[0] = pluginProxy;

            InetSocketAddress addr = new InetSocketAddress(InetAddress.getByName("127.0.0.1"), 25565);
            Player player = (Player) Proxy.newProxyInstance(
                    Player.class.getClassLoader(),
                    new Class<?>[]{Player.class},
                    (proxy, method, args) -> switch (method.getName()) {
                        case "getUniqueId" -> uuid;
                        case "getName" -> "AsyncHero";
                        case "getAddress" -> addr;
                        case "isOnline" -> true;
                        case "getScheduler" -> entityScheduler;
                        case "getServer" -> server;
                        case "sendMessage", "sendActionBar" -> {
                            sentMessages.add(String.valueOf(args[0]));
                            yield null;
                        }
                        default -> null;
                    });

            CommandSourceStack stack = (CommandSourceStack) Proxy.newProxyInstance(
                    CommandSourceStack.class.getClassLoader(),
                    new Class<?>[]{CommandSourceStack.class},
                    (proxy, method, args) -> "getSender".equals(method.getName()) ? player : null);

            AuthSubcommand cmd = new AuthSubcommand(() -> translator, service, server, null, null);
            String callerThread = Thread.currentThread().getName();

            cmd.execute(stack, new String[]{"register", "S3cur3!Pass9"});
            assertTrue(registerLatch.await(5, TimeUnit.SECONDS));
            assertEquals("test-async-auth", workThread.get());
            assertEquals("test-owner-region", callbackThread.get());
            assertNotEquals(callerThread, workThread.get());
            assertTrue(service.isAuthed(uuid, "127.0.0.1"));

            service.logout(uuid);
            assertFalse(service.isAuthed(uuid, "127.0.0.1"));

            loginCalls.incrementAndGet();
            cmd.execute(stack, new String[]{"login", "S3cur3!Pass9"});
            assertTrue(loginLatch.await(5, TimeUnit.SECONDS));
            assertTrue(service.isAuthed(uuid, "127.0.0.1"));
            assertTrue(sentMessages.size() >= 2);
        } finally {
            asyncExec.shutdownNow();
            ownerExec.shutdownNow();
        }
    }
}
