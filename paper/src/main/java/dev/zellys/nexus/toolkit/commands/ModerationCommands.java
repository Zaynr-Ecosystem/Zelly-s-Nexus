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
package dev.zellys.nexus.toolkit.commands;

import dev.zellys.nexus.ZellysNexus;
import dev.zellys.nexus.common.translation.Translator;
import dev.zellys.nexus.toolkit.ToolkitData;
import dev.zellys.nexus.toolkit.commands.moderation.BanCommand;
import dev.zellys.nexus.toolkit.commands.moderation.KickallCommand;
import dev.zellys.nexus.toolkit.commands.moderation.KickCommand;
import dev.zellys.nexus.toolkit.commands.moderation.MuteCommand;
import dev.zellys.nexus.toolkit.commands.moderation.NukeCommand;
import dev.zellys.nexus.toolkit.commands.moderation.RemoveEntitiesCommand;
import dev.zellys.nexus.toolkit.commands.moderation.SudoCommand;
import dev.zellys.nexus.toolkit.commands.moderation.SuspendCommand;
import dev.zellys.nexus.toolkit.commands.moderation.UnbanCommand;
import dev.zellys.nexus.toolkit.commands.moderation.UnmuteCommand;
import dev.zellys.nexus.toolkit.commands.moderation.UnsuspendCommand;
import dev.zellys.nexus.toolkit.commands.moderation.WhoisCommand;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

public final class ModerationCommands extends DomainCommands {

    private static final int DEFAULT_BURN_TICKS = 100;
    private static final Set<String> MOD_ACTIONS = Set.of(
            "kick", "kickall", "kill", "mute", "unmute", "jail", "unjail", "togglejail",
            "jails", "jailedplayers", "burn", "extinguish", "lightning", "whois",
            "ban", "banip", "tempban", "tempbanip", "unban", "unbanip", "nuke", "removeentities",
            "suspend", "unsuspend"
    );
    private static final Set<String> JAIL_FAMILY = Set.of("unjail", "togglejail", "jails", "jailedplayers");

    private volatile int burnTicks;
    private final dev.zellys.nexus.ban.BanService banService;

    public ModerationCommands(ZellysNexus plugin, ToolkitData data) {
        this(plugin, data, plugin != null ? plugin.translator() : new Translator("en"));
    }

    public ModerationCommands(ZellysNexus plugin, ToolkitData data, Translator translator) {
        this(plugin, data, translator, DEFAULT_BURN_TICKS, null);
    }

    public ModerationCommands(ZellysNexus plugin, ToolkitData data, Translator translator, int burnTicks) {
        this(plugin, data, translator, burnTicks, null);
    }

    public ModerationCommands(ZellysNexus plugin, ToolkitData data, Translator translator, int burnTicks, dev.zellys.nexus.ban.BanService banService) {
        super(plugin, data, translator, "moderation");
        this.burnTicks = burnTicks;
        this.banService = banService;
        registerHandlers();
        declarePermissions(Set.of());
    }

    public int burnTicks() {
        return burnTicks;
    }

    public void update(int burnTicks) {
        this.burnTicks = burnTicks;
    }

    public dev.zellys.nexus.ban.BanService banService() {
        return banService != null ? banService : (plugin != null ? plugin.bans() : null);
    }

    @Override
    protected List<String> legacyNodes(String action) {
        List<String> nodes = new ArrayList<>();
        if (MOD_ACTIONS.contains(action)) {
            nodes.add("zn.toolkit.mod");
        }
        if (action.equals("unmute")) {
            nodes.add("zn.moderation.mute");
        }
        if (JAIL_FAMILY.contains(action)) {
            nodes.add("zn.moderation.jail");
        }
        return nodes;
    }

    private void registerHandlers() {
        register(new BanCommand(this, data));
        register(new UnbanCommand(this, data));
        register(new SuspendCommand(this, data));
        register(new UnsuspendCommand(this, data));
        register(new KickallCommand(this, data));
        register(new KickCommand(this, data));
        register(new MuteCommand(this, data));
        register(new NukeCommand(this, data));
        register(new RemoveEntitiesCommand(this, data));
        register(new SudoCommand(this, data));
        register(new UnmuteCommand(this, data));
        register(new dev.zellys.nexus.toolkit.commands.player.VanishCommand(this, data));
        register(new WhoisCommand(this, data));
    }
}
