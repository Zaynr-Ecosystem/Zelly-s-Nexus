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
package dev.zellys.nexus.itemedit;

import dev.zellys.nexus.common.dialog.DialogPalette;
import dev.zellys.nexus.common.translation.TranslationKey;
import dev.zellys.nexus.common.translation.Translator;
import dev.zellys.nexus.thread.ThreadRouter;
import dev.zellys.nexus.text.Messages;
import dev.zellys.nexus.command.SubcommandHandler;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import io.papermc.paper.datacomponent.DataComponentTypes;
import io.papermc.paper.datacomponent.item.CustomModelData;
import java.util.Comparator;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextColor;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import org.bukkit.NamespacedKey;
import org.bukkit.Registry;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeModifier;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.Player;
import org.bukkit.inventory.EquipmentSlotGroup;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.*;
import java.util.function.Supplier;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;

public final class ItemCommands {
    private ItemCommands() {
    }

    public static Component formatItemText(String raw, dev.zellys.nexus.config.NexusConfig.ItemEditSettings settings) {
        return formatItemText(raw, settings, null);
    }

    public static Component formatItemText(String raw, dev.zellys.nexus.config.NexusConfig.ItemEditSettings settings, TextColor fallbackColor) {
        if (settings == null || (settings.allowMiniMessage() && settings.allowColorCodes())) {
            return dev.zellys.nexus.text.TextFormat.parse(raw);
        }
        if (settings.allowMiniMessage()) {
            if (raw == null || raw.isBlank()) {
                return Component.empty();
            }
            return MiniMessage.miniMessage().deserialize(raw);
        }
        if (settings.allowColorCodes()) {
            if (raw == null || raw.isBlank()) {
                return Component.empty();
            }
            return LegacyComponentSerializer.legacyAmpersand().deserialize(raw.replace('§', '&'));
        }
        String safe = raw != null ? raw : "";
        return fallbackColor != null ? Component.text(safe, fallbackColor) : Component.text(safe);
    }
}

final class ItemEditSubcommand implements SubcommandHandler {
    static final String PERMISSION = "zn.itemedit.admin";
    static final String LEGACY_PERMISSION = "zellysnexus.itemedit";
    private static final List<PersistentDataType<?, ?>> TAG_TYPES = List.of(
            PersistentDataType.BYTE, PersistentDataType.SHORT, PersistentDataType.INTEGER, PersistentDataType.LONG,
            PersistentDataType.FLOAT, PersistentDataType.DOUBLE, PersistentDataType.STRING,
            PersistentDataType.BYTE_ARRAY, PersistentDataType.INTEGER_ARRAY, PersistentDataType.LONG_ARRAY,
            PersistentDataType.TAG_CONTAINER);

    private static final List<String> SUBCOMMANDS = java.util.stream.Stream.concat(
            java.util.stream.Stream.of("menu", "import", "storage", "serveritem", "rename", "lore", "enchant", "unbreakable", "attribute", "custommodeldata", "flags", "info"),
            ItemProperties.NAMES.stream()).toList();
    private static final List<String> SLOT_GROUPS = List.of("any", "mainhand", "offhand", "hand", "feet", "legs", "chest", "head", "armor", "body");
    private final dev.zellys.nexus.ZellysNexus plugin;
    private final Supplier<Translator> translators;
    private final ItemStorage storage;
    private volatile int loreLines;
    private volatile dev.zellys.nexus.config.NexusConfig.ItemEditSettings settings;

    ItemEditSubcommand(dev.zellys.nexus.ZellysNexus plugin, Supplier<Translator> translators, ItemStorage storage, dev.zellys.nexus.config.NexusConfig.ItemEditSettings settings) {
        this.plugin = plugin;
        this.translators = translators;
        this.storage = storage;
        this.settings = settings;
        this.loreLines = settings != null ? settings.loreLines() : 10;
    }

    void update(dev.zellys.nexus.config.NexusConfig.ItemEditSettings newSettings) {
        if (newSettings != null) {
            this.settings = newSettings;
            this.loreLines = newSettings.loreLines();
        }
    }

    static List<Component> placeLore(List<Component> current, int line, Component text, int limit) {
        if (line < 0 || line >= limit) {
            return null;
        }
        List<Component> lore = current == null ? new ArrayList<>() : new ArrayList<>(current);
        while (lore.size() <= line) {
            lore.add(Component.empty());
        }
        lore.set(line, text);
        return lore;
    }

