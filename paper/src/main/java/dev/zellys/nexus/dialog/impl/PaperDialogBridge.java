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

import dev.zellys.nexus.ZellysNexus;
import dev.zellys.nexus.dialog.DialogBodyEntry;
import dev.zellys.nexus.dialog.DialogBridge;
import dev.zellys.nexus.dialog.DialogButton;
import dev.zellys.nexus.dialog.DialogChrome;
import dev.zellys.nexus.dialog.DialogFormField;
import dev.zellys.nexus.dialog.DialogFormValues;
import dev.zellys.nexus.dialog.DialogSprites;
import dev.zellys.nexus.dialog.DialogTextField;
import dev.zellys.nexus.dialog.DialogWidth;
import dev.zellys.nexus.dialog.PaperDialogs;
import dev.zellys.nexus.thread.ThreadRouter;
import io.papermc.paper.dialog.Dialog;
import io.papermc.paper.registry.data.dialog.ActionButton;
import io.papermc.paper.registry.data.dialog.DialogBase;
import io.papermc.paper.registry.data.dialog.action.DialogAction;
import io.papermc.paper.registry.data.dialog.body.DialogBody;
import io.papermc.paper.registry.data.dialog.body.ItemDialogBody;
import io.papermc.paper.registry.data.dialog.input.DialogInput;
import io.papermc.paper.registry.data.dialog.input.SingleOptionDialogInput;
import io.papermc.paper.registry.data.dialog.input.TextDialogInput;
import io.papermc.paper.registry.data.dialog.type.DialogType;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.event.ClickCallback;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextColor;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

public final class PaperDialogBridge implements DialogBridge {
    private static final ClickCallback.Options CLICK_OPTIONS =
        ClickCallback.Options.builder().uses(ClickCallback.UNLIMITED_USES).build();

    private final ZellysNexus plugin;

    public PaperDialogBridge(ZellysNexus plugin) {
        this.plugin = plugin;
    }

    @Override
    public void closeDialog(@NotNull Player player) {
        player.closeDialog();
    }

    @Override
    public void showNotice(
        @NotNull Player player,
        @NotNull Component title,
        @NotNull List<Component> body,
        @Nullable DialogButton ok
    ) {
        Dialog dialog = Dialog.create(builder -> builder.empty()
            .base(DialogBase.builder(title)
                .body(plainBodies(body))
                .pause(false)
                .afterAction(DialogBase.DialogAfterAction.NONE)
                .build()
            )
            .type(ok != null
                ? DialogType.notice(sized(player, List.of(ok), 1).get(0))
                : DialogType.notice())
        );
        player.showDialog(dialog);
        PaperDialogs.noteDialogShown(player);
    }

    @Override
    public void showConfirmation(
        @NotNull Player player,
        @NotNull Component title,
        @NotNull List<Component> body,
        @NotNull DialogButton yes,
        @NotNull DialogButton no
    ) {
        List<ActionButton> pair = sized(player, List.of(yes, no), 2);
        Dialog dialog = Dialog.create(builder -> builder.empty()
            .base(DialogBase.builder(title)
                .body(plainBodies(body))
                .canCloseWithEscape(false)
                .pause(false)
                .afterAction(DialogBase.DialogAfterAction.NONE)
                .build()
            )
            .type(DialogType.confirmation(pair.get(0), pair.get(1)))
        );
        player.showDialog(dialog);
        PaperDialogs.noteDialogShown(player);
    }

