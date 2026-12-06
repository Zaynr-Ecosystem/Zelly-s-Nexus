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

import dev.zellys.nexus.common.translation.TranslationKey;
import dev.zellys.nexus.text.ConsoleLog;
import dev.zellys.nexus.integration.PublicReflect;
import com.destroystokyo.paper.event.player.PlayerHandshakeEvent;
import com.destroystokyo.paper.profile.PlayerProfile;
import dev.zellys.nexus.ZellysNexus;
import dev.zellys.nexus.integration.PublicReflect;
import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.security.KeyPair;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;

import org.bukkit.Bukkit;
import org.bukkit.Server;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.AsyncPlayerPreLoginEvent;

/**
 * Direct premium verifier using PacketEvents login handshake with fallback to password.
 */
public final class PacketEventsDirectVerifier implements DirectPremiumVerifier {
    private static final String HANDLER_NAME = "zellys_nexus_login";

    public record VerifiedSession(UUID uuid, String name, long verifiedAtMillis, String detail) {
    }

    private final Map<UUID, VerifiedSession> sessionsByUuid = new ConcurrentHashMap<>();
    private final Map<String, VerifiedSession> sessionsByName = new ConcurrentHashMap<>();
    private final Map<String, Long> pendingHandshakes = new ConcurrentHashMap<>();
    private final Consumer<String> logger;
    private final boolean available;

    public static PacketEventsDirectVerifier create(Server server, Consumer<String> logger) {
        Consumer<String> sink = logger != null ? logger : message -> {
        };
        boolean supported = false;
        try {
            Class.forName("com.github.retrooper.packetevents.PacketEvents");
            supported = true;
        } catch (ClassNotFoundException ignored) {
            if (server != null && server.getPluginManager().getPlugin("packetevents") != null) {
                supported = true;
            }
        }
        if (!supported) {
            try {
                Class.forName("net.minecraft.server.network.ServerLoginPacketListenerImpl");
                Class.forName("io.netty.channel.ChannelInboundHandler");
                supported = true;
            } catch (ClassNotFoundException ignored) {
                supported = false;
            }
        }
        return new PacketEventsDirectVerifier(supported, sink);
    }

    public PacketEventsDirectVerifier(boolean available, Consumer<String> logger) {
        this.available = available;
        this.logger = logger != null ? logger : message -> {
        };
    }

    @Override
    public boolean isAvailable() {
        return available;
    }

    /**
     * Records a verified Mojang account session from the handshake.
     */
    public void recordVerifiedSession(UUID uuid, String name, String detail) {
        if (uuid == null || name == null) {
            return;
        }
        VerifiedSession session = new VerifiedSession(uuid, name, System.currentTimeMillis(), detail);
        sessionsByUuid.put(uuid, session);
        sessionsByName.put(name.toLowerCase(Locale.ROOT), session);
    }

    /**
     * Clears cached session for a disconnecting or logging-out player.
     */
    public void clearSession(UUID uuid) {
        if (uuid == null) {
            return;
        }
        VerifiedSession removed = sessionsByUuid.remove(uuid);
        if (removed != null) {
            sessionsByName.remove(removed.name().toLowerCase(Locale.ROOT));
        }
    }

    public void completeHandshakeOnPreLogin(AsyncPlayerPreLoginEvent event, AuthService service,
                                            boolean serverOnlineMode, boolean proxyOnlineMode) {
        if (!available || serverOnlineMode || proxyOnlineMode || event == null) {
            return;
        }
        String name = event.getName();
        UUID uuid = event.getUniqueId();
        if (name == null || uuid == null) {
            return;
        }
        Long started = pendingHandshakes.remove(name.toLowerCase(Locale.ROOT));
        UUID offlineId = AuthService.offlineUuid(name);
        if (started != null && !uuid.equals(offlineId)) {
            recordVerifiedSession(uuid, name, "mojang-encryption-handshake");
            recordVerifiedSession(offlineId, name, "mojang-encryption-handshake");
            if (service != null && !service.hasAccount(uuid)) {
                PlayerProfile current = event.getPlayerProfile();
                PlayerProfile offlineProfile = Bukkit.createProfileExact(offlineId, current.getName());
                offlineProfile.setProperties(current.getProperties());
                event.setPlayerProfile(offlineProfile);
            }
        }
    }