    @Override
    public void execute(CommandSourceStack source, String[] args) {
        Translator translator = translators.get();
        if (!(source.getSender() instanceof Player player)) {
            return;
        }

        if (args.length == 0 || (args.length == 1 && args[0].equalsIgnoreCase("menu"))) {
            if (plugin != null) {
                dev.zellys.nexus.menu.MenuOpener.openItemEditorMenu(plugin, player, dev.zellys.nexus.dialog.DialogOrigin.ROOT_MENU);
            } else {
                Messages.send(player, translator, TranslationKey.ITEMEDIT_USAGE);
            }
            return;
        }

        String sub = args[0].toLowerCase(Locale.ROOT);

        if (sub.equals("import")) {
            if (args.length != 2) {
                Messages.send(player, translator, TranslationKey.ITEMEDIT_USAGE);
                return;
            }
            try {
                byte[] bytes = Base64.getDecoder().decode(args[1]);
                ItemStack imported = ItemStack.deserializeBytes(bytes);
                player.getInventory().addItem(imported);
                Messages.send(player, translator, TranslationKey.ITEMEDIT_IMPORTED);
            } catch (Exception e) {
                Messages.send(player, translator, TranslationKey.ITEMEDIT_IMPORT_FAIL);
            }
            return;
        }

        if (sub.equals("storage")) {
            if (args.length < 2) {
                Messages.send(player, translator, TranslationKey.ITEMEDIT_USAGE);
                return;
            }
            String action = args[1].toLowerCase(Locale.ROOT);
            if (action.equals("list")) {
                Set<String> keys = storage.list();
                if (keys.isEmpty()) {
                    Messages.send(player, translator, TranslationKey.ITEMEDIT_STORAGE_EMPTY);
                } else {
                    Messages.send(player, translator, TranslationKey.ITEMEDIT_STORAGE_LIST, String.join(", ", keys));
                }
                return;
            }
            if (args.length < 3) {
                Messages.send(player, translator, TranslationKey.ITEMEDIT_USAGE);
                return;
            }
            String key = args[2];
            switch (action) {
                case "save":
                    ItemStack hand = player.getInventory().getItemInMainHand();
                    if (hand.getType().isAir()) {
                        Messages.send(player, translator, TranslationKey.ITEMEDIT_NO_ITEM);
                        return;
                    }
                    storage.save(key, hand);
                    Messages.send(player, translator, TranslationKey.ITEMEDIT_STORAGE_SAVED, key);
                    break;
                case "get":
                    ItemStack retrieved = storage.get(key);
                    if (retrieved == null) {
                        Messages.send(player, translator, TranslationKey.ITEMEDIT_STORAGE_NOT_FOUND, key);
                    } else {
                        player.getInventory().addItem(retrieved);
                        Messages.send(player, translator, TranslationKey.ITEMEDIT_STORAGE_LOADED, key);
                    }
                    break;
                case "delete":
                    if (storage.delete(key)) {
                        Messages.send(player, translator, TranslationKey.ITEMEDIT_STORAGE_DELETED, key);
                    } else {
                        Messages.send(player, translator, TranslationKey.ITEMEDIT_STORAGE_NOT_FOUND, key);
                    }
                    break;
                default:
                    Messages.send(player, translator, TranslationKey.ITEMEDIT_USAGE);
                    break;
            }
            return;
        }

        if (sub.equals("serveritem")) {
            if (args.length < 3) {
                Messages.send(player, translator, TranslationKey.ITEMEDIT_USAGE);
                return;
            }
            String action = args[1].toLowerCase(Locale.ROOT);
            String key = args[2];
            if (action.equals("create")) {
                ItemStack hand = player.getInventory().getItemInMainHand();
                if (hand.getType().isAir()) {
                    Messages.send(player, translator, TranslationKey.ITEMEDIT_NO_ITEM);
                    return;
                }
                storage.save(key, hand);
                Messages.send(player, translator, TranslationKey.ITEMEDIT_SERVER_CREATED, key);
            } else if (action.equals("give")) {
                ItemStack retrieved = storage.get(key);
                if (retrieved == null) {
                    Messages.send(player, translator, TranslationKey.ITEMEDIT_STORAGE_NOT_FOUND, key);
                    return;
                }
                Player target = player;
                if (args.length >= 4) {
                    target = player.getServer().getPlayerExact(args[3]);
                    if (target == null) {
                        Messages.send(player, translator, TranslationKey.TOOLKIT_PLAYER_OFFLINE);
                        return;
                    }
                }
                int amount = 1;
                if (args.length >= 5) {
                    try {
                        amount = Integer.parseInt(args[4]);
                    } catch (NumberFormatException e) {
                        Messages.send(player, translator, TranslationKey.ITEMEDIT_USAGE);
                        return;
                    }
                }
                retrieved.setAmount(amount);
                Player receiver = target;
                ThreadRouter.owner(org.bukkit.plugin.java.JavaPlugin.getPlugin(dev.zellys.nexus.ZellysNexus.class), receiver,
                        () -> receiver.getInventory().addItem(retrieved));
                Messages.send(player, translator, TranslationKey.ITEMEDIT_SERVER_GIVEN, key, target.getName());
            } else {
                Messages.send(player, translator, TranslationKey.ITEMEDIT_USAGE);
            }
            return;
        }

        ItemStack item = player.getInventory() == null ? null : player.getInventory().getItemInMainHand();
        if (item == null || item.getType().isAir()) {
            Messages.send(player, translator, TranslationKey.ITEMEDIT_NO_ITEM);
            return;
        }
        ItemMeta meta = item.getItemMeta();
        if (meta == null) {
            return;
        }

        switch (sub) {
            case "rename":
                if (args.length < 2) {
                    Messages.send(player, translator, TranslationKey.ITEMEDIT_USAGE);
                    return;
                }
                rename(item, meta, String.join(" ", Arrays.copyOfRange(args, 1, args.length)), settings);
                Messages.send(player, translator, TranslationKey.ITEMEDIT_RENAMED);
                break;

            case "lore":
                if (args.length < 2) {
                    Messages.send(player, translator, TranslationKey.ITEMEDIT_USAGE);
                    return;
                }
                String loreAction = args[1].toLowerCase(Locale.ROOT);
                if (loreAction.equals("clear")) {
                    meta.lore(null);
                    item.setItemMeta(meta);
                    Messages.send(player, translator, TranslationKey.ITEMEDIT_LORE_CLEARED);
                } else if (loreAction.equals("add") || loreAction.equals("set")) {
                    boolean add = loreAction.equals("add");
                    if (args.length < (add ? 3 : 4)) {
                        Messages.send(player, translator, TranslationKey.ITEMEDIT_USAGE);
                        return;
                    }
                    int line;
                    try {
                        line = add ? (meta.lore() == null ? 0 : meta.lore().size()) : Integer.parseInt(args[2]);
                    } catch (NumberFormatException e) {
                        Messages.send(player, translator, TranslationKey.ITEMEDIT_USAGE);
                        return;
                    }
                    String text = String.join(" ", Arrays.copyOfRange(args, add ? 2 : 3, args.length));
                    if (settings != null && settings.maxLoreLineLength() > 0 && text.length() > settings.maxLoreLineLength()) {
                        text = text.substring(0, settings.maxLoreLineLength());
                    }
                    Component loreComponent = ItemCommands.formatItemText(text, settings, TextColor.color(DialogPalette.TEXT_GRAY));
                    List<Component> lore = placeLore(meta.lore(), line, loreComponent, loreLines);
                    if (lore == null) {
                        Messages.send(player, translator, TranslationKey.ITEMEDIT_LORE_LIMIT, loreLines, loreLines - 1);
                        return;
                    }
                    meta.lore(lore);
                    item.setItemMeta(meta);
                    Messages.send(player, translator, TranslationKey.ITEMEDIT_LORE_SET);
                } else {
                    Messages.send(player, translator, TranslationKey.ITEMEDIT_USAGE);
                }
                break;

            case "enchant":
                if (args.length < 3) {
                    Messages.send(player, translator, TranslationKey.ITEMEDIT_USAGE);
                    return;
                }
                try {
                    String enchName = args[1].toLowerCase(Locale.ROOT);
                    Enchantment ench = GameRegistries.enchantments().get(NamespacedKey.minecraft(enchName));
                    if (ench == null) {
                        Messages.send(player, translator, TranslationKey.ITEMEDIT_ENCHANT_INVALID, args[1]);
                        return;
                    }
                    int level = Integer.parseInt(args[2]);
                    meta.addEnchant(ench, level, true);
                    item.setItemMeta(meta);
                    Messages.send(player, translator, TranslationKey.ITEMEDIT_ENCHANTED, ench.getKey().getKey(), level);
                } catch (Exception e) {
                    Messages.send(player, translator, TranslationKey.ITEMEDIT_ENCHANT_INVALID, args[1]);
                }
                break;

            case "unbreakable":
                boolean isUnbreakable = meta.isUnbreakable();
                if (args.length >= 2) {
                    isUnbreakable = Boolean.parseBoolean(args[1]);
                } else {
                    isUnbreakable = !isUnbreakable;
                }
                meta.setUnbreakable(isUnbreakable);
                item.setItemMeta(meta);
                if (isUnbreakable) {
                    Messages.send(player, translator, TranslationKey.ITEMEDIT_UNBREAKABLE_ON);
                } else {
                    Messages.send(player, translator, TranslationKey.ITEMEDIT_UNBREAKABLE_OFF);
                }
                break;

            case "attribute":
                if (args.length < 3) {
                    Messages.send(player, translator, TranslationKey.ITEMEDIT_USAGE);
                    return;
                }
                String attrAction = args[1].toLowerCase(Locale.ROOT);
                if (attrAction.equals("remove")) {
                    try {
                        Attribute attr = Registry.ATTRIBUTE.get(NamespacedKey.minecraft(args[2].toLowerCase(Locale.ROOT)));
                        if (attr == null) {
                            Messages.send(player, translator, TranslationKey.ITEMEDIT_ATTRIBUTE_INVALID, args[2]);
                            return;
                        }
                        meta.removeAttributeModifier(attr);
                        item.setItemMeta(meta);
                        Messages.send(player, translator, TranslationKey.ITEMEDIT_ATTRIBUTE_REMOVED, args[2]);
                    } catch (Exception e) {
                        Messages.send(player, translator, TranslationKey.ITEMEDIT_ATTRIBUTE_INVALID, args[2]);
                    }
                } else if (attrAction.equals("add")) {
                    if (args.length < 4) {
                        Messages.send(player, translator, TranslationKey.ITEMEDIT_USAGE);
                        return;
                    }
                    try {
                        Attribute attr = Registry.ATTRIBUTE.get(NamespacedKey.minecraft(args[2].toLowerCase(Locale.ROOT)));
                        if (attr == null) {
                            Messages.send(player, translator, TranslationKey.ITEMEDIT_ATTRIBUTE_INVALID, args[2]);
                            return;
                        }
                        double amount = Double.parseDouble(args[3]);
                        EquipmentSlotGroup slotGroup = EquipmentSlotGroup.ANY;
                        if (args.length >= 5) {
                            slotGroup = EquipmentSlotGroup.getByName(args[4]);
                            if (slotGroup == null) slotGroup = EquipmentSlotGroup.ANY;
                        }
                        AttributeModifier.Operation op = AttributeModifier.Operation.ADD_NUMBER;
                        if (args.length >= 6) {
                            op = AttributeModifier.Operation.valueOf(args[5].toUpperCase(Locale.ROOT));
                        }
                        AttributeModifier modifier = new AttributeModifier(NamespacedKey.minecraft("itemedit_" + System.currentTimeMillis()), amount, op, slotGroup);
                        meta.addAttributeModifier(attr, modifier);
                        item.setItemMeta(meta);
                        Messages.send(player, translator, TranslationKey.ITEMEDIT_ATTRIBUTE_ADDED, args[2]);
                    } catch (Exception e) {
                        Messages.send(player, translator, TranslationKey.ITEMEDIT_ATTRIBUTE_INVALID, args[2]);
                    }
                } else {
                    Messages.send(player, translator, TranslationKey.ITEMEDIT_USAGE);
                }
                break;

            case "custommodeldata":
                if (args.length < 2) {
                    Messages.send(player, translator, TranslationKey.ITEMEDIT_USAGE);
                    return;
                }
                try {
                    int cmd = Integer.parseInt(args[1]);
                    item.setData(DataComponentTypes.CUSTOM_MODEL_DATA, CustomModelData.customModelData().addFloat(cmd).build());
                    Messages.send(player, translator, TranslationKey.ITEMEDIT_MODEL_SET, cmd);
                } catch (NumberFormatException e) {
                    Messages.send(player, translator, TranslationKey.ITEMEDIT_USAGE);
                }
                break;

            case "flags":
                if (args.length < 2) {
                    Messages.send(player, translator, TranslationKey.ITEMEDIT_USAGE);
                    return;
                }
                String flagAction = args[1].toLowerCase(Locale.ROOT);
                if (flagAction.equals("clear")) {
                    meta.removeItemFlags(meta.getItemFlags().toArray(new ItemFlag[0]));
                    item.setItemMeta(meta);
                    Messages.send(player, translator, TranslationKey.ITEMEDIT_FLAGS_CLEARED);
                } else if (flagAction.equals("add") || flagAction.equals("remove")) {
                    if (args.length < 3) {
                        Messages.send(player, translator, TranslationKey.ITEMEDIT_USAGE);
                        return;
                    }
                    try {
                        ItemFlag flag = ItemFlag.valueOf(args[2].toUpperCase(Locale.ROOT));
                        if (flagAction.equals("add")) {
                            meta.addItemFlags(flag);
                            item.setItemMeta(meta);
                            Messages.send(player, translator, TranslationKey.ITEMEDIT_FLAGS_ADDED, flag.name());
                        } else {
                            meta.removeItemFlags(flag);
                            item.setItemMeta(meta);
                            Messages.send(player, translator, TranslationKey.ITEMEDIT_FLAGS_REMOVED, flag.name());
                        }
                    } catch (IllegalArgumentException e) {
                        Messages.send(player, translator, TranslationKey.ITEMEDIT_USAGE);
                    }
                } else {
                    Messages.send(player, translator, TranslationKey.ITEMEDIT_USAGE);
                }
                break;

            case "info":
                Messages.send(player, translator, TranslationKey.ITEMEDIT_INFO, item.getType().name());
                CustomModelData model = item.getData(DataComponentTypes.CUSTOM_MODEL_DATA);
                if (model != null && !model.floats().isEmpty()) {
                    Messages.send(player, translator, TranslationKey.ITEMEDIT_INFO_MODEL, model.floats().getFirst().intValue());
                }
                Messages.send(player, translator, TranslationKey.ITEMEDIT_INFO_FLAGS, meta.getItemFlags());
                Messages.send(player, translator, TranslationKey.ITEMEDIT_INFO_ENCHANTS, meta.getEnchants().keySet().stream().map(e -> e.getKey().getKey()).toList());
                Messages.send(player, translator, TranslationKey.ITEMEDIT_INFO_TAGS, tags(meta.getPersistentDataContainer()));
                break;

            default:
                if (ItemProperties.NAMES.contains(sub)) {
                    applyProperty(player, translator, item, sub, args);
                } else {
                    Messages.send(player, translator, TranslationKey.ITEMEDIT_USAGE);
                }
                break;
        }
    }

