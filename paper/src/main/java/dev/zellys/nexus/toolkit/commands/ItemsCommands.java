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
import dev.zellys.nexus.toolkit.commands.items.AnvilCommand;
import dev.zellys.nexus.toolkit.commands.items.BookCommand;
import dev.zellys.nexus.toolkit.commands.items.BreakCommand;
import dev.zellys.nexus.toolkit.commands.items.CartographyTableCommand;
import dev.zellys.nexus.toolkit.commands.items.ClearInventoryCommand;
import dev.zellys.nexus.toolkit.commands.items.CondenseCommand;
import dev.zellys.nexus.toolkit.commands.items.DisposalCommand;
import dev.zellys.nexus.toolkit.commands.items.EditSignCommand;
import dev.zellys.nexus.toolkit.commands.items.EnderChestCommand;
import dev.zellys.nexus.toolkit.commands.items.GiveCommand;
import dev.zellys.nexus.toolkit.commands.items.GrindstoneCommand;
import dev.zellys.nexus.toolkit.commands.items.HatCommand;
import dev.zellys.nexus.toolkit.commands.items.ItemCommand;
import dev.zellys.nexus.toolkit.commands.items.ItemDbCommand;
import dev.zellys.nexus.toolkit.commands.items.ItemLoreCommand;
import dev.zellys.nexus.toolkit.commands.items.ItemNameCommand;
import dev.zellys.nexus.toolkit.commands.items.LoomCommand;
import dev.zellys.nexus.toolkit.commands.items.MoreCommand;
import dev.zellys.nexus.toolkit.commands.items.PowerToolCommand;
import dev.zellys.nexus.toolkit.commands.items.PowerToolListCommand;
import dev.zellys.nexus.toolkit.commands.items.PowerToolToggleCommand;
import dev.zellys.nexus.toolkit.commands.items.RecipeCommand;
import dev.zellys.nexus.toolkit.commands.items.RepairCommand;
import dev.zellys.nexus.toolkit.commands.items.SkullCommand;
import dev.zellys.nexus.toolkit.commands.items.SmithingTableCommand;
import dev.zellys.nexus.toolkit.commands.items.SpawnerCommand;
import dev.zellys.nexus.toolkit.commands.items.StonecutterCommand;
import dev.zellys.nexus.toolkit.commands.items.UnlimitedCommand;
import dev.zellys.nexus.toolkit.commands.items.WorkbenchCommand;
import java.util.Set;

public final class ItemsCommands extends DomainCommands {

    private static final Set<String> OPEN = Set.of("recipe", "itemdb");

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

    private void registerHandlers() {
        register(new AnvilCommand(this, data));
        register(new CartographyTableCommand(this, data));
        register(new GrindstoneCommand(this, data));
        register(new LoomCommand(this, data));
        register(new SmithingTableCommand(this, data));
        register(new StonecutterCommand(this, data));
        register(new WorkbenchCommand(this, data));
        register(new EnderChestCommand(this, data));
        register(new DisposalCommand(this, data));
        register(new HatCommand(this, data));
        register(new BreakCommand(this, data));
        register(new ClearInventoryCommand(this, data));
        register(new CondenseCommand(this, data));
        register(new EditSignCommand(this, data));
        register(new BookCommand(this, data));
        register(new GiveCommand(this, data));
        register(new ItemCommand(this, data));
        register(new ItemDbCommand(this, data));
        register(new ItemLoreCommand(this, data));
        register(new ItemNameCommand(this, data));
        register(new MoreCommand(this, data));
        register(new PowerToolCommand(this, data));
        register(new PowerToolListCommand(this, data));
        register(new PowerToolToggleCommand(this, data));
        register(new RecipeCommand(this, data));
        register(new RepairCommand(this, data));
        register(new SkullCommand(this, data));
        register(new SpawnerCommand(this, data));
        register(new UnlimitedCommand(this, data));
        alias("i", "item");
        alias("ci", "clearinventory");
        alias("clean", "clearinventory");
        alias("clear", "clearinventory");
        alias("pt", "powertool");
        alias("ptl", "powertoollist");
        alias("ptt", "powertooltoggle");
        alias("fix", "repair");
    }
}