    public void attachLoginHandshake(ZellysNexus plugin, MojangResolver mojangResolver, AuthService authService,
                                     java.util.function.BooleanSupplier enabled) {
        if (!available || plugin == null || mojangResolver == null) {
            return;
        }
        try {
            LoginBridge bridge = new LoginBridge(mojangResolver, authService);
            plugin.registerEvents("auth", new Listener() {
                @EventHandler(priority = EventPriority.LOWEST)
                public void onHandshake(PlayerHandshakeEvent event) {
                    if (enabled.getAsBoolean() && !plugin.getServer().getOnlineMode()) {
                        bridge.injectPendingChannels(plugin.getServer());
                    }
                }
            });
        } catch (Throwable error) {
            logger.accept(ConsoleLog.text(TranslationKey.CONSOLE_LOGIN_BRIDGE_UNAVAILABLE, error.getClass().getSimpleName()));
        }
    }

    /**
     * Resolves every server and Netty class, field and method the login bridge reflects on.
     * Empty when all of them exist; the Paper boot gate fails on any entry.
     */
    public List<String> reflectionProblems() {
        List<String> problems = new ArrayList<>();
        if (!available) {
            return problems;
        }
        try {
            new LoginBridge(null, null);
        } catch (Throwable error) {
            problems.add("auth.login-bridge: " + error.getClass().getSimpleName() + " " + error.getMessage());
        }
        return problems;
    }

    @Override
    public PremiumVerifier.Result verify(UUID uuid, String name) {
        if (!available) {
            return PremiumVerifier.Result.notVerified("packetevents unavailable; falling back to password");
        }
        if (uuid == null || name == null || name.isBlank()) {
            return PremiumVerifier.Result.notVerified("missing player identity");
        }

        VerifiedSession session = sessionsByUuid.get(uuid);
        if (session == null) {
            session = sessionsByName.get(name.toLowerCase(Locale.ROOT));
        }

        if (session != null && session.name().equalsIgnoreCase(name)) {
            return PremiumVerifier.Result.verified("verified via PacketEvents handshake (" + session.detail() + ")");
        }

        return PremiumVerifier.Result.notVerified("handshake unverified or failed; falling back to password");
    }

    private final class LoginBridge {
        private final MojangResolver mojangResolver;
        private final AuthService authService;
        private final Class<?> loginListenerClass;
        private final Class<?> helloPacketClass;
        private final Class<?> channelInboundHandlerClass;
        private final Field challengeField;
        private final Field stateField;
        private final Field requestedUsernameField;
        private final Field requestedUuidField;
        private final Field serverField;
        private final Field channelField;
        private final Field packetListenerField;
        private final Field connectionsField;
        private final Field pendingConnectionsField;
        private final Method getKeyPairMethod;
        private final Method sendPacketMethod;
        private final Method helloNameMethod;
        private final Method helloUuidMethod;
        private final Constructor<?> clientboundHelloCtor;
        private final Object stateKeyEnum;
        /*
         * Netty methods are looked up on its public interfaces. The runtime classes (for example
         * AbstractChannelHandlerContext) are package-private, so a Method taken from getClass() throws
         * IllegalAccessException when invoked from here and the player is dropped on join.
         */
        private final Method ctxFireChannelRead;
        private final Class<?> ctxInterface;
        private final Method channelPipeline;
        private final Method channelEventLoop;
        private final Method pipelineGet;
        private final Method pipelineAddBefore;
        private final Method craftServerGetServer;
        private final Method serverGetConnection;