    /** Writes the name into the item's own meta, so every data tag it carries survives. */
    static void rename(ItemStack item, ItemMeta meta, String name, dev.zellys.nexus.config.NexusConfig.ItemEditSettings settings) {
        if (settings != null && settings.maxNameLength() > 0 && name.length() > settings.maxNameLength()) {
            name = name.substring(0, settings.maxNameLength());
        }
        meta.displayName(ItemCommands.formatItemText(name, settings, TextColor.color(DialogPalette.TEXT_WHITE)));
        item.setItemMeta(meta);
    }

    /** One {@code namespace:key = value} entry per persistent data tag, sorted by key. */
    static List<String> tags(PersistentDataContainer data) {
        return data.getKeys().stream()
                .sorted(Comparator.comparing(NamespacedKey::toString))
                .map(key -> key + " = " + tagValue(data, key))
                .toList();
    }

    private static String tagValue(PersistentDataContainer data, NamespacedKey key) {
        for (PersistentDataType<?, ?> type : TAG_TYPES) {
            if (data.has(key, type)) {
                Object value = data.get(key, type);
                return switch (value) {
                    case byte[] bytes -> Arrays.toString(bytes);
                    case int[] ints -> Arrays.toString(ints);
                    case long[] longs -> Arrays.toString(longs);
                    case PersistentDataContainer nested -> tags(nested).toString();
                    default -> String.valueOf(value);
                };
            }
        }
        return "?";
    }

