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
package dev.zellys.nexus.tab;

import dev.zellys.nexus.ZellysNexus;
import dev.zellys.nexus.command.SubcommandHandler;
import dev.zellys.nexus.common.translation.TranslationKey;
import dev.zellys.nexus.text.Messages;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import org.bukkit.entity.Player;

public final class SidebarCommand implements SubcommandHandler {
    public static final String PERMISSION = "zn.tab.sidebar";

    private final ZellysNexus plugin;
    private final HudService hud;

    public SidebarCommand(ZellysNexus plugin, HudService hud) {
        this.plugin = plugin;
        this.hud = hud;
    }

    @Override
    public void execute(CommandSourceStack source, String[] args) {
        if (!(source.getSender() instanceof Player player)) {
            Messages.send(source.getSender(), plugin.translator(), TranslationKey.CMD_PLAYER_ONLY);
            return;
        }
        if (!HudService.sidebarSupported()) {
            Messages.send(player, plugin.translator(), TranslationKey.HUD_UNSUPPORTED);
            return;
        }
        boolean shown = hud.toggle(player);
        Messages.send(player, plugin.translator(), shown ? TranslationKey.HUD_TOGGLED_ON : TranslationKey.HUD_TOGGLED_OFF);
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
