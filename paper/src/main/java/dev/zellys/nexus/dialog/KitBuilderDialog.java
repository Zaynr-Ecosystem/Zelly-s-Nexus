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
import dev.zellys.nexus.common.translation.TranslationKey;
import dev.zellys.nexus.common.translation.Translator;
import dev.zellys.nexus.kits.EnchantRules;
import dev.zellys.nexus.kits.KitDraft;
import dev.zellys.nexus.kits.KitGear;
import dev.zellys.nexus.kits.KitInput;
import dev.zellys.nexus.kits.KitItems;
import dev.zellys.nexus.kits.KitPreset;
import dev.zellys.nexus.kits.KitPresets;
import dev.zellys.nexus.kits.KitRules;
import dev.zellys.nexus.kits.KitService;
import dev.zellys.nexus.kits.KitsModule;
import dev.zellys.nexus.text.Messages;
import dev.zellys.nexus.toolkit.ToolkitData;
import dev.zellys.nexus.toolkit.ToolkitModule;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;

/**
 * The kit builder: start, armour, items, enchantments, rules, review. Every page is a dialog form or button list,
 * so vanilla dialogs, the mod renderer and Bedrock forms show the same order. Nothing is stored until Save.
 */
public final class KitBuilderDialog {
    static final int STEPS = 6;
    static final String KEEP = "keep";
    static final String NONE = "none";
    static final String INVENTORY = "inventory";
    static final String EMPTY = "empty";

    private KitBuilderDialog() {
    }

    public static void create(@NotNull ZellysNexus plugin, @NotNull Player admin, @NotNull Runnable back) {
        start(plugin, admin, KitDraft.blank(), back);
    }

    public static void edit(@NotNull ZellysNexus plugin, @NotNull Player admin, @NotNull ToolkitData.Kit kit, @NotNull Runnable back) {
        start(plugin, admin, KitDraft.of(kit), back);
    }

    // ---- step 1: start ------------------------------------------------------------------------------------------

    private static void start(ZellysNexus plugin, Player admin, KitDraft draft, Runnable back) {
        Translator t = plugin.translator();
        List<DialogFormField> fields = new ArrayList<>();
        if (!draft.editing()) {
            fields.add(new DialogFormField.Text("name", label(t, TranslationKey.KIT_UI_NAME), draft.name(), KitDraft.MAX_NAME));
        }
        List<DialogFormField.Option> presets = new ArrayList<>();
        presets.add(option(draft.editing() ? KEEP : EMPTY, t.get(draft.editing() ? TranslationKey.KIT_UI_PRESET_KEEP : TranslationKey.KIT_UI_PRESET_EMPTY)));
        if (draft.editing()) {
            presets.add(option(EMPTY, t.get(TranslationKey.KIT_UI_PRESET_EMPTY)));
        }
        for (String id : KitPresets.ids()) {
            presets.add(option(id, raw(t, "toolkit.kit_ui_preset_" + id, KitItems.humanize(id))));
        }
        presets.add(option(INVENTORY, t.get(TranslationKey.KIT_UI_PRESET_INVENTORY)));
        fields.add(new DialogFormField.Dropdown("preset", label(t, TranslationKey.KIT_UI_PRESET), presets, presets.get(0).id()));
        form(plugin, admin, 1, TranslationKey.KIT_UI_STEP_START, fields, back, values -> {
            if (!draft.editing()) {
                String name = values.text("name").trim();
                if (!KitDraft.validName(name)) {
                    Messages.send(admin, t, TranslationKey.KIT_UI_NAME_INVALID);
                    start(plugin, admin, draft, back);
                    return;
                }
                if (taken(name)) {
                    Messages.send(admin, t, TranslationKey.KIT_UI_NAME_TAKEN, name);
                    start(plugin, admin, draft, back);
                    return;
                }
                draft.name(name);
            }
            applyPreset(admin, draft, values.choice("preset"));
            armour(plugin, admin, draft, back);
        });
    }