    private static void applyProperty(Player player, Translator translator, ItemStack item, String property, String[] args) {
        if (args.length < 2) {
            Messages.send(player, translator, TranslationKey.ITEMEDIT_PROPERTY_USAGE, property, String.join("|", ItemProperties.suggestions(property).stream().limit(5).toList()));
            return;
        }
        String value = args[1];
        switch (ItemProperties.apply(player.getServer(), item, property, value)) {
            case SET -> Messages.send(player, translator, TranslationKey.ITEMEDIT_PROPERTY_SET, property, value);
            case RESET -> Messages.send(player, translator, TranslationKey.ITEMEDIT_PROPERTY_RESET, property);
            case UNSUPPORTED -> Messages.send(player, translator, TranslationKey.ITEMEDIT_PROPERTY_UNSUPPORTED, property);
            case INVALID -> Messages.send(player, translator, TranslationKey.ITEMEDIT_PROPERTY_INVALID, value, property);
        }
    }

    @Override
    public Collection<String> suggest(CommandSourceStack source, String[] args) {
        if (args.length <= 1) {
            return SubcommandHandler.matching(SUBCOMMANDS, args.length == 0 ? new String[] {""} : args, 0);
        }
        String sub = args[0].toLowerCase(Locale.ROOT);
        String action = args[1].toLowerCase(Locale.ROOT);
        return switch (sub) {
            case "storage" -> args.length == 2
                    ? SubcommandHandler.matching(List.of("list", "save", "get", "delete"), args, 1)
                    : (action.equals("get") || action.equals("delete") ? SubcommandHandler.matching(storage.list(), args, 2) : List.of());
            case "serveritem" -> suggestServerItem(args, action);
            case "lore" -> args.length == 2
                    ? SubcommandHandler.matching(List.of("add", "set", "clear"), args, 1)
                    : (action.equals("set") ? SubcommandHandler.matching(lineNumbers(), args, 2) : List.of());
            case "enchant" -> args.length == 2
                    ? SubcommandHandler.matching(GameRegistries.enchantments().stream().map(e -> e.getKey().getKey()).toList(), args, 1)
                    : suggestLevels(args);
            case "unbreakable" -> SubcommandHandler.matching(List.of("true", "false"), args, 1);
            case "attribute" -> suggestAttribute(args, action);
            case "flags" -> args.length == 2
                    ? SubcommandHandler.matching(List.of("add", "remove", "clear"), args, 1)
                    : (action.equals("add") || action.equals("remove")
                            ? SubcommandHandler.matching(Arrays.stream(ItemFlag.values()).map(f -> f.name().toLowerCase(Locale.ROOT)).toList(), args, 2)
                            : List.of());
            case "skullowner" -> args.length == 2 ? SubcommandHandler.players(args, 1) : List.of();
            default -> args.length == 2 && ItemProperties.NAMES.contains(sub)
                    ? SubcommandHandler.matching(ItemProperties.suggestions(sub), args, 1)
                    : List.of();
        };
    }

