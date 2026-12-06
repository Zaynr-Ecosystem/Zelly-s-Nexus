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
import java.lang.reflect.Method;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.Consumer;
import org.bukkit.Server;

public final class FloodgateSupport {
    public record BedrockIdentity(UUID correctUniqueId, String correctUsername, boolean linked, String prefix) {
    }

    interface Bridge {
        boolean isFloodgatePlayer(UUID uuid);

        boolean isFloodgateId(UUID uuid);

        BedrockIdentity player(UUID uuid);
    }

    private final boolean available;
    private final Bridge bridge;
    private final Consumer<String> logger;
    private final AtomicBoolean failureLogged = new AtomicBoolean();

    public static FloodgateSupport detect(Server server, Consumer<String> logger) {
        Consumer<String> sink = logger != null ? logger : message -> {
        };
        boolean enabled = server != null && server.getPluginManager().isPluginEnabled("floodgate");
        if (!enabled) {
            return new FloodgateSupport(false, null, sink);
        }
        try {
            return new FloodgateSupport(true, new ReflectiveBridge(), sink);
        } catch (Throwable error) {
            sink.accept("Floodgate is enabled but its API could not be loaded: " + error.getClass().getSimpleName());
            return new FloodgateSupport(false, null, sink);
        }
    }

    FloodgateSupport(boolean available, Bridge bridge, Consumer<String> logger) {
        this.available = available;
        this.bridge = bridge;
        this.logger = logger != null ? logger : message -> {
        };
    }

    public boolean available() {
        return available;
    }

    public boolean isFloodgateId(UUID uuid) {
        if (!available || uuid == null) {
            return false;
        }
        try {
            return bridge.isFloodgateId(uuid);
        } catch (Throwable error) {
            logFailure(error);
            return false;
        }
    }

    public Optional<BedrockIdentity> identify(UUID playerId) {
        if (!available || playerId == null) {
            return Optional.empty();
        }
        try {
            if (!bridge.isFloodgatePlayer(playerId)) {
                return Optional.empty();
            }
            return Optional.ofNullable(bridge.player(playerId));
        } catch (Throwable error) {
            logFailure(error);
            return Optional.empty();
        }
    }

    private void logFailure(Throwable error) {
        if (failureLogged.compareAndSet(false, true)) {
            logger.accept(ConsoleLog.text(TranslationKey.CONSOLE_FLOODGATE_UNAVAILABLE, error.getClass().getSimpleName()));
        }
    }

    private static final class ReflectiveBridge implements Bridge {
        private final Object api;
        private final Class<?> playerClass;
        private final Method isFloodgatePlayer;
        private final Method isFloodgateId;
        private final Method getPlayer;
        private final Method getPlayerPrefix;
        private final Method getCorrectUniqueId;
        private final Method getCorrectUsername;
        private final Method isLinked;

        private ReflectiveBridge() throws ReflectiveOperationException {
            Class<?> apiClass = Class.forName(dev.zellys.nexus.integration.ReflectionRegistry.FLOODGATE_API);
            playerClass = Class.forName(dev.zellys.nexus.integration.ReflectionRegistry.FLOODGATE_PLAYER);
            api = apiClass.getMethod("getInstance").invoke(null);
            isFloodgatePlayer = apiClass.getMethod("isFloodgatePlayer", UUID.class);
            isFloodgateId = apiClass.getMethod("isFloodgateId", UUID.class);
            getPlayer = apiClass.getMethod("getPlayer", UUID.class);
            getPlayerPrefix = apiClass.getMethod("getPlayerPrefix");
            getCorrectUniqueId = playerClass.getMethod("getCorrectUniqueId");
            getCorrectUsername = playerClass.getMethod("getCorrectUsername");
            isLinked = playerClass.getMethod("isLinked");
        }

        @Override
        public boolean isFloodgatePlayer(UUID uuid) {
            try {
                return (Boolean) isFloodgatePlayer.invoke(api, uuid);
            } catch (ReflectiveOperationException error) {
                throw new IllegalStateException(error);
            }
        }

        @Override
        public boolean isFloodgateId(UUID uuid) {
            try {
                return (Boolean) isFloodgateId.invoke(api, uuid);
            } catch (ReflectiveOperationException error) {
                throw new IllegalStateException(error);
            }
        }

        @Override
        public BedrockIdentity player(UUID uuid) {
            try {
                Object player = getPlayer.invoke(api, uuid);
                if (player == null || !playerClass.isInstance(player)) {
                    return null;
                }
                return new BedrockIdentity(
                        (UUID) getCorrectUniqueId.invoke(player),
                        (String) getCorrectUsername.invoke(player),
                        (Boolean) isLinked.invoke(player),
                        (String) getPlayerPrefix.invoke(api)
                );
            } catch (ReflectiveOperationException error) {
                throw new IllegalStateException(error);
            }
        }
    }
}