    private static boolean taken(String name) {
        ToolkitData data = ToolkitModule.activeData();
        return data != null && data.kits.containsKey(name.toLowerCase(Locale.ROOT));
    }

    private static void applyPreset(Player admin, KitDraft draft, String preset) {
        EnchantRules rules = KitsModule.settings().rules();
        switch (preset) {
            case KEEP -> { }
            case EMPTY -> draft.replaceItems(List.of());
            case INVENTORY -> {
                List<ItemStack> own = new ArrayList<>();
                for (ItemStack stack : admin.getInventory().getContents()) {
                    if (stack != null && !stack.getType().isAir()) {
                        own.add(stack.clone());
                    }
                }
                draft.replaceItems(own);
            }
            default -> KitPresets.find(preset).ifPresent((KitPreset p) -> draft.replaceItems(KitItems.build(p, rules)));
        }
    }

    // ---- step 2: armour -----------------------------------------------------------------------------------------

    private static void armour(ZellysNexus plugin, Player admin, KitDraft draft, Runnable back) {
        Translator t = plugin.translator();
        List<DialogFormField.Option> tiers = new ArrayList<>();
        tiers.add(option(KEEP, t.get(TranslationKey.KIT_UI_KEEP)));
        tiers.add(option(NONE, t.get(TranslationKey.KIT_UI_NONE)));
        for (String tier : KitGear.ARMOUR_TIERS) {
            tiers.add(option(tier, raw(t, "toolkit.kit_ui_tier_" + tier.toLowerCase(Locale.ROOT), KitItems.humanize(tier))));
        }
        List<DialogFormField.Option> patterns = new ArrayList<>();
        patterns.add(option(NONE, t.get(TranslationKey.KIT_UI_NO_TRIM)));
        KitItems.trimPatternKeys().forEach(key -> patterns.add(option(key, KitItems.humanize(key))));
        List<DialogFormField.Option> materials = new ArrayList<>();
        KitItems.trimMaterialKeys().forEach(key -> materials.add(option(key, KitItems.humanize(key))));
        List<DialogFormField> fields = List.of(
            new DialogFormField.Dropdown("tier", label(t, TranslationKey.KIT_UI_ARMOUR_TIER), tiers, KEEP),
            new DialogFormField.Dropdown("pattern", label(t, TranslationKey.KIT_UI_TRIM_PATTERN), patterns, NONE),
            new DialogFormField.Dropdown("trim", label(t, TranslationKey.KIT_UI_TRIM_MATERIAL), materials, materials.get(0).id()),
            new DialogFormField.Text("dye", label(t, TranslationKey.KIT_UI_DYE), "", 7));
        form(plugin, admin, 2, TranslationKey.KIT_UI_STEP_ARMOUR, fields, () -> start(plugin, admin, draft, back), values -> {
            String tier = values.choice("tier");
            int rgb = KitGear.parseRgb(values.text("dye"));
            if (!values.text("dye").isBlank() && rgb < 0) {
                Messages.send(admin, t, TranslationKey.KIT_UI_DYE_INVALID);
                armour(plugin, admin, draft, back);
                return;
            }
            if (NONE.equals(tier)) {
                draft.replaceArmour(List.of());
            } else if (!KEEP.equals(tier)) {
                List<ItemStack> pieces = new ArrayList<>();
                for (String material : KitGear.armourSet(tier)) {
                    ItemStack piece = KitItems.armour(material, values.choice("pattern"), values.choice("trim"), rgb);
                    if (piece != null) {
                        pieces.add(piece);
                    }
                }
                draft.replaceArmour(pieces);
            }
            items(plugin, admin, draft, back);
        });
    }

    // ---- step 3: items ------------------------------------------------------------------------------------------

