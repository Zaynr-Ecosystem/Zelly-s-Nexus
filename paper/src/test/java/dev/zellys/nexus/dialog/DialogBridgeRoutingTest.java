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
package dev.zellys.nexus.dialog;

import dev.zellys.nexus.platform.BedrockIdentity;
import dev.zellys.nexus.platform.BedrockPlatform;
import java.lang.reflect.Proxy;
import java.util.Optional;
import org.bukkit.entity.Player;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertSame;

class DialogBridgeRoutingTest {
    private final RecordingDialogBridge javaBridge = new RecordingDialogBridge();
    private final RecordingDialogBridge bedrockBridge = new RecordingDialogBridge();

    @Test
    void unavailablePlatformKeepsJavaBridge() {
        BedrockPlatform platform = new FakePlatform(false, true);
        assertSame(javaBridge, DialogBridgeFactory.select(player(), javaBridge, platform, bedrockBridge, true));
    }

    @Test
    void bedrockPlayerUsesBedrockForms() {
        BedrockPlatform platform = new FakePlatform(true, true);
        assertSame(bedrockBridge, DialogBridgeFactory.select(player(), javaBridge, platform, bedrockBridge, true));
    }

    @Test
    void javaPlayerKeepsJavaBridge() {
        BedrockPlatform platform = new FakePlatform(true, false);
        assertSame(javaBridge, DialogBridgeFactory.select(player(), javaBridge, platform, bedrockBridge, true));
    }

    @Test
    void disabledBedrockFormsKeepJavaBridge() {
        BedrockPlatform platform = new FakePlatform(true, true);
        assertSame(javaBridge, DialogBridgeFactory.select(player(), javaBridge, platform, bedrockBridge, false));
    }

    @Test
    void missingCumulusBridgeKeepsJavaBridge() {
        BedrockPlatform platform = new FakePlatform(true, true);
        assertSame(javaBridge, DialogBridgeFactory.select(player(), javaBridge, platform, null, true));
    }

    @Test
    void missingPlatformKeepsJavaBridge() {
        assertSame(javaBridge, DialogBridgeFactory.select(player(), javaBridge, null, bedrockBridge, true));
    }

    private static Player player() {
        return (Player) Proxy.newProxyInstance(
            Player.class.getClassLoader(),
            new Class<?>[]{Player.class},
            (proxy, method, arguments) -> {
                if ("toString".equals(method.getName())) {
                    return "fake-player";
                }
                if ("hashCode".equals(method.getName())) {
                    return System.identityHashCode(proxy);
                }
                if ("equals".equals(method.getName())) {
                    return proxy == arguments[0];
                }
                Class<?> type = method.getReturnType();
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
                    return 0.0d;
                }
                if (type == float.class) {
                    return 0.0f;
                }
                if (type == short.class) {
                    return (short) 0;
                }
                if (type == byte.class) {
                    return (byte) 0;
                }
                if (type == char.class) {
                    return (char) 0;
                }
                return null;
            });
    }

    private record FakePlatform(boolean available, boolean bedrock) implements BedrockPlatform {
        @Override
        public boolean isBedrock(Player player) {
            return bedrock;
        }

        @Override
        public Optional<BedrockIdentity> identity(Player player) {
            return Optional.empty();
        }

        @Override
        public String prefix() {
            return ".";
        }
    }
}
