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
import dev.zellys.nexus.command.SubcommandHandler;
import dev.zellys.nexus.common.translation.Translator;
import dev.zellys.nexus.toolkit.ToolkitData;
import dev.zellys.nexus.toolkit.commands.server.BackupCommand;
import dev.zellys.nexus.toolkit.commands.server.BroadcastCommand;
import dev.zellys.nexus.toolkit.commands.server.BroadcastWorldCommand;
import dev.zellys.nexus.toolkit.commands.server.MotdCommand;
import dev.zellys.nexus.toolkit.commands.server.RulesCommand;
import dev.zellys.nexus.toolkit.commands.server.TimeCommand;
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
        register(new BackupCommand(this, data));
        register(new BroadcastCommand(this, data));
        register(new BroadcastWorldCommand(this, data));
        register(new MotdCommand(this, data));
        register(new RulesCommand(this, data));
        register(new TimeCommand(this, data));
        register(new WeatherCommand(this, data));
    }
}