    private static void items(ZellysNexus plugin, Player admin, KitDraft draft, Runnable back) {
        Translator t = plugin.translator();
        List<DialogFormField.Option> swords = tierOptions(t, KEEP, KitGear.TOOL_TIERS);
        List<DialogFormField.Option> tools = tierOptions(t, KEEP, KitGear.TOOL_TIERS);
        List<DialogFormField.Option> foods = new ArrayList<>();
        foods.add(option(KEEP, t.get(TranslationKey.KIT_UI_KEEP)));
        KitGear.FOODS.forEach(food -> foods.add(option(food, KitItems.humanize(food))));
        List<DialogFormField> fields = List.of(
            new DialogFormField.Dropdown("sword", label(t, TranslationKey.KIT_UI_SWORD), swords, KEEP),
            new DialogFormField.Dropdown("tools", label(t, TranslationKey.KIT_UI_TOOLS), tools, KEEP),
            new DialogFormField.Dropdown("food", label(t, TranslationKey.KIT_UI_FOOD), foods, KEEP),
            new DialogFormField.Slider("food_amount", label(t, TranslationKey.KIT_UI_FOOD_AMOUNT), 1f, 64f, 1f, 32f),
            new DialogFormField.Slider("arrows", label(t, TranslationKey.KIT_UI_ARROWS), 0f, 64f, 1f, count(draft, Material.ARROW)),
            new DialogFormField.Slider("blocks", label(t, TranslationKey.KIT_UI_BLOCKS), 0f, 64f, 1f, count(draft, Material.OAK_PLANKS)),
            new DialogFormField.Slider("pearls", label(t, TranslationKey.KIT_UI_PEARLS), 0f, 16f, 1f, count(draft, Material.ENDER_PEARL)),
            new DialogFormField.Toggle("totem", label(t, TranslationKey.KIT_UI_TOTEM), count(draft, Material.TOTEM_OF_UNDYING) > 0));
        form(plugin, admin, 3, TranslationKey.KIT_UI_STEP_ITEMS, fields, () -> armour(plugin, admin, draft, back), values -> {
            if (!KEEP.equals(values.choice("sword"))) {
                swap(draft, KitGear.sword(values.choice("sword")), 1);
            }
            if (!KEEP.equals(values.choice("tools"))) {
                KitGear.toolSet(values.choice("tools")).forEach(tool -> swap(draft, tool, 1));
            }
            if (!KEEP.equals(values.choice("food"))) {
                swap(draft, values.choice("food"), Math.round(values.number("food_amount")));
            }
            swap(draft, "ARROW", Math.round(values.number("arrows")));
            swap(draft, "OAK_PLANKS", Math.round(values.number("blocks")));
            swap(draft, "ENDER_PEARL", Math.round(values.number("pearls")));
            swap(draft, "TOTEM_OF_UNDYING", values.toggle("totem") ? 1 : 0);
            enchantments(plugin, admin, draft, back);
        });
    }

    private static List<DialogFormField.Option> tierOptions(Translator t, String first, List<String> tiers) {
        List<DialogFormField.Option> out = new ArrayList<>();
        out.add(option(first, t.get(TranslationKey.KIT_UI_KEEP)));
        for (String tier : tiers) {
            out.add(option(tier, raw(t, "toolkit.kit_ui_tier_" + tier.toLowerCase(Locale.ROOT), KitItems.humanize(tier))));
        }
        return out;
    }

    private static float count(KitDraft draft, Material material) {
        return draft.items().stream().filter(s -> s.getType() == material).mapToInt(ItemStack::getAmount).sum();
    }

    /** Removes every stack of the material and adds one of {@code amount} (nothing when it is 0). */
    static void swap(KitDraft draft, String materialName, int amount) {
        Material material = Material.matchMaterial(materialName);
        if (material == null) {
            return;
        }
        List<ItemStack> next = new ArrayList<>(draft.items());
        next.removeIf(stack -> stack.getType() == material);
        if (amount > 0) {
            next.add(new ItemStack(material, Math.min(amount, material.getMaxStackSize())));
        }
        draft.replaceItems(next);
    }

    // ---- step 4: enchantments -----------------------------------------------------------------------------------

