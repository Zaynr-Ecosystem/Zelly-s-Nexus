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

import dev.zellys.nexus.common.translation.TranslationKey;
import dev.zellys.nexus.text.ConsoleLog;
import dev.zellys.nexus.ZellysNexus;
import dev.zellys.nexus.dialog.impl.ClientModDialogBridge;
import dev.zellys.nexus.dialog.impl.PaperDialogBridge;
import dev.zellys.nexus.integration.ClientModBridge;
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
        dev.zellys.nexus.integration.MenuOrigins.setTtlSeconds(rootInt(plugin, "menus.origin-ttl-seconds", 10));
        dev.zellys.nexus.integration.MenuOrigins.touch(player.getUniqueId());
        if (testBridge != null) {
            return testBridge;
        }
        if (plugin.config() == null || !plugin.config().dialogs()) {
            return null;
        }
        DialogBridge java = javaBridge(plugin);
        if (ClientModBridge.prefersModMenus(player)) {
            return new PiiScreeningBridge(plugin, new ClientModDialogBridge(plugin, java));
        }
        BedrockPlatform bedrock = platform(plugin);
        DialogBridge forms = bedrockBridge(plugin, java, bedrock);
        DialogBridge chosen = select(player, java, bedrock, forms, plugin.config().bedrockForms());
        if (chosen == java && LegacyClients.belowDialogs(plugin, player)) {
            return null;
        }
        return chosen == null ? null : new PiiScreeningBridge(plugin, chosen);
    }

    /** The renderer behind the personal data screen. */
    public static @Nullable DialogBridge unwrap(@Nullable DialogBridge bridge) {
        return bridge instanceof PiiScreeningBridge screening ? screening.delegate() : bridge;
    }

    public static boolean probeBedrockBridge(@NotNull ZellysNexus plugin) {
        BedrockPlatform bedrock = platform(plugin);
        if (!bedrock.available()) {
            return false;
        }
        DialogBridge java = javaBridge(plugin);
        if (java == null) {
            return false;
        }
        DialogBridge forms = bedrockBridge(plugin, java, bedrock);
        if (forms != null) {
            ConsoleLog.info(plugin, TranslationKey.CONSOLE_BEDROCK_BRIDGE_RESOLVED, forms.getClass().getSimpleName());
            return true;
        }
        ConsoleLog.warning(plugin, TranslationKey.CONSOLE_BEDROCK_BRIDGE_MISSING);
        return false;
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
                ConsoleLog.warning(plugin, TranslationKey.CONSOLE_DIALOG_API_MISSING);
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

    /** Root config value; plugin test doubles without a data folder fall back to the default. */
    static int rootInt(ZellysNexus plugin, String key, int def) {
        try {
            return plugin.getConfig().getInt(key, def);
        } catch (RuntimeException e) {
            return def;
        }
    }
}
