/*
 * Copyright (c) 2026 Zar
 *
 * This file is part of Zelly's Nexus <https://github.com/Zaynr-Ecosystem/Zelly-s-Nexus>.
 *
 * Zelly's Nexus is licensed under the PolyForm Noncommercial License 1.0.0,
 * plus this project's additional terms. Both are included in full in the
 * LICENSE file at the root of this repository.
 */
package dev.zellys.nexus.dialog.impl;

import dev.zellys.nexus.ZellysNexus;
import dev.zellys.nexus.dialog.DialogBodyEntry;
import dev.zellys.nexus.dialog.DialogBridge;
import dev.zellys.nexus.dialog.DialogButton;
import dev.zellys.nexus.dialog.DialogTextField;
import dev.zellys.nexus.dialog.PaperDialogs;
import dev.zellys.nexus.thread.ThreadRouter;
import io.papermc.paper.dialog.Dialog;
import io.papermc.paper.registry.data.dialog.ActionButton;
import io.papermc.paper.registry.data.dialog.DialogBase;
import io.papermc.paper.registry.data.dialog.action.DialogAction;
import io.papermc.paper.registry.data.dialog.body.DialogBody;
import io.papermc.paper.registry.data.dialog.input.DialogInput;
import io.papermc.paper.registry.data.dialog.input.TextDialogInput;
import io.papermc.paper.registry.data.dialog.type.DialogType;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.event.ClickCallback;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextColor;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

public final class PaperDialogBridge implements DialogBridge {
    private static final ClickCallback.Options CLICK_OPTIONS =
        ClickCallback.Options.builder().uses(1).build();

    private static volatile boolean closeDialogChecked = false;
    private static volatile @Nullable Method closeDialogMethod = null;
    private final ZellysNexus plugin;

    public PaperDialogBridge(ZellysNexus plugin) {
        this.plugin = plugin;
    }

    @Override
    public void closeDialog(@NotNull Player player) {
        closeDialogOrInventory(player);
    }

    private static void closeDialogOrInventory(@NotNull Player player) {
        if (!closeDialogChecked) {
            try {
                closeDialogMethod = player.getClass().getMethod("closeDialog");
            } catch (NoSuchMethodException e) {
                closeDialogMethod = null;
            }
            closeDialogChecked = true;
        }
        Method method = closeDialogMethod;
        if (method != null) {
            try {
                method.invoke(player);
                return;
            } catch (ReflectiveOperationException ignored) {}
        }
        player.closeInventory();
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
                .body(body.stream().map(DialogBody::plainMessage).toList())
                .pause(false)
                .afterAction(DialogBase.DialogAfterAction.NONE)
                .build()
            )
            .type(ok != null
                ? DialogType.notice(toActionButton(ok))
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
        Dialog dialog = Dialog.create(builder -> builder.empty()
            .base(DialogBase.builder(title)
                .body(body.stream().map(DialogBody::plainMessage).toList())
                .pause(false)
                .afterAction(DialogBase.DialogAfterAction.NONE)
                .build()
            )
            .type(DialogType.confirmation(toActionButton(yes), toActionButton(no)))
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
        List<ActionButton> buttons = actions.stream().map(this::toActionButton).toList();
        Dialog dialog = Dialog.create(builder -> builder.empty()
            .base(DialogBase.builder(title)
                .body(body.stream().map(DialogBody::plainMessage).toList())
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
        List<ActionButton> buttons = actions.stream().map(this::toActionButton).toList();
        ActionButton exitBtn = exit != null ? toActionButton(exit) : null;
        List<DialogBody> bodies = toDialogBodies(body);

        Dialog dialog = Dialog.create(builder -> builder.empty()
            .base(DialogBase.builder(title)
                .body(bodies)
                .pause(false)
                .afterAction(DialogBase.DialogAfterAction.NONE)
                .build()
            )
            .type(DialogType.multiAction(buttons, exitBtn, Math.max(1, columns)))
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
        List<DialogBody> bodies = toDialogBodies(body);
        ActionButton backBtn = back != null ? toActionButton(back) : null;

        TextDialogInput textInput = DialogInput.text(
            field.key(),
            field.width() > 0 ? field.width() : DialogTextField.DEFAULT_WIDTH,
            field.label(),
            true,
            field.initialValue(),
            field.maxLength() > 0 ? field.maxLength() : 32,
            null
        );

        ActionButton submitBtn = ActionButton.builder(Component.text(field.confirmLabel()))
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
        List<DialogBody> bodies = toDialogBodies(body);
        List<ActionButton> buttons = new ArrayList<>(actions.stream().map(this::toActionButton).toList());
        ActionButton exitBtn = exit != null ? toActionButton(exit) : null;

        TextDialogInput searchInput = DialogInput.text(field.key(), field.label()).width(field.width()).build();

        ActionButton searchSubmit = ActionButton.builder(Component.text(field.confirmLabel()))
            .action(DialogAction.customClick((responseView, audience) -> {
                String term = responseView.getText(field.key());
                if (term == null) {
                    term = "";
                }
                final String searchTerm = term;
                ThreadRouter.owner(plugin, player, () -> onSearch.accept(searchTerm));
            }, CLICK_OPTIONS))
            .build();

        buttons.add(0, searchSubmit);

        Dialog dialog = Dialog.create(builder -> builder.empty()
            .base(DialogBase.builder(title)
                .body(bodies)
                .inputs(List.of(searchInput))
                .pause(false)
                .afterAction(DialogBase.DialogAfterAction.NONE)
                .build()
            )
            .type(DialogType.multiAction(buttons, exitBtn, Math.max(1, columns)))
        );
        player.showDialog(dialog);
        PaperDialogs.noteDialogShown(player);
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

    private @NotNull ActionButton toActionButton(@NotNull DialogButton btn) {
        ActionButton.Builder builder = ActionButton.builder(whitenLabel(btn.label()));
        if (btn.tooltip() != null) {
            builder.tooltip(btn.tooltip());
        }
        if (btn.onClick() != null) {
            DialogButton.DialogClickHandler clickHandler = btn.onClick();
            builder.action(DialogAction.customClick((responseView, audience) -> {
                if (audience instanceof Player p) {
                    Bukkit.getRegionScheduler().execute(plugin, p.getLocation(), () -> {
                        clickHandler.handle(p);
                    });
                }
            }, CLICK_OPTIONS));
        }
        return builder.build();
    }

    private static @NotNull List<DialogBody> toDialogBodies(@NotNull List<DialogBodyEntry> entries) {
        List<DialogBody> bodies = new ArrayList<>();
        for (DialogBodyEntry entry : entries) {
            if (entry.item() != null) {
                bodies.add(DialogBody.item(entry.item()).build());
            } else if (entry.text() != null) {
                bodies.add(DialogBody.plainMessage(entry.text()));
            }
        }
        return bodies;
    }
}
