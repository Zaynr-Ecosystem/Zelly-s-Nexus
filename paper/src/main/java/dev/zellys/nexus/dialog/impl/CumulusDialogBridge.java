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
package dev.zellys.nexus.dialog.impl;

import dev.zellys.nexus.dialog.AuthFormBridge;
import dev.zellys.nexus.dialog.DialogBodyEntry;
import dev.zellys.nexus.dialog.DialogBridge;
import dev.zellys.nexus.dialog.DialogButton;
import dev.zellys.nexus.dialog.DialogFormField;
import dev.zellys.nexus.dialog.DialogFormValues;
import dev.zellys.nexus.dialog.DialogTextField;
import dev.zellys.nexus.platform.BedrockFormSender;
import dev.zellys.nexus.thread.ThreadRouter;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.plugin.Plugin;
import org.geysermc.cumulus.form.CustomForm;
import org.geysermc.cumulus.form.Form;
import org.geysermc.cumulus.form.ModalForm;
import org.geysermc.cumulus.form.SimpleForm;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

public final class CumulusDialogBridge implements DialogBridge, AuthFormBridge {
    private static final String ACTION_LABEL = "option";

    private final Plugin plugin;
    private final BedrockFormSender sender;
    private final DialogBridge fallback;

    public CumulusDialogBridge(
        @NotNull Plugin plugin,
        @NotNull BedrockFormSender sender,
        @NotNull DialogBridge fallback
    ) {
        this.plugin = plugin;
        this.sender = sender;
        this.fallback = fallback;
    }

    @Override
    public void closeDialog(@NotNull Player player) {
        boolean closed;
        try {
            closed = sender.closeForm(player);
        } catch (Throwable ignored) {
            closed = false;
        }
        if (!closed) {
            fallback.closeDialog(player);
        }
    }

    @Override
    public boolean showAuth(
        @NotNull Player player,
        @NotNull Component title,
        @NotNull List<Component> body,
        @NotNull List<DialogTextField> fields,
        @NotNull Consumer<List<String>> onSubmit
    ) {
        CustomForm form;
        try {
            CustomForm.Builder builder = CustomForm.builder()
                .title(plain(title));
            for (Component line : body) {
                builder.label(plain(line));
            }
            for (DialogTextField field : fields) {
                builder.input(fieldText(field), "", field.initialValue());
            }
            form = builder.validResultHandler(response -> {
                List<String> values = new ArrayList<>(fields.size());
                for (int index = 0; index < fields.size(); index++) {
                    String value;
                    try {
                        value = response.asInput();
                    } catch (RuntimeException ignored) {
                        value = "";
                    }
                    values.add(value != null ? value : "");
                }
                ThreadRouter.owner(plugin, player, () -> onSubmit.accept(values));
            }).build();
        } catch (Throwable ignored) {
            return false;
        }
        return send(player, form);
    }

    @Override
    public void showNotice(
        @NotNull Player player,
        @NotNull Component title,
        @NotNull List<Component> body,
        @Nullable DialogButton ok
    ) {
        if (ok == null) {
            fallback.showNotice(player, title, body, null);
            return;
        }
        SimpleForm form;
        try {
            form = SimpleForm.builder()
                .title(plain(title))
                .content(textBody(body))
                .button(buttonText(ok, ok.id()))
                .validResultHandler(response -> run(player, ok))
                .build();
        } catch (Throwable ignored) {
            fallback.showNotice(player, title, body, ok);
            return;
        }
        if (!send(player, form)) {
            fallback.showNotice(player, title, body, ok);
        }
    }

    @Override
    public void showConfirmation(
        @NotNull Player player,
        @NotNull Component title,
        @NotNull List<Component> body,
        @NotNull DialogButton yes,
        @NotNull DialogButton no
    ) {
        ModalForm form;
        try {
            form = ModalForm.builder()
                .title(plain(title))
                .content(textBody(body))
                .button1(buttonText(yes, yes.id()))
                .button2(buttonText(no, no.id()))
                .validResultHandler(response -> run(player, response.clickedFirst() ? yes : no))
                .build();
        } catch (Throwable ignored) {
            fallback.showConfirmation(player, title, body, yes, no);
            return;
        }
        if (!send(player, form)) {
            fallback.showConfirmation(player, title, body, yes, no);
        }
    }

