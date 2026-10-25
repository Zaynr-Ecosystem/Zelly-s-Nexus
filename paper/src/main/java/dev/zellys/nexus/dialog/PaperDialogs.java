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
import dev.zellys.nexus.common.dialog.DialogPalette;
import dev.zellys.nexus.common.translation.TranslationKey;
import dev.zellys.nexus.command.LoginGate;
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
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.event.ClickCallback;
import net.kyori.adventure.text.format.TextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;
import org.jetbrains.annotations.Nullable;

public final class PaperDialogs {
    private static final ClickCallback.Options CALLBACK = ClickCallback.Options.builder()
            .uses(ClickCallback.UNLIMITED_USES)
            .lifetime(Duration.ofMinutes(30))
            .build();
    private static final Set<UUID> PRESSING = ConcurrentHashMap.newKeySet();
    private static final Set<UUID> SHOWN = ConcurrentHashMap.newKeySet();

    public record Button(Component label, @Nullable Component tooltip, Consumer<DialogResponseView> action, boolean beforeLogin) {
        public Button(Component label, @Nullable Component tooltip, Consumer<DialogResponseView> action) {
            this(label, tooltip, action, false);
        }

        public Button(Component label, Consumer<DialogResponseView> action) {
            this(label, null, action);
        }

        public static Button beforeLogin(Component label, Consumer<DialogResponseView> action) {
            return new Button(label, null, action, true);
        }

        public static Button idle(Component label) {
            return new Button(label, null, null);
        }
    }

    private PaperDialogs() {
    }

    public static void open(Player player, Component title, List<DialogBody> body, List<? extends DialogInput> inputs,
            List<Button> buttons, @Nullable Button exit, int columns, boolean canCloseWithEscape) {
        List<ActionButton> actions = buttons.stream().map(button -> action(player, button)).toList();
        ActionButton exitAction = exit != null ? action(player, exit) : null;
        DialogBase base = DialogBase.builder(title.decorate(TextDecoration.BOLD))
                .body(body)
                .inputs(inputs)
                .canCloseWithEscape(canCloseWithEscape)
                .pause(false)
                .afterAction(DialogBase.DialogAfterAction.NONE)
                .build();
        player.showDialog(Dialog.create(factory -> factory.empty().base(base)
                .type(DialogType.multiAction(actions, exitAction, columns))));
        noteDialogShown(player);
    }

    public static void open(Player player, Component title, List<DialogBody> body, List<? extends DialogInput> inputs,
            List<Button> buttons, int columns) {
        open(player, title, body, inputs, buttons, null, columns, true);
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

    private static ActionButton action(Player player, Button button) {
        ActionButton.Builder builder = ActionButton.builder(button.label());
        if (button.tooltip() != null) {
            builder.tooltip(button.tooltip());
        }
        if (button.action() == null) {
            return builder.build();
        }
        DialogActionCallback callback = (view, audience) -> {
            ZellysNexus plugin = JavaPlugin.getPlugin(ZellysNexus.class);
            ThreadRouter.owner(plugin, player, () -> press(player, button, plugin.znCommand().loginGate(), view));
        };
        return builder.action(DialogAction.customClick(callback, CALLBACK)).build();
    }

    public static void noteDialogShown(Player player) {
        if (PRESSING.contains(player.getUniqueId())) {
            SHOWN.add(player.getUniqueId());
        }
    }

    static void press(Player player, Button button, LoginGate gate, DialogResponseView view) {
        if (!button.beforeLogin() && gate.blocks(player)) {
            gate.prompt(player);
            return;
        }
        UUID id = player.getUniqueId();
        PRESSING.add(id);
        try {
            button.action().accept(view);
        } finally {
            PRESSING.remove(id);
            if (!SHOWN.remove(id)) {
                player.closeDialog();
            }
        }
    }
}
