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
package dev.zellys.nexus.toolkit.commands.items;

import org.bukkit.entity.Player;
import org.bukkit.inventory.MenuType;
import org.bukkit.inventory.view.builder.LocationInventoryViewBuilder;

/** Opens a portable workstation (anvil, loom...) at the player's feet without needing a real block nearby. */
final class VirtualMenus {
    private VirtualMenus() {
    }

    static void open(Player player, MenuType.Typed<?, ? extends LocationInventoryViewBuilder<?>> type) {
        player.openInventory(type.builder().location(player.getLocation()).checkReachable(false).build(player));
    }
}
