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
import dev.zellys.nexus.common.translation.TranslationKey;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Function;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

public final class ConfigValueDialog {

    private ConfigValueDialog() {}

    public static void openText(
        @NotNull ZellysNexus plugin,
        @NotNull Player player,
        @NotNull String configKey,
        @NotNull String hintLabel,
        @NotNull String currentValue,
        @NotNull Function<String, String> validator,
        @NotNull Consumer<String> onValid,
        @NotNull Runnable onCancel
    ) {
        openText(plugin, player, configKey, hintLabel, currentValue, validator, onValid, onCancel, null);
    }

    private static void openText(
        @NotNull ZellysNexus plugin,
        @NotNull Player player,
        @NotNull String configKey,
        @NotNull String hintLabel,
        @NotNull String currentValue,
        @NotNull Function<String, String> validator,
        @NotNull Consumer<String> onValid,
        @NotNull Runnable onCancel,
        @Nullable String errorLine
    ) {
        DialogBridge bridge = DialogBridgeFactory.getBridge(plugin, player);
        if (bridge == null) {
            onCancel.run();
            return;
        }
        show(plugin, player, bridge, configKey, hintLabel, currentValue, onCancel, errorLine, raw -> {
            String trimmed = raw.trim();
            String err = validator.apply(trimmed);
            if (err == null) {
                onValid.accept(trimmed);
            } else {
                openText(plugin, player, configKey, hintLabel, currentValue, validator, onValid, onCancel, err);
            }
        });
    }

    public static void openInt(
        @NotNull ZellysNexus plugin,
        @NotNull Player player,
        @NotNull String configKey,
        @NotNull String hintLabel,
        int currentValue,
        int min,
        int max,
        @NotNull Consumer<Integer> onValid,
        @NotNull Runnable onCancel
    ) {
        openInt(plugin, player, configKey, hintLabel, currentValue, min, max, onValid, onCancel, null);
    }

    private static void openInt(
        @NotNull ZellysNexus plugin,
        @NotNull Player player,
        @NotNull String configKey,
        @NotNull String hintLabel,
        int currentValue,
        int min,
        int max,
        @NotNull Consumer<Integer> onValid,
        @NotNull Runnable onCancel,
        @Nullable String errorLine
    ) {
        DialogBridge bridge = DialogBridgeFactory.getBridge(plugin, player);
        if (bridge == null) {
            onCancel.run();
            return;
        }
        show(plugin, player, bridge, configKey, hintLabel, String.valueOf(currentValue), onCancel, errorLine, raw -> {
            try {
                int val = Integer.parseInt(raw.trim());
                if (min != max && (val < min || val > max)) {
                    openInt(plugin, player, configKey, hintLabel, currentValue, min, max, onValid, onCancel, "Value must be between " + min + " and " + max);
                    return;
                }
                onValid.accept(val);
            } catch (NumberFormatException e) {
                openInt(plugin, player, configKey, hintLabel, currentValue, min, max, onValid, onCancel, "Invalid number: " + raw);
            }
        });
    }

    public static void openDouble(
        @NotNull ZellysNexus plugin,
        @NotNull Player player,
        @NotNull String configKey,
        @NotNull String hintLabel,
        double currentValue,
        double min,
        double max,
        @NotNull Consumer<Double> onValid,
        @NotNull Runnable onCancel
    ) {
        openDouble(plugin, player, configKey, hintLabel, currentValue, min, max, onValid, onCancel, null);
    }

    private static void openDouble(
        @NotNull ZellysNexus plugin,
        @NotNull Player player,
        @NotNull String configKey,
        @NotNull String hintLabel,
        double currentValue,
        double min,
        double max,
        @NotNull Consumer<Double> onValid,
        @NotNull Runnable onCancel,
        @Nullable String errorLine
    ) {
        DialogBridge bridge = DialogBridgeFactory.getBridge(plugin, player);
        if (bridge == null) {
            onCancel.run();
            return;
        }
        show(plugin, player, bridge, configKey, hintLabel, String.valueOf(currentValue), onCancel, errorLine, raw -> {
            try {
                double val = Double.parseDouble(raw.trim());
                if (min != max && (val < min || val > max)) {
                    openDouble(plugin, player, configKey, hintLabel, currentValue, min, max, onValid, onCancel, "Value must be between " + min + " and " + max);
                    return;
                }
                onValid.accept(val);
            } catch (NumberFormatException e) {
                openDouble(plugin, player, configKey, hintLabel, currentValue, min, max, onValid, onCancel, "Invalid decimal: " + raw);
            }
        });
    }

    public static void openChoice(
        @NotNull ZellysNexus plugin,
        @NotNull Player player,
        @NotNull String configKey,
        @NotNull String hintLabel,
        @NotNull String currentValue,
        @NotNull List<String> choices,
        @NotNull Consumer<String> onValid,
        @NotNull Runnable onCancel
    ) {
        openText(plugin, player, configKey, hintLabel + " (" + String.join(", ", choices) + ")", currentValue,
            input -> {
                for (String c : choices) {
                    if (c.equalsIgnoreCase(input)) {
                        return null;
                    }
                }
                return "Valid options: " + String.join(", ", choices);
            },
            onValid, onCancel);
    }

    private static void show(
        @NotNull ZellysNexus plugin,
        @NotNull Player player,
        @NotNull DialogBridge bridge,
        @NotNull String configKey,
        @NotNull String hintLabel,
        @NotNull String currentValue,
        @NotNull Runnable onCancel,
        @Nullable String errorLine,
        @NotNull Consumer<String> onRawSubmit
    ) {
        Component title = Component.text(hintLabel, NexusDialogStyles.PASTEL_GOLD, TextDecoration.BOLD);

        List<DialogBodyEntry> body = new ArrayList<>();
        body.add(DialogBodyEntry.text(Component.text(hintLabel, NexusDialogStyles.SOFT_GRAY)));
        body.add(DialogBodyEntry.text(Component.text("Current: " + currentValue, NexusDialogStyles.SOFT_GRAY)));
        if (errorLine != null) {
            body.add(DialogBodyEntry.text(Component.text(errorLine, NexusDialogStyles.PASTEL_CORAL)));
        }

        DialogTextField field = DialogTextField.of(
            sanitizeInputKey(configKey),
            Component.text(hintLabel, NamedTextColor.WHITE),
            currentValue,
            NexusDialogStyles.stripColor(plugin.translator().get(TranslationKey.DIALOG_SAVE))
        );

        DialogButton back = new DialogButton("cancel",
            Component.text(NexusDialogStyles.stripColor(plugin.translator().get(TranslationKey.DIALOG_BACK)), NexusDialogStyles.SOFT_GRAY),
            Component.empty(),
            p -> onCancel.run());

        bridge.showValueInput(player, title, body, field, onRawSubmit, back);
    }

    private static String sanitizeInputKey(String configKey) {
        return configKey.replaceAll("[^a-zA-Z0-9_]", "_");
    }
}