    private static void enchantments(ZellysNexus plugin, Player admin, KitDraft draft, Runnable back) {
        Translator t = plugin.translator();
        EnchantRules rules = KitsModule.settings().rules();
        Runnable self = () -> enchantments(plugin, admin, draft, back);
        List<DialogButton> actions = new ArrayList<>();
        actions.add(button("ench_max", t.get(TranslationKey.KIT_UI_ENCH_MAX), t.get(TranslationKey.KIT_UI_ENCH_MAX_TIP), NexusDialogStyles.PASTEL_MINT,
            p -> { draft.items().forEach(s -> KitItems.applySet(s, false, rules)); self.run(); }));
        actions.add(button("ench_pvp", t.get(TranslationKey.KIT_UI_ENCH_PVP), t.get(TranslationKey.KIT_UI_ENCH_PVP_TIP), NexusDialogStyles.PASTEL_GOLD,
            p -> { draft.items().forEach(s -> KitItems.applySet(s, true, rules)); self.run(); }));
        actions.add(button("ench_one", t.get(TranslationKey.KIT_UI_ENCH_ONE), t.get(TranslationKey.KIT_UI_ENCH_ONE_TIP), NexusDialogStyles.SOFT_BLUE,
            p -> enchantOne(plugin, p, draft, self)));
        actions.add(button("ench_next", t.get(TranslationKey.KIT_UI_NEXT), t.get(TranslationKey.KIT_UI_NEXT_TIP), NexusDialogStyles.PASTEL_MINT,
            p -> rules(plugin, p, draft, back)));
        actions.add(button("ench_clear", t.get(TranslationKey.KIT_UI_ENCH_CLEAR), t.get(TranslationKey.KIT_UI_ENCH_CLEAR_TIP), NexusDialogStyles.PASTEL_CORAL,
            p -> { draft.items().forEach(KitItems::clearEnchantments); self.run(); }));
        List<DialogBodyEntry> body = new ArrayList<>(header(t, 4, TranslationKey.KIT_UI_STEP_ENCH));
        body.add(DialogBodyEntry.text(Component.text(t.get(rules.allowOverMaxLevel() || rules.allowAnyItem()
            ? TranslationKey.KIT_UI_ENCH_LIMITS_LIFTED : TranslationKey.KIT_UI_ENCH_LIMITS_VANILLA), NexusDialogStyles.DARK_GRAY)));
        draft.items().forEach(s -> body.add(DialogBodyEntry.text(Component.text(KitItems.describe(s), NexusDialogStyles.SOFT_GRAY))));
        DialogBridge bridge = bridge(plugin, admin);
        if (bridge != null) {
            bridge.showMultiAction(admin, title(t), body, actions,
                DialogNavigation.backButton(plugin, DialogOrigin.ROOT_MENU, p -> items(plugin, p, draft, back)), 2);
        }
    }

    private static void enchantOne(ZellysNexus plugin, Player admin, KitDraft draft, Runnable back) {
        Translator t = plugin.translator();
        if (draft.items().isEmpty()) {
            Messages.send(admin, t, TranslationKey.KIT_UI_EMPTY);
            back.run();
            return;
        }
        List<DialogFormField.Option> stacks = new ArrayList<>();
        for (int i = 0; i < draft.items().size(); i++) {
            stacks.add(option(String.valueOf(i), KitItems.describe(draft.items().get(i))));
        }
        List<DialogFormField.Option> enchants = new ArrayList<>();
        KitItems.enchantmentKeys().forEach(key -> enchants.add(option(key, raw(t, "toolkit.kit_ench_" + key, KitItems.humanize(key)))));
        List<DialogFormField> fields = List.of(
            new DialogFormField.Dropdown("item", label(t, TranslationKey.KIT_UI_ENCH_ITEM), stacks, "0"),
            new DialogFormField.Dropdown("ench", label(t, TranslationKey.KIT_UI_ENCH_PICK), enchants, enchants.get(0).id()),
            new DialogFormField.Text("level", label(t, TranslationKey.KIT_UI_ENCH_LEVEL), "1", 3));
        form(plugin, admin, 4, TranslationKey.KIT_UI_STEP_ENCH, fields, back, values -> {
            int level = KitInput.integer(values.text("level"));
            ItemStack stack = draft.items().get(KitInput.integer(values.choice("item")));
            if (level < 1) {
                Messages.send(admin, t, TranslationKey.KIT_UI_NUMBER_INVALID, values.text("level"));
            } else if (KitItems.enchant(stack, values.choice("ench"), level, KitsModule.settings().rules())) {
                Messages.send(admin, t, TranslationKey.KIT_UI_ENCH_ADDED, KitItems.humanize(values.choice("ench")), KitItems.humanize(stack.getType().name()));
            } else {
                Messages.send(admin, t, TranslationKey.KIT_UI_ENCH_REFUSED, KitItems.humanize(values.choice("ench")), KitItems.humanize(stack.getType().name()));
            }
            back.run();
        });
    }

