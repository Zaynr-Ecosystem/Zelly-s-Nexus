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
import dev.zellys.nexus.command.SubcommandHandler;
import dev.zellys.nexus.common.translation.Translator;
import dev.zellys.nexus.toolkit.ToolkitData;
import dev.zellys.nexus.toolkit.commands.server.AntiochCommand;
import dev.zellys.nexus.toolkit.commands.server.BackupCommand;
import dev.zellys.nexus.toolkit.commands.server.BeezookaCommand;
import dev.zellys.nexus.toolkit.commands.server.BigTreeCommand;
import dev.zellys.nexus.toolkit.commands.server.BroadcastCommand;
import dev.zellys.nexus.toolkit.commands.server.BroadcastWorldCommand;
import dev.zellys.nexus.toolkit.commands.server.FireballCommand;
import dev.zellys.nexus.toolkit.commands.server.FireworkCommand;
import dev.zellys.nexus.toolkit.commands.server.GcCommand;
import dev.zellys.nexus.toolkit.commands.server.KittyCannonCommand;
import dev.zellys.nexus.toolkit.commands.server.MotdCommand;
import dev.zellys.nexus.toolkit.commands.server.RulesCommand;
import dev.zellys.nexus.toolkit.commands.server.SpawnMobCommand;
import dev.zellys.nexus.toolkit.commands.server.ThunderCommand;
import dev.zellys.nexus.toolkit.commands.server.TimeCommand;
import dev.zellys.nexus.toolkit.commands.server.TreeCommand;
import dev.zellys.nexus.toolkit.commands.server.WeatherCommand;
import java.util.Set;

public final class ServerCommands extends DomainCommands {

    private static final Set<String> OPEN = Set.of("motd", "rules");

    public ServerCommands(ZellysNexus plugin, ToolkitData data) {
        this(plugin, data, plugin != null ? plugin.translator() : new Translator("en"));
    }

    public ServerCommands(ZellysNexus plugin, ToolkitData data, Translator translator) {
        super(plugin, data, translator, "server");
        registerHandlers();
        declarePermissions(OPEN);
    }

    public SubcommandHandler timeHandler() {
        return handler("time");
    }

    public SubcommandHandler weatherHandler() {
        return handler("weather");
    }

    public SubcommandHandler broadcastHandler() {
        return handler("broadcast");
    }

    public SubcommandHandler motdHandler() {
        return handler("motd");
    }

    public SubcommandHandler rulesHandler() {
        return handler("rules");
    }

    private void registerHandlers() {
        register(new AntiochCommand(this, data));
        register(new BackupCommand(this, data));
        register(new BeezookaCommand(this, data));
        register(new BigTreeCommand(this, data));
        register(new BroadcastCommand(this, data));
        register(new BroadcastWorldCommand(this, data));
        register(new FireballCommand(this, data));
        register(new FireworkCommand(this, data));
        register(new GcCommand(this, data));
        register(new KittyCannonCommand(this, data));
        register(new MotdCommand(this, data));
        register(new RulesCommand(this, data));
        register(new SpawnMobCommand(this, data));
        register(new ThunderCommand(this, data));
        register(new TimeCommand(this, data));
        register(new TreeCommand(this, data));
        register(new WeatherCommand(this, data));
    }
}
