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
package dev.zellys.nexus.toolkit.commands;

import dev.zellys.nexus.ZellysNexus;
import dev.zellys.nexus.common.translation.Translator;
import dev.zellys.nexus.toolkit.ToolkitData;
import dev.zellys.nexus.toolkit.commands.moderation.BanCommand;
import dev.zellys.nexus.toolkit.commands.moderation.BanIpCommand;
import dev.zellys.nexus.toolkit.commands.moderation.BurnCommand;
import dev.zellys.nexus.toolkit.commands.moderation.DelJailCommand;
import dev.zellys.nexus.toolkit.commands.moderation.ExtinguishCommand;
import dev.zellys.nexus.toolkit.commands.moderation.JailedPlayersCommand;
import dev.zellys.nexus.toolkit.commands.moderation.JailCommand;
import dev.zellys.nexus.toolkit.commands.moderation.JailsCommand;
import dev.zellys.nexus.toolkit.commands.moderation.KickallCommand;
import dev.zellys.nexus.toolkit.commands.moderation.KickCommand;
import dev.zellys.nexus.toolkit.commands.moderation.KillCommand;
import dev.zellys.nexus.toolkit.commands.moderation.LightningCommand;
import dev.zellys.nexus.toolkit.commands.moderation.MuteCommand;
import dev.zellys.nexus.toolkit.commands.moderation.NukeCommand;
import dev.zellys.nexus.toolkit.commands.moderation.RemoveEntitiesCommand;
import dev.zellys.nexus.toolkit.commands.moderation.SetJailCommand;
import dev.zellys.nexus.toolkit.commands.moderation.SudoCommand;
import dev.zellys.nexus.toolkit.commands.moderation.SuspendCommand;
import dev.zellys.nexus.toolkit.commands.moderation.TempbanCommand;
import dev.zellys.nexus.toolkit.commands.moderation.TempbanIpCommand;
import dev.zellys.nexus.toolkit.commands.moderation.ToggleJailCommand;
import dev.zellys.nexus.toolkit.commands.moderation.UnbanCommand;
import dev.zellys.nexus.toolkit.commands.moderation.UnbanIpCommand;
import dev.zellys.nexus.toolkit.commands.moderation.UnjailCommand;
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

    private final int burnTicks;

    public ModerationCommands(ZellysNexus plugin, ToolkitData data) {
        this(plugin, data, plugin != null ? plugin.translator() : new Translator("en"));
    }

    public ModerationCommands(ZellysNexus plugin, ToolkitData data, Translator translator) {
        this(plugin, data, translator, DEFAULT_BURN_TICKS);
    }

    public ModerationCommands(ZellysNexus plugin, ToolkitData data, Translator translator, int burnTicks) {
        super(plugin, data, translator, "moderation");
        this.burnTicks = burnTicks;
        registerHandlers();
        declarePermissions(Set.of());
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
        register(new BanIpCommand(this, data));
        register(new TempbanCommand(this, data));
        register(new TempbanIpCommand(this, data));
        register(new UnbanCommand(this, data));
        register(new UnbanIpCommand(this, data));
        register(new SuspendCommand(this, data));
        register(new UnsuspendCommand(this, data));
        register(new BurnCommand(this, data));
        register(new DelJailCommand(this, data));
        register(new ExtinguishCommand(this, data));
        register(new JailedPlayersCommand(this, data));
        register(new JailCommand(this, data));
        register(new JailsCommand(this, data));
        register(new KickallCommand(this, data));
        register(new KickCommand(this, data));
        register(new KillCommand(this, data));
        register(new LightningCommand(this, data));
        register(new MuteCommand(this, data));
        register(new NukeCommand(this, data));
        register(new RemoveEntitiesCommand(this, data));
        register(new SetJailCommand(this, data));
        register(new SudoCommand(this, data));
        register(new ToggleJailCommand(this, data));
        register(new UnjailCommand(this, data));
        register(new UnmuteCommand(this, data));
        register(new dev.zellys.nexus.toolkit.commands.player.VanishCommand(this, data));
        register(new WhoisCommand(this, data));
        alias("ext", "extinguish");
    }
}
