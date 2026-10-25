/*
 * Copyright (c) 2026 Zar
 *
 * This file is part of Zelly's Nexus <https://github.com/Zaynr-Ecosystem/Zelly-s-Nexus>.
 *
 * Zelly's Nexus is licensed under the PolyForm Noncommercial License 1.0.0,
 * plus this project's additional terms. Both are included in full in the
 * LICENSE file at the root of this repository.
 */
package dev.zellys.nexus.itemedit;

import dev.zellys.nexus.common.dialog.DialogPalette;
import dev.zellys.nexus.common.translation.TranslationKey;
import dev.zellys.nexus.common.translation.Translator;
import dev.zellys.nexus.thread.ThreadRouter;
import dev.zellys.nexus.text.Messages;
import dev.zellys.nexus.command.SubcommandHandler;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextColor;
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

final class ItemEditSubcommand implements SubcommandHandler {
    static final String PERMISSION = "zn.itemedit.admin";
    static final String LEGACY_PERMISSION = "zellysnexus.itemedit";
    private static final List<String> SUBCOMMANDS = List.of("menu", "import", "storage", "serveritem", "rename", "lore", "enchant", "unbreakable", "attribute", "custommodeldata", "flags", "info");
    private static final List<String> SLOT_GROUPS = List.of("any", "mainhand", "offhand", "hand", "feet", "legs", "chest", "head", "armor", "body");
    private final dev.zellys.nexus.ZellysNexus plugin;
    private final Supplier<Translator> translators;
    private final ItemStorage storage;
    private final dev.zellys.nexus.dialog.DialogManager dialogs;
    private final int loreLines;

