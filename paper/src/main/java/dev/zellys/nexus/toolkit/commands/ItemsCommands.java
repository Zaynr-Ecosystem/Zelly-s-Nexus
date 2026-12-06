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
import dev.zellys.nexus.toolkit.commands.items.AnvilCommand;
import dev.zellys.nexus.toolkit.commands.items.BookCommand;
import dev.zellys.nexus.toolkit.commands.items.BreakCommand;
import dev.zellys.nexus.toolkit.commands.items.ClearInventoryCommand;
import dev.zellys.nexus.toolkit.commands.items.CondenseCommand;
import dev.zellys.nexus.toolkit.commands.items.DisposalCommand;
import dev.zellys.nexus.toolkit.commands.items.EditSignCommand;
import dev.zellys.nexus.toolkit.commands.items.EnderChestCommand;
import dev.zellys.nexus.toolkit.commands.items.HatCommand;
import dev.zellys.nexus.toolkit.commands.items.ItemCommand;
import dev.zellys.nexus.toolkit.commands.items.ItemDbCommand;
import dev.zellys.nexus.toolkit.commands.items.MoreCommand;
import dev.zellys.nexus.toolkit.commands.items.PowerToolCommand;
import dev.zellys.nexus.toolkit.commands.items.RepairCommand;
import dev.zellys.nexus.toolkit.commands.items.SkullCommand;
import dev.zellys.nexus.toolkit.commands.items.SpawnerCommand;
import dev.zellys.nexus.toolkit.commands.items.UnlimitedCommand;
import dev.zellys.nexus.toolkit.commands.items.WorkbenchCommand;
import java.util.Set;

public final class ItemsCommands extends DomainCommands {

    private static final Set<String> OPEN = Set.of("itemdb");

    public ItemsCommands(ZellysNexus plugin, ToolkitData data) {
        this(plugin, data, plugin != null ? plugin.translator() : new Translator("en"));
    }

    public ItemsCommands(ZellysNexus plugin, ToolkitData data, Translator translator) {
        super(plugin, data, translator, "items");
        registerHandlers();
        declarePermissions(OPEN);
    }

    public SubcommandHandler workbenchHandler() { return handler("workbench"); }
    public SubcommandHandler enderchestHandler() { return handler("enderchest"); }
    public SubcommandHandler hatHandler() { return handler("hat"); }
    public SubcommandHandler powertoolHandler() { return handler("powertool"); }

    @Override
    protected java.util.List<String> legacyNodes(String action) {
        // old per-station nodes keep working for "table"
        return action.equals("table")
                ? java.util.List.of("zn.toolkit.grindstone", "zn.toolkit.smithingtable", "zn.toolkit.loom",
                        "zn.toolkit.stonecutter", "zn.toolkit.cartographytable")
                : action.equals("powertool") ? java.util.List.of("zn.toolkit.powertoollist", "zn.toolkit.powertooltoggle")
                : java.util.List.of();
    }

    private void registerHandlers() {
        register(new AnvilCommand(this, data));
        register(new dev.zellys.nexus.toolkit.commands.items.TableCommand(this, data));
        register(new WorkbenchCommand(this, data));
        register(new EnderChestCommand(this, data));
        register(new DisposalCommand(this, data));
        register(new HatCommand(this, data));
        register(new BreakCommand(this, data));
        register(new ClearInventoryCommand(this, data));
        register(new CondenseCommand(this, data));
        register(new EditSignCommand(this, data));
        register(new BookCommand(this, data));
        register(new ItemCommand(this, data));
        register(new ItemDbCommand(this, data));
        register(new MoreCommand(this, data));
        register(new PowerToolCommand(this, data));
        register(new RepairCommand(this, data));
        register(new SkullCommand(this, data));
        register(new SpawnerCommand(this, data));
        register(new UnlimitedCommand(this, data));
    }
}
