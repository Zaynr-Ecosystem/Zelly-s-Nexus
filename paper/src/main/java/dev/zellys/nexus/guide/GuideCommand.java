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
package dev.zellys.nexus.guide;

import dev.zellys.nexus.command.SubcommandHandler;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.entity.Player;

/** /zn guide [topic|number|done]. */
public final class GuideCommand implements SubcommandHandler {
    private final GuideService service;

    public GuideCommand(GuideService service) {
        this.service = service;
    }

    @Override
    public String permission() {
        return GuideService.PERMISSION;
    }

    @Override
    public boolean allowConsole() {
        return false;
    }

    @Override
    public void execute(CommandSourceStack source, String[] args) {
        if (!(source.getSender() instanceof Player player)) {
            return;
        }
        if (args.length == 0) {
            service.open(player, null);
            return;
        }
        if (args[0].equalsIgnoreCase("done")) {
            service.finish(player);
            return;
        }
        String topic = service.resolve(args[0]);
        if (topic == null) {
            player.sendMessage(Component.text("/zn guide [" + String.join("|", service.topics()) + "|done]", NamedTextColor.RED));
            return;
        }
        service.open(player, topic);
    }

    @Override
    public Collection<String> suggest(CommandSourceStack source, String[] args) {
        if (args.length > 1) {
            return List.of();
        }
        List<String> list = new ArrayList<>(service.topics());
        list.add("done");
        return list;
    }
}
