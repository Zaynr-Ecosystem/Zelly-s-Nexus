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
import dev.zellys.nexus.toolkit.commands.kits.CreateKitCommand;
import dev.zellys.nexus.toolkit.commands.kits.DelKitCommand;
import dev.zellys.nexus.toolkit.commands.kits.KitCommand;
import dev.zellys.nexus.toolkit.commands.kits.KitResetCommand;
import dev.zellys.nexus.toolkit.commands.kits.KitsCommand;
import dev.zellys.nexus.toolkit.commands.kits.ShowKitCommand;
import java.util.Set;

public final class KitCommands extends DomainCommands {

    public KitCommands(ZellysNexus plugin, ToolkitData data) {
        this(plugin, data, plugin != null ? plugin.translator() : new Translator("en"));
    }

    public KitCommands(ZellysNexus plugin, ToolkitData data, Translator translator) {
        super(plugin, data, translator, "kit");
        registerHandlers();
        declarePermissions(Set.of("kit", "kits", "showkit"));
    }

    public SubcommandHandler kitHandler() {
        return handler("kit");
    }

    public SubcommandHandler kitsHandler() {
        return handler("kits");
    }

    private void registerHandlers() {
        register(new KitCommand(this, data));
        register(new KitsCommand(this, data));
        register(new ShowKitCommand(this, data));
        register(new CreateKitCommand(this, data));
        register(new DelKitCommand(this, data));
        register(new KitResetCommand(this, data));
    }
}
