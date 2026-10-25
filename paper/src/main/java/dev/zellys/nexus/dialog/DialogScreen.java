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
package dev.zellys.nexus.dialog;

import dev.zellys.nexus.common.dialog.DialogPalette;
import dev.zellys.nexus.common.translation.TranslationKey;
import dev.zellys.nexus.common.translation.Translator;
import io.papermc.paper.dialog.DialogResponseView;
import io.papermc.paper.registry.data.dialog.body.DialogBody;
import io.papermc.paper.registry.data.dialog.input.DialogInput;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.JoinConfiguration;
import net.kyori.adventure.text.format.TextColor;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.Nullable;

public final class DialogScreen {
    private final Translator translator;
    private final Component title;
    private final List<DialogBody> bodies = new ArrayList<>();
    private final List<DialogInput> inputs = new ArrayList<>();
    private final List<PaperDialogs.Button> buttons = new ArrayList<>();
    private int columns = 3;
    private boolean canCloseWithEscape = true;
    private PaperDialogs.Button exitButton;

    private DialogScreen(Translator translator, Component title) {
        this.translator = translator;
        this.title = title;
    }

    public static DialogScreen create(Translator translator, TranslationKey titleKey, Object... args) {
        return new DialogScreen(translator, Component.text(translator.get(titleKey, args), TextColor.color(DialogPalette.PASTEL_BLUE)));
    }

    public static DialogScreen create(Translator translator, Component title) {
        return new DialogScreen(translator, title);
    }

    public DialogScreen header(TranslationKey key, Object... args) {
        bodies.add(DialogBody.plainMessage(Component.text(translator.get(key, args), TextColor.color(DialogPalette.TEXT_WHITE))));
        return this;
    }

    public DialogScreen header(Component component) {
        bodies.add(DialogBody.plainMessage(component));
        return this;
    }

    public DialogScreen hint(TranslationKey key, Object... args) {
        bodies.add(DialogBody.plainMessage(Component.text(translator.get(key, args), TextColor.color(DialogPalette.HINT_GRAY))));
        return this;
    }

    public DialogScreen body(DialogBody body) {
        bodies.add(body);
        return this;
    }

    public DialogScreen columns(int columns) {
        this.columns = columns;
        return this;
    }

    public DialogScreen canCloseWithEscape(boolean canClose) {
        this.canCloseWithEscape = canClose;
        return this;
    }

    public DialogScreen input(DialogInput input) {
        inputs.add(input);
        return this;
    }

    public DialogScreen button(PaperDialogs.Button button) {
        buttons.add(button);
        return this;
    }

    public DialogScreen button(TranslationKey labelKey, int accentColor, @Nullable TranslationKey tipKey, Consumer<DialogResponseView> action) {
        Component label = Component.text(translator.get(labelKey), TextColor.color(DialogPalette.TEXT_WHITE));
        Component tip = tipKey != null ? tooltip(translator, tipKey, accentColor) : null;
        buttons.add(new PaperDialogs.Button(label, tip, action));
        return this;
    }

    public DialogScreen back(@Nullable Runnable back) {
        this.exitButton = DialogNav.exit(translator, back, null);
        return this;
    }

    public DialogScreen back(@Nullable Runnable back, @Nullable TranslationKey returnTo) {
        this.exitButton = DialogNav.exit(translator, back, returnTo);
        return this;
    }

    public DialogScreen exit(PaperDialogs.Button exit) {
        this.exitButton = exit;
        return this;
    }

    public void open(Player player) {
        PaperDialogs.open(player, title, bodies, inputs, buttons, exitButton, columns, canCloseWithEscape);
    }

    public static Component tooltip(Translator translator, TranslationKey tipKey, int accentColor, Object... args) {
        return Component.join(
                JoinConfiguration.newlines(),
                Component.text(translator.get(tipKey, args), TextColor.color(accentColor)),
                Component.text(translator.get(TranslationKey.DIALOG_CLICK_TO_OPEN), TextColor.color(DialogPalette.HINT_GRAY))
        );
    }
}