    @Override
    public void showMultiAction(
        @NotNull Player player,
        @NotNull Component title,
        @NotNull List<Component> body,
        @NotNull List<DialogButton> actions
    ) {
        List<DialogButton> visible = filterDisplayButtons(actions);
        if (visible.isEmpty()) {
            fallback.showMultiAction(player, title, body, actions);
            return;
        }
        SimpleForm form;
        try {
            SimpleForm.Builder builder = SimpleForm.builder()
                .title(plain(title))
                .content(textBody(body));
            for (DialogButton action : visible) {
                builder.button(buttonText(action, action.id()));
            }
            form = builder.validResultHandler(response -> {
                int index = response.clickedButtonId();
                if (index >= 0 && index < visible.size()) {
                    run(player, visible.get(index));
                }
            }).build();
        } catch (Throwable ignored) {
            fallback.showMultiAction(player, title, body, actions);
            return;
        }
        if (!send(player, form)) {
            fallback.showMultiAction(player, title, body, actions);
        }
    }

    @Override
    public void showMultiAction(
        @NotNull Player player,
        @NotNull Component title,
        @NotNull List<DialogBodyEntry> body,
        @NotNull List<DialogButton> actions,
        @Nullable DialogButton exit,
        int columns
    ) {
        List<DialogButton> buttons = new ArrayList<>(filterDisplayButtons(actions));
        if (exit != null) {
            buttons.add(exit);
        }
        if (buttons.isEmpty()) {
            fallback.showMultiAction(player, title, body, actions, exit, columns);
            return;
        }
        SimpleForm form;
        try {
            SimpleForm.Builder builder = SimpleForm.builder()
                .title(plain(title))
                .content(entryBody(body));
            for (DialogButton button : buttons) {
                builder.button(buttonText(button, button.id()));
            }
            form = builder.validResultHandler(response -> {
                int index = response.clickedButtonId();
                if (index >= 0 && index < buttons.size()) {
                    run(player, buttons.get(index));
                }
            }).build();
        } catch (Throwable ignored) {
            fallback.showMultiAction(player, title, body, actions, exit, columns);
            return;
        }
        if (!send(player, form)) {
            fallback.showMultiAction(player, title, body, actions, exit, columns);
        }
    }

    public static List<DialogButton> filterDisplayButtons(@NotNull List<DialogButton> buttons) {
        List<DialogButton> filtered = new ArrayList<>(buttons.size());
        for (DialogButton button : buttons) {
            if (button != null && !button.id().startsWith("spacer_")) {
                filtered.add(button);
            }
        }
        return filtered;
    }

    @Override
    public void showValueInput(
        @NotNull Player player,
        @NotNull Component title,
        @NotNull List<DialogBodyEntry> body,
        @NotNull DialogTextField field,
        @NotNull Consumer<String> onSubmit,
        @Nullable DialogButton back
    ) {
        CustomForm form;
        try {
            CustomForm.Builder builder = CustomForm.builder()
                .title(plain(title));
            for (String line : entryTexts(body)) {
                builder.label(line);
            }
            // Bedrock forms have one-line inputs: new lines travel as a literal \n, which the editor accepts.
            builder.input(fieldText(field), "", field.lines() > 1
                    ? field.initialValue().replace("\n", "\\n") : field.initialValue());
            if (back != null) {
                builder.toggle(buttonText(back, back.id()), false);
            }
            form = builder.validResultHandler(response -> {
                String value = response.asInput();
                if (back != null && response.asToggle()) {
                    run(player, back);
                    return;
                }
                String entered = value != null ? value : "";
                ThreadRouter.owner(plugin, player, () -> onSubmit.accept(entered));
            }).build();
        } catch (Throwable ignored) {
            fallback.showValueInput(player, title, body, field, onSubmit, back);
            return;
        }
        if (!send(player, form)) {
            fallback.showValueInput(player, title, body, field, onSubmit, back);
        }
    }

    @Override
    public void showSearchDialog(
        @NotNull Player player,
        @NotNull Component title,
        @NotNull List<DialogBodyEntry> body,
        @NotNull DialogTextField field,
        @NotNull List<DialogButton> actions,
        @Nullable DialogButton exit,
        int columns,
        @NotNull Consumer<String> onSearch
    ) {
        List<DialogButton> visible = filterDisplayButtons(actions);
        CustomForm form;
        try {
            CustomForm.Builder builder = CustomForm.builder()
                .title(plain(title));
            for (String line : entryTexts(body)) {
                builder.label(line);
            }
            builder.input(fieldText(field), "", field.initialValue());

            List<String> options = new ArrayList<>();
            options.add(confirmText(field));
            for (DialogButton action : visible) {
                options.add(buttonText(action, action.id()));
            }
            builder.dropdown(fieldText(field), options);

            if (exit != null) {
                builder.toggle(buttonText(exit, exit.id()), false);
            }
            form = builder.validResultHandler(response -> {
                String value = response.asInput();
                int choice = response.asDropdown();
                boolean goBack = exit != null && response.asToggle();
                if (goBack) {
                    run(player, exit);
                    return;
                }
                if (choice <= 0) {
                    String term = value != null ? value : "";
                    ThreadRouter.owner(plugin, player, () -> onSearch.accept(term));
                    return;
                }
                int index = choice - 1;
                if (index < visible.size()) {
                    run(player, visible.get(index));
                }
            }).build();
        } catch (Throwable ignored) {
            fallback.showSearchDialog(player, title, body, field, actions, exit, columns, onSearch);
            return;
        }
        if (!send(player, form)) {
            fallback.showSearchDialog(player, title, body, field, actions, exit, columns, onSearch);
        }
    }