    @Override
    public void showMultiAction(
        @NotNull Player player,
        @NotNull Component title,
        @NotNull List<Component> body,
        @NotNull List<DialogButton> actions
    ) {
        DialogChrome.VanillaLayout layout = DialogChrome.vanillaLayout(actions, null, 2);
        List<DialogButton> all = new ArrayList<>(layout.grid());
        if (layout.bottom() != null) {
            all.add(layout.bottom());
        }
        // DialogType.multiAction without a column count draws two columns.
        List<ActionButton> buttons = sized(player, all, 2);
        Dialog dialog = Dialog.create(builder -> builder.empty()
            .base(DialogBase.builder(title)
                .body(plainBodies(body))
                .pause(false)
                .afterAction(DialogBase.DialogAfterAction.NONE)
                .build()
            )
            .type(DialogType.multiAction(buttons).build())
        );
        player.showDialog(dialog);
        PaperDialogs.noteDialogShown(player);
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
        DialogChrome.VanillaLayout layout = DialogChrome.vanillaLayout(actions, exit, columns);
        List<ActionButton> grid = sized(player, layout.grid(), layout.columns());
        ActionButton bottom = layout.bottom() != null ? sized(player, List.of(layout.bottom()), 1).get(0) : null;
        // Paper rejects an empty button list (an empty player or item list): show the footer button as the content.
        boolean footerOnly = grid.isEmpty() && bottom != null;
        List<ActionButton> buttons = footerOnly ? List.of(bottom) : grid;
        ActionButton exitBtn = footerOnly ? null : bottom;
        List<DialogBody> bodies = toDialogBodies(body, DialogWidth.body(plugin));

        Dialog dialog = Dialog.create(builder -> builder.empty()
            .base(DialogBase.builder(title)
                .body(bodies)
                .pause(false)
                .afterAction(DialogBase.DialogAfterAction.NONE)
                .build()
            )
            .type(DialogType.multiAction(buttons, exitBtn, Math.max(1, layout.columns())))
        );
        player.showDialog(dialog);
        PaperDialogs.noteDialogShown(player);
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
        List<DialogBody> bodies = toDialogBodies(body, DialogWidth.body(plugin));
        ActionButton backBtn = back != null ? sized(player, List.of(back), 1).get(0) : null;

        TextDialogInput textInput = DialogInput.text(
            field.key(),
            field.width() > 0 ? field.width() : DialogTextField.DEFAULT_WIDTH,
            field.label(),
            true,
            field.initialValue(),
            field.maxLength() > 0 ? field.maxLength() : 32,
            field.lines() > 1 ? TextDialogInput.MultilineOptions.create(field.lines(), field.lines() * 10 + 8) : null
        );

        ActionButton submitBtn = ActionButton.builder(Component.text(field.confirmLabel()))
            .width(DialogWidth.single(Component.text(field.confirmLabel()), maxRow()))
            .action(DialogAction.customClick((responseView, audience) -> {
                String entered = responseView.getText(field.key());
                if (entered == null) {
                    entered = "";
                }
                final String value = entered;
                ThreadRouter.owner(plugin, player, () -> onSubmit.accept(value));
            }, CLICK_OPTIONS))
            .build();

        Dialog dialog = Dialog.create(builder -> builder.empty()
            .base(DialogBase.builder(title)
                .body(bodies)
                .inputs(List.of(textInput))
                .canCloseWithEscape(!field.locked())
                .pause(false)
                .afterAction(DialogBase.DialogAfterAction.NONE)
                .build()
            )
            .type(DialogType.multiAction(List.of(submitBtn), backBtn, 1))
        );
        player.showDialog(dialog);
        PaperDialogs.noteDialogShown(player);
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
        List<DialogBody> bodies = toDialogBodies(body, DialogWidth.body(plugin));
        DialogChrome.VanillaLayout layout = DialogChrome.vanillaLayout(actions, exit, columns,
            new DialogButton("search_submit", Component.text(field.confirmLabel()), null, null));
        List<ActionButton> buttons = new ArrayList<>(sized(player, layout.grid(), layout.columns()));
        ActionButton exitBtn = layout.bottom() != null ? sized(player, List.of(layout.bottom()), 1).get(0) : null;

        TextDialogInput searchInput = DialogInput.text(field.key(), field.label()).width(field.width())
            .initial(field.initialValue()).maxLength(field.maxLength()).build();

        ActionButton searchSubmit = ActionButton.builder(label(player, layout.grid().get(0)))
            .width(buttons.get(0).width())
            .action(DialogAction.customClick((responseView, audience) -> {
                String term = responseView.getText(field.key());
                if (term == null) {
                    term = "";
                }
                final String searchTerm = term;
                ThreadRouter.owner(plugin, player, () -> onSearch.accept(searchTerm));
            }, CLICK_OPTIONS))
            .build();

        buttons.set(0, searchSubmit);

        Dialog dialog = Dialog.create(builder -> builder.empty()
            .base(DialogBase.builder(title)
                .body(bodies)
                .inputs(List.of(searchInput))
                .pause(false)
                .afterAction(DialogBase.DialogAfterAction.NONE)
                .build()
            )
            .type(DialogType.multiAction(buttons, exitBtn, Math.max(1, layout.columns())))
        );
        player.showDialog(dialog);
        PaperDialogs.noteDialogShown(player);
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
        ActionButton submit = ActionButton.builder(whitenLabel(submitLabel))
            .width(DialogWidth.single(submitLabel, maxRow()))
            .action(DialogAction.customClick((responseView, audience) -> {
                DialogFormValues values = DialogFormValues.fromPaper(fields, responseView);
                ThreadRouter.owner(plugin, player, () -> onSubmit.accept(values));
            }, CLICK_OPTIONS))
            .build();
        Dialog dialog = Dialog.create(builder -> builder.empty()
            .base(DialogBase.builder(title)
                .body(toDialogBodies(body, DialogWidth.body(plugin)))
                .inputs(fields.stream().map(PaperDialogBridge::toInput).toList())
                .pause(false)
                .afterAction(DialogBase.DialogAfterAction.NONE)
                .build()
            )
            .type(DialogType.multiAction(List.of(submit), back != null ? sized(player, List.of(back), 1).get(0) : null, 1))
        );
        player.showDialog(dialog);
        PaperDialogs.noteDialogShown(player);
    }

