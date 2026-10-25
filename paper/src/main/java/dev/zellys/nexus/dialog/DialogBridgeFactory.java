/*
 * Copyright (c) 2026 Zar
 *
 * This file is part of Zelly's Nexus <https://github.com/Zaynr-Ecosystem/Zelly-s-Nexus>.
 *
 * Zelly's Nexus is licensed under the PolyForm Noncommercial License 1.0.0,
 * plus this project's additional terms. Both are included in full in the
 * LICENSE file at the root of this repository.
 */
package dev.zellys.nexus.dialog;

import dev.zellys.nexus.ZellysNexus;
import dev.zellys.nexus.dialog.impl.PaperDialogBridge;
import dev.zellys.nexus.platform.BedrockPlatform;
import dev.zellys.nexus.platform.BedrockPlatforms;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

public final class DialogBridgeFactory {
    private static final String PAPER_PROBE = "io.papermc.paper.dialog.Dialog";
    private static boolean paperWarningLogged = false;
    private static final String CUMULUS_PROBE = "org.geysermc.cumulus.form.SimpleForm";
    private static final String BEDROCK_BRIDGE = "dev.zellys.nexus.dialog.impl.CumulusDialogBridge";
    private static final String FORM_SENDER = "dev.zellys.nexus.platform.BedrockFormSender";

    private static @Nullable DialogBridge testBridge;
    private static @Nullable DialogBridge javaBridge;
    private static @Nullable BedrockPlatform platform;
    private static @Nullable DialogBridge bedrockBridge;

    private DialogBridgeFactory() {
    }

    public static void setTestBridge(@Nullable DialogBridge test) {
        testBridge = test;
    }

    public static @Nullable DialogBridge getBridge(@NotNull ZellysNexus plugin, @NotNull Player player) {
        if (testBridge != null) {
            return testBridge;
        }
        if (plugin.config() == null || !plugin.config().dialogs()) {
            return null;
        }
        DialogBridge java = javaBridge(plugin);
        BedrockPlatform bedrock = platform(plugin);
        DialogBridge forms = bedrockBridge(plugin, java, bedrock);
        return select(player, java, bedrock, forms, plugin.config().bedrockForms());
    }

    public static boolean isPaperDialogAvailable() {
        try {
            Class.forName(PAPER_PROBE);
            return true;
        } catch (Throwable ignored) {
            return false;
        }
    }

    static @Nullable DialogBridge select(
        @NotNull Player player,
        @Nullable DialogBridge javaBridge,
        @Nullable BedrockPlatform platform,
        @Nullable DialogBridge bedrockBridge,
        boolean bedrockForms
    ) {
        if (bedrockForms && platform != null && platform.available() && bedrockBridge != null && platform.isBedrock(player)) {
            return bedrockBridge;
        }
        return javaBridge;
    }

    private static @Nullable DialogBridge javaBridge(@NotNull ZellysNexus plugin) {
        if (!isPaperDialogAvailable()) {
            if (!paperWarningLogged) {
                plugin.getLogger().warning("Paper Dialog API is not available on this server; dialogs will fallback to inventory menus.");
                paperWarningLogged = true;
            }
            return null;
        }
        DialogBridge current = javaBridge;
        if (current == null) {
            current = new PaperDialogBridge(plugin);
            javaBridge = current;
        }
        return current;
    }

    private static @NotNull BedrockPlatform platform(@NotNull ZellysNexus plugin) {
        BedrockPlatform current = platform;
        if (current == null) {
            current = BedrockPlatforms.load(plugin);
            platform = current;
        }
        return current;
    }

    private static @Nullable DialogBridge bedrockBridge(
        @NotNull ZellysNexus plugin,
        @NotNull DialogBridge java,
        @NotNull BedrockPlatform bedrock
    ) {
        DialogBridge current = bedrockBridge;
        if (current != null) {
            return current;
        }
        if (!bedrock.available() || !cumulusAvailable()) {
            return null;
        }
        try {
            Class<?> senderType = Class.forName(FORM_SENDER);
            Class<?> type = Class.forName(BEDROCK_BRIDGE);
            current = (DialogBridge) type
                .getConstructor(Plugin.class, senderType, DialogBridge.class)
                .newInstance(plugin, bedrock, java);
            bedrockBridge = current;
        } catch (Throwable ignored) {
            return null;
        }
        return current;
    }

    private static boolean cumulusAvailable() {
        try {
            Class.forName(CUMULUS_PROBE);
            return true;
        } catch (Throwable ignored) {
            return false;
        }
    }
}
