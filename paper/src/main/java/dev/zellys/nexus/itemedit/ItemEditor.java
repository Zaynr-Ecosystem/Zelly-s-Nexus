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
package dev.zellys.nexus.itemedit;

import dev.zellys.nexus.common.dialog.DialogPalette;
import dev.zellys.nexus.common.translation.TranslationKey;
import dev.zellys.nexus.common.translation.Translator;
import dev.zellys.nexus.dialog.DialogScreen;
import dev.zellys.nexus.dialog.PaperDialogs;
import dev.zellys.nexus.text.Messages;
import io.papermc.paper.dialog.DialogResponseView;
import io.papermc.paper.registry.data.dialog.body.DialogBody;
import io.papermc.paper.registry.data.dialog.input.DialogInput;
import io.papermc.paper.registry.data.dialog.input.TextDialogInput;
import java.util.List;
import java.util.Objects;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.jetbrains.annotations.Nullable;

public final class ItemEditor {
    private static final int FIELD_WIDTH = 300;
    private static final int LORE_LINES = 8;
    private static final int LORE_HEIGHT = 100;

    private ItemEditor() {
    }

    public static void show(Translator translator, Player player) {
        show(translator, player, null);
    }

    public static void show(Translator translator, Player player, @Nullable Runnable back) {
        ItemStack hand = player.getInventory().getItemInMainHand();
        if (hand.getType().isAir() || hand.getItemMeta() == null) {
            player.sendMessage(Messages.of(translator, TranslationKey.ITEMEDIT_NO_ITEM));
            return;
        }
        ItemMeta meta = hand.getItemMeta();
        String name = meta.hasDisplayName() ? plain(meta.displayName()) : "";
        String lore = meta.hasLore() ? String.join("\n", meta.lore().stream().map(ItemEditor::plain).toList()) : "";
        String model = meta.hasCustomModelData() ? String.valueOf(meta.getCustomModelData()) : "";
        boolean unbreakable = meta.isUnbreakable();
        List<DialogInput> inputs = List.of(
                field("name", translator, TranslationKey.DIALOG_ITEMEDIT_NAME, name, 128).build(),
                field("lore", translator, TranslationKey.DIALOG_ITEMEDIT_LORE, lore, 1024)
                        .multiline(TextDialogInput.MultilineOptions.create(LORE_LINES, LORE_HEIGHT)).build(),
                field("model", translator, TranslationKey.DIALOG_ITEMEDIT_MODEL, model, 11).build(),
                field("enchant", translator, TranslationKey.DIALOG_ITEMEDIT_ENCHANT, "", 64).build(),
                field("attribute", translator, TranslationKey.DIALOG_ITEMEDIT_ATTRIBUTE, "", 128).build(),
                field("flags", translator, TranslationKey.DIALOG_ITEMEDIT_FLAGS, "", 128).build(),

                DialogInput.bool("unbreakable", PaperDialogs.label(translator, TranslationKey.DIALOG_ITEMEDIT_UNBREAKABLE, DialogPalette.SOFT_BLUE))
                        .initial(unbreakable).build());

        PaperDialogs.Button apply = new PaperDialogs.Button(
                PaperDialogs.label(translator, TranslationKey.DIALOG_ITEMEDIT_APPLY, DialogPalette.PASTEL_MINT),
                view -> {
                    apply(player, view, name, lore, model, unbreakable);
                    show(translator, player, back);
                });

        DialogScreen screen = DialogScreen.create(translator, TranslationKey.DIALOG_ITEMEDIT_TITLE)
                .body(DialogBody.item(hand.clone()).build())
                .hint(TranslationKey.DIALOG_HINT_CHOOSE)
                .columns(2);

        for (DialogInput input : inputs) {
            screen.input(input);
        }
        screen.button(apply);
        screen.back(back);
        screen.open(player);
    }

    private static void apply(Player player, DialogResponseView view, String name, String lore, String model, boolean unbreakable) {
        String newName = text(view, "name");
        if (!newName.isBlank() && !newName.equals(name)) {
            player.performCommand("zn itemedit rename " + newName);
        }
        String newLore = text(view, "lore");
        if (!newLore.equals(lore)) {
            player.performCommand("zn itemedit lore clear");
            for (String line : newLore.split("\n")) {
                if (!line.isBlank()) {
                    player.performCommand("zn itemedit lore add " + line);
                }
            }
        }
        String newModel = text(view, "model");
        if (!newModel.isBlank() && !newModel.equals(model)) {
            player.performCommand("zn itemedit custommodeldata " + newModel);
        }
        String enchant = text(view, "enchant");
        if (!enchant.isBlank()) {
            player.performCommand("zn itemedit enchant " + enchant);
        }
        String attribute = text(view, "attribute");
        if (!attribute.isBlank()) {
            player.performCommand("zn itemedit attribute add " + attribute);
        }
        String flags = text(view, "flags");
        if (!flags.isBlank()) {
            player.performCommand("zn itemedit flags add " + flags);
        }
        boolean newUnbreakable = Boolean.TRUE.equals(view.getBoolean("unbreakable"));
        if (newUnbreakable != unbreakable) {
            player.performCommand("zn itemedit unbreakable " + newUnbreakable);
        }
    }

    private static TextDialogInput.Builder field(String key, Translator translator, TranslationKey label, String initial, int max) {
        return DialogInput.text(key, PaperDialogs.label(translator, label, DialogPalette.SOFT_BLUE))
                .width(FIELD_WIDTH).maxLength(max).initial(initial.length() > max ? initial.substring(0, max) : initial);
    }

    private static String text(DialogResponseView view, String key) {
        return Objects.requireNonNullElse(view.getText(key), "").strip();
    }

    private static String plain(Component component) {
        return PlainTextComponentSerializer.plainText().serialize(component);
    }
}