    // ---- step 5: rules ------------------------------------------------------------------------------------------

    private static void rules(ZellysNexus plugin, Player admin, KitDraft draft, Runnable back) {
        Translator t = plugin.translator();
        KitRules current = draft.rules();
        List<DialogFormField> fields = List.of(
            new DialogFormField.Text("cooldown", label(t, TranslationKey.KIT_UI_COOLDOWN), String.valueOf(draft.cooldownSeconds()), 9),
            new DialogFormField.Text("price", label(t, TranslationKey.KIT_UI_PRICE), trimZero(current.price()), 12),
            new DialogFormField.Toggle("one_time", label(t, TranslationKey.KIT_UI_ONE_TIME), current.oneTime()),
            new DialogFormField.Toggle("first_join", label(t, TranslationKey.KIT_UI_FIRST_JOIN), current.firstJoin()));
        form(plugin, admin, 5, TranslationKey.KIT_UI_STEP_RULES, fields, () -> enchantments(plugin, admin, draft, back), values -> {
            long cooldown = KitInput.seconds(values.text("cooldown"));
            double price = KitInput.price(values.text("price"));
            if (cooldown < 0 || price < 0) {
                Messages.send(admin, t, TranslationKey.KIT_UI_NUMBER_INVALID, cooldown < 0 ? values.text("cooldown") : values.text("price"));
                rules(plugin, admin, draft, back);
                return;
            }
            draft.cooldownSeconds(cooldown);
            draft.rules(new KitRules(price, values.toggle("one_time"), values.toggle("first_join")));
            review(plugin, admin, draft, back);
        });
    }

    // ---- step 6: review -----------------------------------------------------------------------------------------

    private static void review(ZellysNexus plugin, Player admin, KitDraft draft, Runnable back) {
        Translator t = plugin.translator();
        Runnable self = () -> review(plugin, admin, draft, back);
        List<DialogBodyEntry> body = new ArrayList<>(header(t, 6, TranslationKey.KIT_UI_STEP_REVIEW));
        body.add(DialogBodyEntry.text(Component.text(t.get(TranslationKey.KIT_UI_REVIEW_SUMMARY, draft.name(), draft.cooldownSeconds(),
            trimZero(draft.rules().price()), yesNo(t, draft.rules().oneTime()), yesNo(t, draft.rules().firstJoin())), NexusDialogStyles.SOFT_GRAY)));
        draft.items().forEach(s -> body.add(DialogBodyEntry.text(Component.text(KitItems.describe(s), NexusDialogStyles.SOFT_GRAY))));
        List<DialogButton> actions = new ArrayList<>();
        actions.add(button("kit_save", t.get(TranslationKey.KIT_UI_SAVE), t.get(TranslationKey.KIT_UI_SAVE_TIP), NexusDialogStyles.PASTEL_MINT,
            p -> save(plugin, p, draft, back)));
        actions.add(button("kit_test", t.get(TranslationKey.KIT_UI_TEST), t.get(TranslationKey.KIT_UI_TEST_TIP), NexusDialogStyles.PASTEL_GOLD, p -> {
            KitService.give(t, p, draft.name().isEmpty() ? "?" : draft.name(), draft.items());
            self.run();
        }));
        DialogBridge bridge = bridge(plugin, admin);
        if (bridge != null) {
            bridge.showMultiAction(admin, title(t), body, actions,
                DialogNavigation.backButton(plugin, DialogOrigin.ROOT_MENU, p -> rules(plugin, p, draft, back)), 2);
        }
    }