        LoginBridge(MojangResolver mojangResolver, AuthService authService) throws Exception {
            this.mojangResolver = mojangResolver;
            this.authService = authService;
            this.loginListenerClass = Class.forName("net.minecraft.server.network.ServerLoginPacketListenerImpl");
            this.helloPacketClass = Class.forName("net.minecraft.network.protocol.login.ServerboundHelloPacket");
            this.channelInboundHandlerClass = Class.forName("io.netty.channel.ChannelInboundHandler");
            Class<?> connectionClass = Class.forName("net.minecraft.network.Connection");
            Class<?> serverConnClass = Class.forName("net.minecraft.server.network.ServerConnectionListener");
            Class<?> mcServerClass = Class.forName("net.minecraft.server.MinecraftServer");
            Class<?> packetClass = Class.forName("net.minecraft.network.protocol.Packet");
            Class<?> clientboundHelloClass = Class.forName("net.minecraft.network.protocol.login.ClientboundHelloPacket");
            Class<?> stateEnumClass = Class.forName("net.minecraft.server.network.ServerLoginPacketListenerImpl$State");

            this.challengeField = accessibleField(loginListenerClass, "challenge");
            this.stateField = accessibleField(loginListenerClass, "state");
            this.requestedUsernameField = accessibleField(loginListenerClass, "requestedUsername");
            this.requestedUuidField = accessibleField(loginListenerClass, "requestedUuid");
            this.serverField = accessibleField(loginListenerClass, "server");
            this.channelField = accessibleField(connectionClass, "channel");
            this.packetListenerField = accessibleField(connectionClass, "packetListener");
            this.connectionsField = accessibleField(serverConnClass, "connections");
            this.pendingConnectionsField = firstAccessibleField(serverConnClass, "pendingConnections", "pending");
            this.getKeyPairMethod = mcServerClass.getMethod("getKeyPair");
            this.sendPacketMethod = connectionClass.getMethod("send", packetClass);
            this.helloNameMethod = helloPacketClass.getMethod("name");
            this.helloUuidMethod = helloPacketClass.getMethod("profileId");
            this.clientboundHelloCtor = clientboundHelloClass.getConstructor(String.class, byte[].class, byte[].class, boolean.class);
            Object foundKey = null;
            for (Object constant : stateEnumClass.getEnumConstants()) {
                if ("KEY".equals(constant.toString())) {
                    foundKey = constant;
                    break;
                }
            }
            this.stateKeyEnum = foundKey;
            this.ctxInterface = Class.forName("io.netty.channel.ChannelHandlerContext");
            this.ctxFireChannelRead = ctxInterface.getMethod("fireChannelRead", Object.class);
            Class<?> channelInterface = Class.forName("io.netty.channel.Channel");
            Class<?> pipelineInterface = Class.forName("io.netty.channel.ChannelPipeline");
            this.channelPipeline = channelInterface.getMethod("pipeline");
            this.channelEventLoop = channelInterface.getMethod("eventLoop");
            this.pipelineGet = pipelineInterface.getMethod("get", String.class);
            this.pipelineAddBefore = pipelineInterface.getMethod("addBefore", String.class, String.class,
                    Class.forName("io.netty.channel.ChannelHandler"));
            this.craftServerGetServer = PublicReflect.method(Class.forName("org.bukkit.craftbukkit.CraftServer"), "getServer");
            this.serverGetConnection = PublicReflect.method(mcServerClass, "getConnection");
        }

        private Object forward(Object ctx, Object msg) throws Exception {
            return ctxFireChannelRead.invoke(ctx, msg);
        }

        void injectPendingChannels(Server bukkitServer) {
            try {
                Object mcServer = craftServerGetServer.invoke(bukkitServer);
                Object serverConn = serverGetConnection.invoke(mcServer);
                inspectConnections((Collection<?>) connectionsField.get(serverConn));
                inspectConnections((Collection<?>) pendingConnectionsField.get(serverConn));
            } catch (Throwable error) {
                logger.accept(ConsoleLog.text(TranslationKey.CONSOLE_LOGIN_INSPECT_FAILED, error.getClass().getSimpleName()));
            }
        }

        private void inspectConnections(Collection<?> list) throws Exception {
            if (list == null) {
                return;
            }
            for (Object connection : list.toArray()) {
                if (connection == null) {
                    continue;
                }
                Object listener = packetListenerField.get(connection);
                if (!loginListenerClass.isInstance(listener)) {
                    continue;
                }
                Object channel = channelField.get(connection);
                if (channel == null) {
                    continue;
                }
                Object pipeline = channelPipeline.invoke(channel);
                if (pipelineGet.invoke(pipeline, HANDLER_NAME) != null) {
                    continue;
                }
                Object handler = createHandler(connection, listener, channel);
                pipelineAddBefore.invoke(pipeline, "packet_handler", HANDLER_NAME, handler);
            }
        }

