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

import java.util.Map;
import net.kyori.adventure.key.Key;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.object.ObjectContents;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/** Item pictures and player heads inside vanilla dialog button labels. */
public final class DialogSprites {
    /** Pixels a picture and the space after it add to a label. */
    public static final int WIDTH = 12;
    /** First protocol with object text components (1.21.9). */
    public static final int DEFAULT_MIN_PROTOCOL = 773;
    /** First protocol where item textures have their own atlas (1.21.11); older ones keep them with the blocks. */
    static final int ITEMS_ATLAS_PROTOCOL = 774;
    private static final Key BLOCKS = Key.key("minecraft", "blocks");
    private static final Key ITEMS = Key.key("minecraft", "items");

    /** Icon item to texture. Items without a flat texture use a stand-in; unlisted items draw no picture. */
    static final Map<String, String> TEXTURES = Map.ofEntries(
        Map.entry("minecraft:spectral_arrow", "item/spectral_arrow"),
        Map.entry("minecraft:arrow", "item/arrow"),
        Map.entry("minecraft:anvil", "block/anvil_top"),
        Map.entry("minecraft:armor_stand", "item/armor_stand"),
        Map.entry("minecraft:barrier", "item/barrier"),
        Map.entry("minecraft:bedrock", "block/bedrock"),
        Map.entry("minecraft:bell", "item/bell"),
        Map.entry("minecraft:book", "item/book"),
        Map.entry("minecraft:bundle", "item/bundle"),
        Map.entry("minecraft:chain_command_block", "block/chain_command_block_front"),
        Map.entry("minecraft:chest", "block/barrel_side"),
        Map.entry("minecraft:clock", "item/clock_00"),
        Map.entry("minecraft:command_block", "block/command_block_front"),
        Map.entry("minecraft:comparator", "item/comparator"),
        Map.entry("minecraft:compass", "item/compass_00"),
        Map.entry("minecraft:crafting_table", "block/crafting_table_front"),
        Map.entry("minecraft:cyan_dye", "item/cyan_dye"),
        Map.entry("minecraft:diamond_pickaxe", "item/diamond_pickaxe"),
        Map.entry("minecraft:emerald", "item/emerald"),
        Map.entry("minecraft:enchanted_book", "item/enchanted_book"),
        Map.entry("minecraft:ender_eye", "item/ender_eye"),
        Map.entry("minecraft:ender_pearl", "item/ender_pearl"),
        Map.entry("minecraft:experience_bottle", "item/experience_bottle"),
        Map.entry("minecraft:feather", "item/feather"),
        Map.entry("minecraft:filled_map", "item/filled_map"),
        Map.entry("minecraft:glass_bottle", "item/glass_bottle"),
        Map.entry("minecraft:glowstone_dust", "item/glowstone_dust"),
        Map.entry("minecraft:goat_horn", "item/goat_horn"),
        Map.entry("minecraft:gold_ingot", "item/gold_ingot"),
        Map.entry("minecraft:gold_nugget", "item/gold_nugget"),
        Map.entry("minecraft:golden_apple", "item/golden_apple"),
        Map.entry("minecraft:grass_block", "block/grass_block_side"),
        Map.entry("minecraft:gray_dye", "item/gray_dye"),
        Map.entry("minecraft:hopper", "item/hopper"),
        Map.entry("minecraft:iron_bars", "block/iron_bars"),
        Map.entry("minecraft:iron_chestplate", "item/iron_chestplate"),
        Map.entry("minecraft:iron_door", "item/iron_door"),
        Map.entry("minecraft:iron_pickaxe", "item/iron_pickaxe"),
        Map.entry("minecraft:iron_sword", "item/iron_sword"),
        Map.entry("minecraft:item_frame", "item/item_frame"),
        Map.entry("minecraft:knowledge_book", "item/knowledge_book"),
        Map.entry("minecraft:lava_bucket", "item/lava_bucket"),
        Map.entry("minecraft:lead", "item/lead"),
        Map.entry("minecraft:leather_boots", "item/leather_boots"),
        Map.entry("minecraft:leather_chestplate", "item/leather_chestplate"),
        Map.entry("minecraft:leather_helmet", "item/leather_helmet"),
        Map.entry("minecraft:lime_dye", "item/lime_dye"),
        Map.entry("minecraft:mace", "item/mace"),
        Map.entry("minecraft:name_tag", "item/name_tag"),
        Map.entry("minecraft:nether_star", "item/nether_star"),
        Map.entry("minecraft:note_block", "block/note_block"),
        Map.entry("minecraft:oak_door", "item/oak_door"),
        Map.entry("minecraft:oak_sign", "item/oak_sign"),
        Map.entry("minecraft:painting", "item/painting"),
        Map.entry("minecraft:paper", "item/paper"),
        Map.entry("minecraft:player_head", "item/name_tag"),
        Map.entry("minecraft:recovery_compass", "item/recovery_compass_00"),
        Map.entry("minecraft:red_bed", "block/red_wool"),
        Map.entry("minecraft:red_dye", "item/red_dye"),
        Map.entry("minecraft:redstone", "item/redstone"),
        Map.entry("minecraft:redstone_block", "block/redstone_block"),
        Map.entry("minecraft:repeater", "item/repeater"),
        Map.entry("minecraft:shears", "item/shears"),
        Map.entry("minecraft:shield", "item/iron_chestplate"),
        Map.entry("minecraft:slime_ball", "item/slime_ball"),
        Map.entry("minecraft:spyglass", "item/spyglass"),
        Map.entry("minecraft:string", "item/string"),
        Map.entry("minecraft:tnt", "block/tnt_side"),
        Map.entry("minecraft:totem_of_undying", "item/totem_of_undying"),
        Map.entry("minecraft:tripwire_hook", "block/tripwire_hook"),
        Map.entry("minecraft:water_bucket", "item/water_bucket"),
        Map.entry("minecraft:white_banner", "block/white_wool"),
        Map.entry("minecraft:writable_book", "item/writable_book")
    );