    private static void save(ZellysNexus plugin, Player admin, KitDraft draft, Runnable back) {
        Translator t = plugin.translator();
        ToolkitData data = ToolkitModule.activeData();
        if (data == null) {
            return;
        }
        if (draft.items().isEmpty()) {
            Messages.send(admin, t, TranslationKey.KIT_UI_EMPTY);
            return;
        }
        ToolkitData.Kit previous = data.kits.get(draft.key());
        if (draft.renamed() && taken(draft.name())) {
            Messages.send(admin, t, TranslationKey.KIT_UI_NAME_TAKEN, draft.name());
            return;
        }
        ToolkitData.Kit before = draft.renamed() ? data.kits.remove(draft.originalKey()) : previous;
        data.kits.put(draft.key(), draft.build(before));
        data.saveKits();
        Messages.send(admin, t, draft.editing() ? TranslationKey.KIT_UI_UPDATED : TranslationKey.TOOLKIT_KIT_CREATED, draft.name());
        back.run();
    }

    // ---- shared helpers -----------------------------------------------------------------------------------------

    private static void form(ZellysNexus plugin, Player admin, int step, TranslationKey stepName, List<DialogFormField> fields,
                             Runnable back, java.util.function.Consumer<DialogFormValues> onNext) {
        DialogBridge bridge = bridge(plugin, admin);
        if (bridge == null) {
            return;
        }
        Translator t = plugin.translator();
        bridge.showForm(admin, title(t), header(t, step, stepName), fields,
            Component.text(t.get(TranslationKey.KIT_UI_NEXT), NexusDialogStyles.PASTEL_MINT), onNext,
            DialogNavigation.backButton(plugin, DialogOrigin.ROOT_MENU, p -> back.run()));
    }

    private static DialogBridge bridge(ZellysNexus plugin, Player player) {
        DialogBridge bridge = DialogBridgeFactory.getBridge(plugin, player);
        if (bridge == null) {
            DialogUnavailable.notify(plugin, player);
        }
        return bridge;
    }

    private static List<DialogBodyEntry> header(Translator t, int step, TranslationKey stepName) {
        return List.of(DialogBodyEntry.icon(Material.CHEST, Component.text(
            t.get(TranslationKey.KIT_UI_STEP, step, STEPS, t.get(stepName)), NexusDialogStyles.SOFT_GRAY)));
    }

    private static Component title(Translator t) {
        return Component.text(t.get(TranslationKey.KIT_UI_TITLE), NexusDialogStyles.PASTEL_GOLD, TextDecoration.BOLD);
    }

    private static Component label(Translator t, TranslationKey key) {
        return Component.text(t.get(key));
    }

    private static DialogFormField.Option option(String id, String text) {
        return new DialogFormField.Option(id, Component.text(text));
    }

    private static String raw(Translator t, String key, String fallback) {
        String text = t.getRaw(key);
        return text == null || text.equals(key) ? fallback : text;
    }

    private static DialogButton button(String id, String label, String tip, TextColor color, DialogButton.DialogClickHandler handler) {
        return new DialogButton(id, Component.text(label, color), Component.text(tip, NexusDialogStyles.DARK_GRAY), handler);
    }

    private static String yesNo(Translator t, boolean value) {
        return t.get(value ? TranslationKey.KIT_UI_YES : TranslationKey.KIT_UI_NO);
    }

    private static String trimZero(double value) {
        return value == Math.rint(value) ? String.valueOf((long) value) : String.valueOf(value);
    }
}