    ItemEditSubcommand(dev.zellys.nexus.ZellysNexus plugin, Supplier<Translator> translators, ItemStorage storage, dev.zellys.nexus.dialog.DialogManager dialogs, int loreLines) {
        this.plugin = plugin;
        this.translators = translators;
        this.storage = storage;
        this.dialogs = dialogs;
        this.loreLines = loreLines;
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
                dev.zellys.nexus.menu.MenuOpener.openItemEditorMenu(plugin, player, null, dev.zellys.nexus.dialog.DialogOrigin.ROOT_MENU);
            } else if (dialogs != null && dialogs.useDialogs()) {
                ItemEditor.show(translator, player);
            } else {
                player.sendMessage(Messages.of(translator, TranslationKey.ITEMEDIT_USAGE));
            }
            return;
        }

        String sub = args[0].toLowerCase(Locale.ROOT);

        if (sub.equals("import")) {
            if (args.length != 2) {
                player.sendMessage(Messages.of(translator, TranslationKey.ITEMEDIT_USAGE));
                return;
            }
            try {
                byte[] bytes = Base64.getDecoder().decode(args[1]);
                ItemStack imported = ItemStack.deserializeBytes(bytes);
                player.getInventory().addItem(imported);
                player.sendMessage(Messages.of(translator, TranslationKey.ITEMEDIT_IMPORTED));
            } catch (Exception e) {
                player.sendMessage(Messages.of(translator, TranslationKey.ITEMEDIT_IMPORT_FAIL));
            }
            return;
        }

        if (sub.equals("storage")) {
            if (args.length < 2) {
                player.sendMessage(Messages.of(translator, TranslationKey.ITEMEDIT_USAGE));
                return;
            }
            String action = args[1].toLowerCase(Locale.ROOT);
            if (action.equals("list")) {
                Set<String> keys = storage.list();
                if (keys.isEmpty()) {
                    player.sendMessage(Messages.of(translator, TranslationKey.ITEMEDIT_STORAGE_EMPTY));
                } else {
                    player.sendMessage(Messages.of(translator, TranslationKey.ITEMEDIT_STORAGE_LIST, String.join(", ", keys)));
                }
                return;
            }
            if (args.length < 3) {
                player.sendMessage(Messages.of(translator, TranslationKey.ITEMEDIT_USAGE));
                return;
            }
            String key = args[2];
            switch (action) {
                case "save":
                    ItemStack hand = player.getInventory().getItemInMainHand();
                    if (hand.getType().isAir()) {
                        player.sendMessage(Messages.of(translator, TranslationKey.ITEMEDIT_NO_ITEM));
                        return;
                    }
                    storage.save(key, hand);
                    player.sendMessage(Messages.of(translator, TranslationKey.ITEMEDIT_STORAGE_SAVED, key));
                    break;
                case "get":
                    ItemStack retrieved = storage.get(key);
                    if (retrieved == null) {
                        player.sendMessage(Messages.of(translator, TranslationKey.ITEMEDIT_STORAGE_NOT_FOUND, key));
                    } else {
                        player.getInventory().addItem(retrieved);
                        player.sendMessage(Messages.of(translator, TranslationKey.ITEMEDIT_STORAGE_LOADED, key));
                    }
                    break;
                case "delete":
                    if (storage.delete(key)) {
                        player.sendMessage(Messages.of(translator, TranslationKey.ITEMEDIT_STORAGE_DELETED, key));
                    } else {
                        player.sendMessage(Messages.of(translator, TranslationKey.ITEMEDIT_STORAGE_NOT_FOUND, key));
                    }
                    break;
                default:
                    player.sendMessage(Messages.of(translator, TranslationKey.ITEMEDIT_USAGE));
                    break;
            }
            return;
        }

        if (sub.equals("serveritem")) {
            if (args.length < 3) {
                player.sendMessage(Messages.of(translator, TranslationKey.ITEMEDIT_USAGE));
                return;
            }
            String action = args[1].toLowerCase(Locale.ROOT);
            String key = args[2];
            if (action.equals("create")) {
                ItemStack hand = player.getInventory().getItemInMainHand();
                if (hand.getType().isAir()) {
                    player.sendMessage(Messages.of(translator, TranslationKey.ITEMEDIT_NO_ITEM));
                    return;
                }
                storage.save(key, hand);
                player.sendMessage(Messages.of(translator, TranslationKey.ITEMEDIT_SERVER_CREATED, key));
            } else if (action.equals("give")) {
                ItemStack retrieved = storage.get(key);
                if (retrieved == null) {
                    player.sendMessage(Messages.of(translator, TranslationKey.ITEMEDIT_STORAGE_NOT_FOUND, key));
                    return;
                }
                Player target = player;
                if (args.length >= 4) {
                    target = player.getServer().getPlayerExact(args[3]);
                    if (target == null) {
                        player.sendMessage(Messages.of(translator, TranslationKey.TOOLKIT_PLAYER_OFFLINE));
                        return;
                    }
                }
                int amount = 1;
                if (args.length >= 5) {
                    try {
                        amount = Integer.parseInt(args[4]);
                    } catch (NumberFormatException e) {
                        player.sendMessage(Messages.of(translator, TranslationKey.ITEMEDIT_USAGE));
                        return;
                    }
                }
                retrieved.setAmount(amount);
                Player receiver = target;
                ThreadRouter.owner(org.bukkit.plugin.java.JavaPlugin.getPlugin(dev.zellys.nexus.ZellysNexus.class), receiver,
                        () -> receiver.getInventory().addItem(retrieved));
                player.sendMessage(Messages.of(translator, TranslationKey.ITEMEDIT_SERVER_GIVEN, key, target.getName()));
            } else {
                player.sendMessage(Messages.of(translator, TranslationKey.ITEMEDIT_USAGE));
            }
            return;
        }

        ItemStack item = player.getInventory().getItemInMainHand();
        if (item.getType().isAir()) {
            player.sendMessage(Messages.of(translator, TranslationKey.ITEMEDIT_NO_ITEM));
            return;
        }
        ItemMeta meta = item.getItemMeta();
        if (meta == null) {
            return;
        }

        switch (sub) {
            case "rename":
                if (args.length < 2) {
                    player.sendMessage(Messages.of(translator, TranslationKey.ITEMEDIT_USAGE));
                    return;
                }
                String name = String.join(" ", Arrays.copyOfRange(args, 1, args.length));
                meta.displayName(Component.text(name, TextColor.color(DialogPalette.TEXT_WHITE)));
                item.setItemMeta(meta);
                player.sendMessage(Messages.of(translator, TranslationKey.ITEMEDIT_RENAMED));
                break;

            case "lore":
                if (args.length < 2) {
                    player.sendMessage(Messages.of(translator, TranslationKey.ITEMEDIT_USAGE));
                    return;
                }
                String loreAction = args[1].toLowerCase(Locale.ROOT);
                if (loreAction.equals("clear")) {
                    meta.lore(null);
                    item.setItemMeta(meta);
                    player.sendMessage(Messages.of(translator, TranslationKey.ITEMEDIT_LORE_CLEARED));
                } else if (loreAction.equals("add") || loreAction.equals("set")) {
                    boolean add = loreAction.equals("add");
                    if (args.length < (add ? 3 : 4)) {
                        player.sendMessage(Messages.of(translator, TranslationKey.ITEMEDIT_USAGE));
                        return;
                    }
                    int line;
                    try {
                        line = add ? (meta.lore() == null ? 0 : meta.lore().size()) : Integer.parseInt(args[2]);
                    } catch (NumberFormatException e) {
                        player.sendMessage(Messages.of(translator, TranslationKey.ITEMEDIT_USAGE));
                        return;
                    }
                    String text = String.join(" ", Arrays.copyOfRange(args, add ? 2 : 3, args.length));
                    List<Component> lore = placeLore(meta.lore(), line, Component.text(text, TextColor.color(DialogPalette.TEXT_GRAY)), loreLines);
                    if (lore == null) {
                        player.sendMessage(Messages.of(translator, TranslationKey.ITEMEDIT_LORE_LIMIT, loreLines, loreLines - 1));
                        return;
                    }
                    meta.lore(lore);
                    item.setItemMeta(meta);
                    player.sendMessage(Messages.of(translator, TranslationKey.ITEMEDIT_LORE_SET));
                } else {
                    player.sendMessage(Messages.of(translator, TranslationKey.ITEMEDIT_USAGE));
                }
                break;

            case "enchant":
                if (args.length < 3) {
                    player.sendMessage(Messages.of(translator, TranslationKey.ITEMEDIT_USAGE));
                    return;
                }
                try {
                    String enchName = args[1].toLowerCase(Locale.ROOT);
                    Enchantment ench = Registry.ENCHANTMENT.get(NamespacedKey.minecraft(enchName));
                    if (ench == null) {
                        player.sendMessage(Messages.of(translator, TranslationKey.ITEMEDIT_ENCHANT_INVALID, args[1]));
                        return;
                    }
                    int level = Integer.parseInt(args[2]);
                    meta.addEnchant(ench, level, true);
                    item.setItemMeta(meta);
                    player.sendMessage(Messages.of(translator, TranslationKey.ITEMEDIT_ENCHANTED, ench.getKey().getKey(), level));
                } catch (Exception e) {
                    player.sendMessage(Messages.of(translator, TranslationKey.ITEMEDIT_ENCHANT_INVALID, args[1]));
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
                    player.sendMessage(Messages.of(translator, TranslationKey.ITEMEDIT_UNBREAKABLE_ON));
                } else {
                    player.sendMessage(Messages.of(translator, TranslationKey.ITEMEDIT_UNBREAKABLE_OFF));
                }
                break;

            case "attribute":
                if (args.length < 3) {
                    player.sendMessage(Messages.of(translator, TranslationKey.ITEMEDIT_USAGE));
                    return;
                }
                String attrAction = args[1].toLowerCase(Locale.ROOT);
                if (attrAction.equals("remove")) {
                    try {
                        Attribute attr = Registry.ATTRIBUTE.get(NamespacedKey.minecraft(args[2].toLowerCase(Locale.ROOT)));
                        if (attr == null) {
                            player.sendMessage(Messages.of(translator, TranslationKey.ITEMEDIT_ATTRIBUTE_INVALID, args[2]));
                            return;
                        }
                        meta.removeAttributeModifier(attr);
                        item.setItemMeta(meta);
                        player.sendMessage(Messages.of(translator, TranslationKey.ITEMEDIT_ATTRIBUTE_REMOVED, args[2]));
                    } catch (Exception e) {
                        player.sendMessage(Messages.of(translator, TranslationKey.ITEMEDIT_ATTRIBUTE_INVALID, args[2]));
                    }
                } else if (attrAction.equals("add")) {
                    if (args.length < 4) {
                        player.sendMessage(Messages.of(translator, TranslationKey.ITEMEDIT_USAGE));
                        return;
                    }
                    try {
                        Attribute attr = Registry.ATTRIBUTE.get(NamespacedKey.minecraft(args[2].toLowerCase(Locale.ROOT)));
                        if (attr == null) {
                            player.sendMessage(Messages.of(translator, TranslationKey.ITEMEDIT_ATTRIBUTE_INVALID, args[2]));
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
                        player.sendMessage(Messages.of(translator, TranslationKey.ITEMEDIT_ATTRIBUTE_ADDED, args[2]));
                    } catch (Exception e) {
                        player.sendMessage(Messages.of(translator, TranslationKey.ITEMEDIT_ATTRIBUTE_INVALID, args[2]));
                    }
                } else {
                    player.sendMessage(Messages.of(translator, TranslationKey.ITEMEDIT_USAGE));
                }
                break;

            case "custommodeldata":
                if (args.length < 2) {
                    player.sendMessage(Messages.of(translator, TranslationKey.ITEMEDIT_USAGE));
                    return;
                }
                try {
                    int cmd = Integer.parseInt(args[1]);
                    meta.setCustomModelData(cmd);
                    item.setItemMeta(meta);
                    player.sendMessage(Messages.of(translator, TranslationKey.ITEMEDIT_MODEL_SET, cmd));
                } catch (NumberFormatException e) {
                    player.sendMessage(Messages.of(translator, TranslationKey.ITEMEDIT_USAGE));
                }
                break;

            case "flags":
                if (args.length < 2) {
                    player.sendMessage(Messages.of(translator, TranslationKey.ITEMEDIT_USAGE));
                    return;
                }
                String flagAction = args[1].toLowerCase(Locale.ROOT);
                if (flagAction.equals("clear")) {
                    meta.removeItemFlags(meta.getItemFlags().toArray(new ItemFlag[0]));
                    item.setItemMeta(meta);
                    player.sendMessage(Messages.of(translator, TranslationKey.ITEMEDIT_FLAGS_CLEARED));
                } else if (flagAction.equals("add") || flagAction.equals("remove")) {
                    if (args.length < 3) {
                        player.sendMessage(Messages.of(translator, TranslationKey.ITEMEDIT_USAGE));
                        return;
                    }
                    try {
                        ItemFlag flag = ItemFlag.valueOf(args[2].toUpperCase(Locale.ROOT));
                        if (flagAction.equals("add")) {
                            meta.addItemFlags(flag);
                            item.setItemMeta(meta);
                            player.sendMessage(Messages.of(translator, TranslationKey.ITEMEDIT_FLAGS_ADDED, flag.name()));
                        } else {
                            meta.removeItemFlags(flag);
                            item.setItemMeta(meta);
                            player.sendMessage(Messages.of(translator, TranslationKey.ITEMEDIT_FLAGS_REMOVED, flag.name()));
                        }
                    } catch (IllegalArgumentException e) {
                        player.sendMessage(Messages.of(translator, TranslationKey.ITEMEDIT_USAGE));
                    }
                } else {
                    player.sendMessage(Messages.of(translator, TranslationKey.ITEMEDIT_USAGE));
                }
                break;

            case "info":
                player.sendMessage(Messages.of(translator, TranslationKey.ITEMEDIT_INFO, item.getType().name()));
                if (meta.hasCustomModelData()) {
                    player.sendMessage(Messages.of(translator, TranslationKey.ITEMEDIT_INFO_MODEL, meta.getCustomModelData()));
                }
                player.sendMessage(Messages.of(translator, TranslationKey.ITEMEDIT_INFO_FLAGS, meta.getItemFlags()));
                player.sendMessage(Messages.of(translator, TranslationKey.ITEMEDIT_INFO_ENCHANTS, meta.getEnchants().keySet().stream().map(e -> e.getKey().getKey()).toList()));
                break;

            default:
                player.sendMessage(Messages.of(translator, TranslationKey.ITEMEDIT_USAGE));
                break;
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
                    ? SubcommandHandler.matching(Registry.ENCHANTMENT.stream().map(e -> e.getKey().getKey()).toList(), args, 1)
                    : suggestLevels(args);
            case "unbreakable" -> SubcommandHandler.matching(List.of("true", "false"), args, 1);
            case "attribute" -> suggestAttribute(args, action);
            case "flags" -> args.length == 2
                    ? SubcommandHandler.matching(List.of("add", "remove", "clear"), args, 1)
                    : (action.equals("add") || action.equals("remove")
                            ? SubcommandHandler.matching(Arrays.stream(ItemFlag.values()).map(f -> f.name().toLowerCase(Locale.ROOT)).toList(), args, 2)
                            : List.of());
            default -> List.of();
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
        Enchantment ench = Registry.ENCHANTMENT.get(NamespacedKey.minecraft(args[1].toLowerCase(Locale.ROOT)));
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