    private DialogSprites() {
    }

    /** The client protocol when ViaVersion knows it, else -1: the player runs the server version. */
    private static int protocol(Plugin plugin, Player player) {
        return plugin.getServer().getPluginManager().isPluginEnabled("ViaVersion")
            ? LegacyClients.protocol(player.getUniqueId()) : -1;
    }

    static boolean supports(int protocol, int minimum) {
        return protocol <= 0 || protocol >= minimum;
    }

    static @Nullable Component sprite(@NotNull String itemId, int protocol) {
        String texture = TEXTURES.get(itemId);
        if (texture == null) {
            return null;
        }
        boolean blocks = texture.startsWith("block/") || (protocol > 0 && protocol < ITEMS_ATLAS_PROTOCOL);
        return Component.object(ObjectContents.sprite(blocks ? BLOCKS : ITEMS, Key.key("minecraft", texture)));
    }

    /** The player name of a {@code player_*} button, null for any other button. */
    static @Nullable String headName(@NotNull String buttonId, @NotNull Component label) {
        if (!buttonId.startsWith("player_") || buttonId.equals("player_actions")) {
            return null;
        }
        for (String word : PlainTextComponentSerializer.plainText().serialize(label).split("\\s+")) {
            if (word.matches("[A-Za-z0-9_]{3,16}")) {
                return word;
            }
        }
        return null;
    }

    /** The label with its picture in front, or unchanged when pictures are off or the client cannot draw them. */
    public static @NotNull Component decorate(@NotNull Plugin plugin, @NotNull Player player, @NotNull DialogButton button,
                                              @NotNull String itemId, @NotNull Component label) {
        if (!plugin.getConfig().getBoolean("dialog.sprites", true)) {
            return label;
        }
        int protocol = protocol(plugin, player);
        if (!supports(protocol, DialogWidth.setting(plugin, "dialog.sprite_min_protocol", DEFAULT_MIN_PROTOCOL))) {
            return label;
        }
        String head = plugin.getConfig().getBoolean("dialog.sprite_heads", true) ? headName(button.id(), button.label()) : null;
        Component picture = head != null ? Component.object(ObjectContents.playerHead(head)) : sprite(itemId, protocol);
        if (picture == null) {
            return label;
        }
        return Component.empty().append(picture.color(NamedTextColor.WHITE)).append(Component.space()).append(label);
    }

    public static boolean decorated(@NotNull Component label) {
        return !label.children().isEmpty() && label.children().get(0) instanceof net.kyori.adventure.text.ObjectComponent;
    }
}