        private Object createHandler(Object connection, Object loginListener, Object channel) {
            return Proxy.newProxyInstance(
                    channelInboundHandlerClass.getClassLoader(),
                    new Class<?>[]{channelInboundHandlerClass},
                    (proxy, method, args) -> {
                        String m = method.getName();
                        if ("channelRead".equals(m) && args != null && args.length == 2) {
                            Object ctx = args[0];
                            Object msg = args[1];
                            if (helloPacketClass.isInstance(msg)) {
                                try {
                                    handleHelloPacket(ctx, msg, connection, loginListener, channel);
                                } catch (Throwable error) {
                                    logger.accept(ConsoleLog.text(TranslationKey.CONSOLE_LOGIN_BRIDGE_SKIPPED, error.getClass().getSimpleName()));
                                    forward(ctx, msg);
                                }
                                return null;
                            }
                            return forward(ctx, msg);
                        }
                        if (args != null && args.length >= 1 && (m.startsWith("channel") || "userEventTriggered".equals(m) || "exceptionCaught".equals(m))) {
                            Object ctx = args[0];
                            String fireName = "fire" + Character.toUpperCase(m.charAt(0)) + m.substring(1);
                            for (Method cm : ctxInterface.getMethods()) {
                                if (cm.getName().equals(fireName) && cm.getParameterCount() == args.length - 1) {
                                    return args.length == 1 ? cm.invoke(ctx) : cm.invoke(ctx, args[1]);
                                }
                            }
                        }
                        if ("equals".equals(m)) {
                            return proxy == args[0];
                        }
                        if ("hashCode".equals(m)) {
                            return System.identityHashCode(proxy);
                        }
                        if ("toString".equals(m)) {
                            return HANDLER_NAME;
                        }
                        return null;
                    });
        }

        private void handleHelloPacket(Object ctx, Object msg, Object connection, Object loginListener, Object channel) throws Exception {
            String name = (String) helloNameMethod.invoke(msg);
            UUID clientUuid = (UUID) helloUuidMethod.invoke(msg);
            if (name == null || name.startsWith(".")
                    || (authService != null && "password".equals(authService.accountMode(AuthService.offlineUuid(name))))) {
                forward(ctx, msg);
                return;
            }
            java.util.concurrent.Executor eventLoop = (java.util.concurrent.Executor) channelEventLoop.invoke(channel);
            mojangResolver.resolve(name).whenComplete((profile, error) -> {
                try {
                    eventLoop.execute(() -> {
                        try {
                            if (profile != null && profile.premium() && stateKeyEnum != null) {
                                requestedUuidField.set(loginListener, clientUuid);
                                requestedUsernameField.set(loginListener, name);
                                stateField.set(loginListener, stateKeyEnum);
                                Object mcServer = serverField.get(loginListener);
                                KeyPair keyPair = (KeyPair) getKeyPairMethod.invoke(mcServer);
                                byte[] pubKey = keyPair.getPublic().getEncoded();
                                byte[] challenge = (byte[]) challengeField.get(loginListener);
                                Object clientboundHello = clientboundHelloCtor.newInstance("", pubKey, challenge, true);
                                pendingHandshakes.put(name.toLowerCase(Locale.ROOT), System.currentTimeMillis());
                                sendPacketMethod.invoke(connection, clientboundHello);
                            } else {
                                forward(ctx, msg);
                            }
                        } catch (Throwable inner) {
                            logger.accept(ConsoleLog.text(TranslationKey.CONSOLE_HANDSHAKE_FALLBACK, name, inner.getClass().getSimpleName()));
                            try {
                                forward(ctx, msg);
                            } catch (Throwable ignored) {
                                // the connection is already closed
                            }
                        }
                    });
                } catch (Throwable outer) {
                    logger.accept(ConsoleLog.text(TranslationKey.CONSOLE_EVENTLOOP_FAILED, name, outer.getClass().getSimpleName()));
                }
            });
        }

        /** The pending-connection queue is named {@code pendingConnections} on 26.3 and {@code pending} on 26.1 and 26.2. */
        private static Field firstAccessibleField(Class<?> owner, String first, String second) throws NoSuchFieldException {
            try {
                return accessibleField(owner, first);
            } catch (NoSuchFieldException missing) {
                return accessibleField(owner, second);
            }
        }

        private static Field accessibleField(Class<?> owner, String name) throws NoSuchFieldException {
            Field f = owner.getDeclaredField(name);
            f.setAccessible(true);
            return f;
        }
    }
}
