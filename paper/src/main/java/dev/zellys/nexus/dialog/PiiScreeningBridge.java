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

import dev.zellys.nexus.ZellysNexus;
import dev.zellys.nexus.privacy.PiiScreen;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Consumer;
import net.kyori.adventure.text.Component;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * Wraps the real dialog renderer (vanilla, Bedrock forms or the client mod) so every free-text box passes the
 * personal data filter and shows the warning line, whatever screen it belongs to. Secrets and admin settings are
 * exempt by field key; search boxes are not stored, so they are not screened either.
 */
public final class PiiScreeningBridge implements DialogBridge {
    /** Fields that hold passwords, codes, names of players, colours, dates, links and server texts set by staff. */
    static final Set<String> EXEMPT_KEYS = Set.of("code", "totp", "pin", "password", "repeat", "new", "confirm", "player",
            "value", "hex", "config_search", "delivery_number", "screen_text", "screen_link", "screen_date", "motd_line");

    private final ZellysNexus plugin;
    private final DialogBridge delegate;

    public PiiScreeningBridge(@NotNull ZellysNexus plugin, @NotNull DialogBridge delegate) {
        this.plugin = plugin;
        this.delegate = delegate;
    }

    public @NotNull DialogBridge delegate() {
        return delegate;
    }

    static boolean screened(String key, boolean locked) {
        return !locked && !EXEMPT_KEYS.contains(key);
    }

    private List<DialogBodyEntry> withWarning(List<DialogBodyEntry> body) {
        String line = PiiScreen.warningLine(plugin);
        if (line == null) {
            return body;
        }
        List<DialogBodyEntry> all = new ArrayList<>(body);
        all.add(DialogBodyEntry.text(Component.text(line, NexusDialogStyles.PASTEL_CORAL)));
        return all;
    }

    @Override
    public void closeDialog(@NotNull Player player) {
        delegate.closeDialog(player);
    }

    @Override
    public void showNotice(@NotNull Player player, @NotNull Component title, @NotNull List<Component> body, @Nullable DialogButton ok) {
        delegate.showNotice(player, title, body, ok);
    }

    @Override
    public void showConfirmation(@NotNull Player player, @NotNull Component title, @NotNull List<Component> body,
                                 @NotNull DialogButton yes, @NotNull DialogButton no) {
        delegate.showConfirmation(player, title, body, yes, no);
    }

    @Override
    public void showMultiAction(@NotNull Player player, @NotNull Component title, @NotNull List<Component> body,
                                @NotNull List<DialogButton> actions) {
        delegate.showMultiAction(player, title, body, actions);
    }

    @Override
    public void showMultiAction(@NotNull Player player, @NotNull Component title, @NotNull List<DialogBodyEntry> body,
                                @NotNull List<DialogButton> actions, @Nullable DialogButton exit, int columns) {
        delegate.showMultiAction(player, title, body, actions, exit, columns);
    }

    @Override
    public void showValueInput(@NotNull Player player, @NotNull Component title, @NotNull List<DialogBodyEntry> body,
                               @NotNull DialogTextField field, @NotNull Consumer<String> onSubmit, @Nullable DialogButton back) {
        if (!screened(field.key(), field.locked())) {
            delegate.showValueInput(player, title, body, field, onSubmit, back);
            return;
        }
        Consumer<String> screen = raw -> {
            PiiScreen.Outcome outcome = PiiScreen.screenText(plugin, player, raw);
            if (outcome.action() == PiiScreen.Action.BLOCKED) {
                DialogTextField empty = new DialogTextField(field.key(), field.label(), "", field.maxLength(), field.width(),
                        field.confirmLabel(), field.lines(), field.locked());
                showValueInput(player, title, body, empty, onSubmit, back);
            } else {
                onSubmit.accept(outcome.text());
            }
        };
        delegate.showValueInput(player, title, withWarning(body), field, screen, back);
    }

    @Override
    public void showSearchDialog(@NotNull Player player, @NotNull Component title, @NotNull List<DialogBodyEntry> body,
                                 @NotNull DialogTextField field, @NotNull List<DialogButton> actions, @Nullable DialogButton exit,
                                 int columns, @NotNull Consumer<String> onSearch) {
        delegate.showSearchDialog(player, title, body, field, actions, exit, columns, onSearch);
    }

    @Override
    public void showLiveSearch(@NotNull Player player, @NotNull Component title, @NotNull List<DialogBodyEntry> body,
                               @NotNull DialogTextField field, @NotNull List<DialogButton> actions, @NotNull List<LiveResult> results,
                               @NotNull LiveSearchOptions options, @Nullable DialogButton exit, int columns,
                               @NotNull Consumer<String> onSearch) {
        delegate.showLiveSearch(player, title, body, field, actions, results, options, exit, columns, onSearch);
    }

    @Override
    public void showForm(@NotNull Player player, @NotNull Component title, @NotNull List<DialogBodyEntry> body,
                         @NotNull List<DialogFormField> fields, @NotNull Component submitLabel,
                         @NotNull Consumer<DialogFormValues> onSubmit, @Nullable DialogButton back) {
        List<String> screenedKeys = new ArrayList<>();
        for (DialogFormField field : fields) {
            if (field instanceof DialogFormField.Text text && screened(text.key(), false)) {
                screenedKeys.add(text.key());
            }
        }
        if (screenedKeys.isEmpty()) {
            delegate.showForm(player, title, body, fields, submitLabel, onSubmit, back);
            return;
        }
        Consumer<DialogFormValues> screen = values -> {
            Map<String, Object> out = new LinkedHashMap<>(values.asMap());
            boolean blocked = false;
            for (String key : screenedKeys) {
                PiiScreen.Outcome outcome = PiiScreen.screenText(plugin, player, values.text(key));
                if (outcome.action() == PiiScreen.Action.BLOCKED) {
                    blocked = true;
                } else if (outcome.action() == PiiScreen.Action.MASKED) {
                    out.put(key, outcome.text());
                }
            }
            if (blocked) {
                showForm(player, title, body, fields, submitLabel, onSubmit, back);
            } else {
                onSubmit.accept(DialogFormValues.of(out));
            }
        };
        delegate.showForm(player, title, withWarning(body), fields, submitLabel, screen, back);
    }
}