    @Override
    public void showForm(
        @NotNull Player player,
        @NotNull Component title,
        @NotNull List<DialogBodyEntry> body,
        @NotNull List<DialogFormField> fields,
        @NotNull Component submitLabel,
        @NotNull Consumer<DialogFormValues> onSubmit,
        @Nullable DialogButton back
    ) {
        CustomForm form;
        try {
            CustomForm.Builder builder = CustomForm.builder().title(plain(title));
            for (String line : entryTexts(body)) {
                builder.label(line);
            }
            for (DialogFormField field : fields) {
                String label = plain(field.label());
                switch (field) {
                    case DialogFormField.Text text -> builder.input(label, "", text.initial());
                    case DialogFormField.Toggle toggle -> builder.toggle(label, toggle.initial());
                    case DialogFormField.Slider slider -> builder.slider(label, slider.min(), slider.max(), slider.step(), slider.initial());
                    case DialogFormField.Dropdown dropdown -> builder.dropdown(label,
                        dropdown.options().stream().map(option -> plain(option.label())).toList(),
                        dropdown.initialIndex());
                }
            }
            if (back != null) {
                builder.toggle(buttonText(back, back.id()), false);
            }
            form = builder.validResultHandler(response -> {
                DialogFormValues values = DialogFormValues.fromCumulus(fields, response);
                if (back != null && response.asToggle()) {
                    run(player, back);
                    return;
                }
                ThreadRouter.owner(plugin, player, () -> onSubmit.accept(values));
            }).build();
        } catch (Throwable ignored) {
            fallback.showForm(player, title, body, fields, submitLabel, onSubmit, back);
            return;
        }
        if (!send(player, form)) {
            fallback.showForm(player, title, body, fields, submitLabel, onSubmit, back);
        }
    }

    private boolean send(@NotNull Player player, @NotNull Form form) {
        try {
            return sender.sendForm(player, form);
        } catch (Throwable ignored) {
            return false;
        }
    }

    private void run(@NotNull Player player, @Nullable DialogButton button) {
        if (button == null || button.onClick() == null) {
            return;
        }
        DialogButton.DialogClickHandler handler = button.onClick();
        ThreadRouter.owner(plugin, player, () -> handler.handle(player));
    }

    private static @NotNull String textBody(@NotNull List<Component> body) {
        List<String> lines = new ArrayList<>(body.size());
        for (Component line : body) {
            lines.add(plain(line));
        }
        return String.join("\n", lines);
    }

    private static @NotNull String entryBody(@NotNull List<DialogBodyEntry> body) {
        return String.join("\n", entryTexts(body));
    }

    private static @NotNull List<String> entryTexts(@NotNull List<DialogBodyEntry> body) {
        List<String> lines = new ArrayList<>(body.size());
        for (DialogBodyEntry entry : body) {
            if (entry.icon() == null && entry.item() != null) {
                lines.add(itemText(entry.item()));
            } else if (entry.text() != null) {
                lines.add(plain(entry.text()));
            }
        }
        return lines;
    }

    private static @NotNull String itemText(@NotNull ItemStack item) {
        if (item.hasItemMeta()) {
            ItemMeta meta = item.getItemMeta();
            if (meta != null && meta.hasDisplayName()) {
                return plain(meta.displayName());
            }
        }
        return item.getType().name();
    }

    private static @NotNull String fieldText(@NotNull DialogTextField field) {
        String label = plain(field.label()).trim();
        return label.isEmpty() ? field.key() : label;
    }

    private static @NotNull String confirmText(@NotNull DialogTextField field) {
        String label = field.confirmLabel().trim();
        return label.isEmpty() ? field.key() : label;
    }

    private static @NotNull String buttonText(@NotNull DialogButton button, @NotNull String fallback) {
        String label = plain(button.label()).trim();
        if (!label.isEmpty()) {
            return label;
        }
        String id = button.id().trim();
        return id.isEmpty() ? fallback : id;
    }

    private static @NotNull String plain(@Nullable Component component) {
        return component == null ? "" : PlainTextComponentSerializer.plainText().serialize(component);
    }
}
