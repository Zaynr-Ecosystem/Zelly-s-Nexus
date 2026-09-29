/*
 * Copyright (c) 2026 Zar
 *
 * This file is part of Zelly's Nexus <https://github.com/VictorGugug/Zelly-s-Nexus>.
 *
 * Zelly's Nexus is licensed under the PolyForm Noncommercial License 1.0.0,
 * plus this project's additional terms. Both are included in full in the
 * LICENSE file at the root of this repository.
 */
package dev.zellys.nexus.dialog;

import dev.zellys.nexus.ZellysNexus;
import dev.zellys.nexus.common.dialog.DialogPalette;
import dev.zellys.nexus.common.translation.TranslationKey;
import dev.zellys.nexus.common.translation.Translator;
import dev.zellys.nexus.text.Messages;
import dev.zellys.nexus.thread.ThreadRouter;
import io.papermc.paper.dialog.Dialog;
import io.papermc.paper.dialog.DialogResponseView;
import io.papermc.paper.registry.data.dialog.ActionButton;
import io.papermc.paper.registry.data.dialog.DialogBase;
import io.papermc.paper.registry.data.dialog.action.DialogAction;
import io.papermc.paper.registry.data.dialog.action.DialogActionCallback;
import io.papermc.paper.registry.data.dialog.body.DialogBody;
import io.papermc.paper.registry.data.dialog.input.DialogInput;
import io.papermc.paper.registry.data.dialog.type.DialogType;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.IntConsumer;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.event.ClickCallback;
import net.kyori.adventure.text.format.TextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;

public final class PaperDialogs {
    public static final int PAGE_SIZE = 9;
    public static final int COLUMNS = 3;

    private static final ClickCallback.Options CALLBACK = ClickCallback.Options.builder()
            .uses(ClickCallback.UNLIMITED_USES)
            .lifetime(Duration.ofMinutes(30))
            .build();

    public record Button(Component label, Consumer<DialogResponseView> action) {
        public static Button idle(Component label) {
            return new Button(label, null);
        }

        public static Button blank() {
            return idle(Component.empty());
        }
    }

    private PaperDialogs() {
    }

    public static void open(Player player, Component title, List<DialogBody> body, List<? extends DialogInput> inputs,
            List<Button> buttons, int columns) {
        List<ActionButton> actions = buttons.stream().map(button -> action(player, button)).toList();
        DialogBase base = DialogBase.builder(title.decorate(TextDecoration.BOLD))
                .body(body)
                .inputs(inputs)
                .canCloseWithEscape(true)
                .pause(false)
                .afterAction(DialogBase.DialogAfterAction.NONE)
                .build();
        player.showDialog(Dialog.create(factory -> factory.empty().base(base)
                .type(DialogType.multiAction(actions, null, columns))));
    }

    public static Component title(Translator translator, TranslationKey key, Object... args) {
        return Component.text(translator.get(key, args), TextColor.color(DialogPalette.PASTEL_BLUE));
    }

    public static DialogBody text(Translator translator, TranslationKey key, Object... args) {
        return DialogBody.plainMessage(Messages.plain(translator, key, args));
    }

    public static Component label(Translator translator, TranslationKey key, int color, Object... args) {
        return Component.text(translator.get(key, args), TextColor.color(color));
    }

    public static Button toggle(Translator translator, TranslationKey key, boolean on, Consumer<DialogResponseView> action) {
        TranslationKey state = on ? TranslationKey.STATE_ENABLED : TranslationKey.STATE_DISABLED;
        int color = on ? DialogPalette.PASTEL_MINT : DialogPalette.PASTEL_CORAL;
        return new Button(label(translator, key, color, translator.get(state)), action);
    }

    public static Button close(Translator translator) {
        return new Button(label(translator, TranslationKey.DIALOG_CLOSE, DialogPalette.TEXT_WHITE), view -> {
        });
    }

    public static List<Button> page(Translator translator, List<Button> entries, int page, Button middle, IntConsumer goTo) {
        int pages = pages(entries.size());
        int current = Math.clamp(page, 0, pages - 1);
        List<Button> grid = new ArrayList<>(entries.subList(current * PAGE_SIZE, Math.min(entries.size(), (current + 1) * PAGE_SIZE)));
        while (grid.size() % COLUMNS != 0) {
            grid.add(Button.blank());
        }
        grid.add(current > 0
                ? new Button(label(translator, TranslationKey.DIALOG_PREVIOUS, DialogPalette.SOFT_BLUE), view -> goTo.accept(current - 1))
                : Button.idle(label(translator, TranslationKey.DIALOG_PREVIOUS, DialogPalette.TEXT_GRAY)));
        grid.add(middle);
        grid.add(current < pages - 1
                ? new Button(label(translator, TranslationKey.DIALOG_NEXT, DialogPalette.SOFT_BLUE), view -> goTo.accept(current + 1))
                : Button.idle(label(translator, TranslationKey.DIALOG_NEXT, DialogPalette.TEXT_GRAY)));
        return grid;
    }

    public static int pages(int entries) {
        return Math.max(1, (entries + PAGE_SIZE - 1) / PAGE_SIZE);
    }

    private static ActionButton action(Player player, Button button) {
        if (button.action() == null) {
            return ActionButton.builder(button.label()).build();
        }
        DialogActionCallback callback = (view, audience) -> ThreadRouter.owner(JavaPlugin.getPlugin(ZellysNexus.class), player, () -> {
            player.closeDialog();
            button.action().accept(view);
        });
        return ActionButton.builder(button.label()).action(DialogAction.customClick(callback, CALLBACK)).build();
    }
}