    private static @NotNull DialogInput toInput(@NotNull DialogFormField field) {
        return switch (field) {
            case DialogFormField.Text text -> DialogInput.text(text.key(), text.label())
                .width(DialogTextField.DEFAULT_WIDTH)
                .initial(text.initial())
                .maxLength(text.maxLength())
                .build();
            case DialogFormField.Toggle toggle -> DialogInput.bool(toggle.key(), toggle.label())
                .initial(toggle.initial())
                .build();
            case DialogFormField.Slider slider -> DialogInput.numberRange(slider.key(), slider.label(), slider.min(), slider.max())
                .width(DialogTextField.DEFAULT_WIDTH)
                .step(slider.step())
                .initial(slider.initial())
                .build();
            case DialogFormField.Dropdown dropdown -> DialogInput.singleOption(dropdown.key(), dropdown.label(),
                    dropdown.options().stream()
                        .map(option -> SingleOptionDialogInput.OptionEntry.create(option.id(), option.label(), option.id().equals(dropdown.initialId())))
                        .toList())
                .width(DialogTextField.DEFAULT_WIDTH)
                .build();
        };
    }

    private static @NotNull Component whitenLabel(@NotNull Component label) {
        TextColor color = label.color();
        if (!label.children().isEmpty() || color == null) {
            return label;
        }
        int rgb = color.value();
        boolean muted = rgb == 0x666666 || rgb == dev.zellys.nexus.common.dialog.DialogPalette.TEXT_GRAY;
        return muted ? label : label.color(NamedTextColor.WHITE);
    }

    private int maxRow() {
        return DialogWidth.maxRow(plugin);
    }

    private @NotNull List<ActionButton> sized(@NotNull Player player, @NotNull List<DialogButton> buttons, int columns) {
        List<Component> labels = buttons.stream().map(btn -> label(player, btn)).toList();
        int extra = labels.stream().anyMatch(DialogSprites::decorated) ? DialogSprites.WIDTH : 0;
        int width = DialogWidth.uniform(labels, columns, maxRow(), DialogWidth.preferred(plugin), extra);
        List<ActionButton> out = new ArrayList<>(buttons.size());
        for (int i = 0; i < buttons.size(); i++) {
            out.add(toActionButton(buttons.get(i), labels.get(i), width));
        }
        return out;
    }

    private @NotNull Component label(@NotNull Player player, @NotNull DialogButton btn) {
        if (DialogChrome.isInactive(btn.id())) {
            return btn.label().color(NamedTextColor.DARK_GRAY);
        }
        return DialogSprites.decorate(plugin, player, btn, ClientModDialogBridge.iconFor(btn), whitenLabel(btn.label()));
    }

    private @NotNull ActionButton toActionButton(@NotNull DialogButton btn, @NotNull Component label, int width) {
        if (DialogChrome.isInactive(btn.id())) {
            // No action: the vanilla client draws the button inactive (grey).
            return ActionButton.builder(label).width(width).build();
        }
        ActionButton.Builder builder = ActionButton.builder(label).width(width);
        if (btn.tooltip() != null) {
            builder.tooltip(btn.tooltip());
        }
        if (btn.url() != null && !btn.url().isBlank()) {
            builder.action(DialogAction.staticAction(net.kyori.adventure.text.event.ClickEvent.openUrl(btn.url())));
            return builder.build();
        }
        if (btn.copyText() != null && !btn.copyText().isBlank()) {
            builder.action(DialogAction.staticAction(net.kyori.adventure.text.event.ClickEvent.copyToClipboard(btn.copyText())));
            return builder.build();
        }
        DialogButton.DialogClickHandler clickHandler = btn.onClick();
        builder.action(DialogAction.customClick((responseView, audience) -> {
            if (audience instanceof Player p) {
                if (clickHandler != null) {
                    ThreadRouter.owner(plugin, p, () -> clickHandler.handle(p));
                } else {
                    ThreadRouter.owner(plugin, p, p::closeDialog);
                }
            }
        }, CLICK_OPTIONS));
        return builder.build();
    }

    private @NotNull List<DialogBody> plainBodies(@NotNull List<Component> lines) {
        int width = DialogWidth.body(plugin);
        return lines.stream().<DialogBody>map(line -> DialogBody.plainMessage(line, width)).toList();
    }

    private static @NotNull List<DialogBody> toDialogBodies(@NotNull List<DialogBodyEntry> entries, int width) {
        List<DialogBody> bodies = new ArrayList<>();
        for (DialogBodyEntry entry : entries) {
            if (entry.icon() != null) {
                ItemDialogBody.Builder icon = DialogBody.item(ItemStack.of(entry.icon())).showTooltip(false);
                if (entry.text() != null) {
                    icon.description(DialogBody.plainMessage(entry.text(), width - 40));
                }
                bodies.add(icon.build());
            } else if (entry.item() != null) {
                bodies.add(DialogBody.item(entry.item()).build());
            } else if (entry.text() != null) {
                bodies.add(DialogBody.plainMessage(entry.text(), width));
            }
        }
        return bodies;
    }
}