    private Collection<String> suggestServerItem(String[] args, String action) {
        if (args.length == 2) {
            return SubcommandHandler.matching(List.of("create", "give"), args, 1);
        }
        if (args.length == 3) {
            return action.equals("give") ? SubcommandHandler.matching(storage.list(), args, 2) : List.of();
        }
        if (action.equals("give") && args.length == 4) {
            return SubcommandHandler.players(args, 3);
        }
        if (action.equals("give") && args.length == 5) {
            return SubcommandHandler.matching(List.of("1", "16", "64"), args, 4);
        }
        return List.of();
    }

    private static Collection<String> suggestLevels(String[] args) {
        if (args.length != 3) {
            return List.of();
        }
        Enchantment ench = GameRegistries.enchantments().get(NamespacedKey.minecraft(args[1].toLowerCase(Locale.ROOT)));
        int max = ench == null ? 1 : ench.getMaxLevel();
        List<String> levels = new ArrayList<>();
        for (int level = 1; level <= max; level++) {
            levels.add(String.valueOf(level));
        }
        return SubcommandHandler.matching(levels, args, 2);
    }

    private static Collection<String> suggestAttribute(String[] args, String action) {
        if (args.length == 2) {
            return SubcommandHandler.matching(List.of("add", "remove"), args, 1);
        }
        if (args.length == 3) {
            return SubcommandHandler.matching(Registry.ATTRIBUTE.stream().map(a -> a.getKey().getKey()).toList(), args, 2);
        }
        if (!action.equals("add")) {
            return List.of();
        }
        if (args.length == 5) {
            return SubcommandHandler.matching(SLOT_GROUPS, args, 4);
        }
        if (args.length == 6) {
            return SubcommandHandler.matching(Arrays.stream(AttributeModifier.Operation.values()).map(o -> o.name().toLowerCase(Locale.ROOT)).toList(), args, 5);
        }
        return List.of();
    }

    private List<String> lineNumbers() {
        List<String> lines = new ArrayList<>();
        for (int line = 0; line < loreLines; line++) {
            lines.add(String.valueOf(line));
        }
        return lines;
    }

    @Override
    public String permission() {
        return PERMISSION;
    }

    @Override
    public boolean allowConsole() {
        return false;
    }
}
