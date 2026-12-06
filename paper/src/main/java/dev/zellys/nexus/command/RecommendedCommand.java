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
package dev.zellys.nexus.command;

import dev.zellys.nexus.ZellysNexus;
import dev.zellys.nexus.common.translation.TranslationKey;
import dev.zellys.nexus.config.EcosystemRecommended;
import dev.zellys.nexus.config.EcosystemRecommended.CommandDispatcher;
import dev.zellys.nexus.config.EcosystemRecommended.EcosystemPlugin;
import dev.zellys.nexus.config.EcosystemRecommended.InstalledDetector;
import dev.zellys.nexus.config.RecommendedService;
import dev.zellys.nexus.permission.PermissionTiers;
import dev.zellys.nexus.text.Messages;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Set;
import org.bukkit.Bukkit;
import org.bukkit.command.CommandSender;

public final class RecommendedCommand implements SubcommandHandler {
    private static final String USAGE_APPLY = "/zn recommended <all|config|modules> [force] [exclude <plugins...>]";
    private static final String USAGE_UNDO = "/zn recommended undo <all|config|modules> [exclude <plugins...>]";

    private final ZellysNexus plugin;
    private final InstalledDetector detector;
    private final CommandDispatcher dispatcher;
    private final Runnable reloader;

    public RecommendedCommand(ZellysNexus plugin) {
        this(
                plugin,
                () -> EcosystemRecommended.detectInstalled(EcosystemPlugin.NEXUS),
                Bukkit::dispatchCommand,
                plugin != null ? plugin::reloadConfiguration : () -> {});
    }

    RecommendedCommand(
            ZellysNexus plugin,
            InstalledDetector detector,
            CommandDispatcher dispatcher,
            Runnable reloader) {
        this.plugin = plugin;
        this.detector = detector;
        this.dispatcher = dispatcher;
        this.reloader = reloader;
    }

    @Override
    public void execute(CommandSourceStack source, String[] args) {
        CommandSender sender = source.getSender();
        if (args.length == 0) {
            args = new String[] {RecommendedService.MODULES};
        }
        Set<EcosystemPlugin> installed = detector.detect();
        EcosystemRecommended.Plan plan = EcosystemRecommended.parse(EcosystemPlugin.NEXUS, args, installed);
        if (plan.target() == null || plan.missingExcludeArgs()) {
            Messages.send(sender, plugin.translator(), TranslationKey.CMD_RECOMMENDED_USAGE, plan.undo() ? USAGE_UNDO : USAGE_APPLY);
            return;
        }
        if (!plan.invalidExcludes().isEmpty()) {
            Messages.send(sender, plugin.translator(),
                    TranslationKey.CMD_RECOMMENDED_UNKNOWN_EXCLUDE,
                    String.join(", ", plan.invalidExcludes()),
                    EcosystemRecommended.installedCsv(installed));
            return;
        }
        if (plan.targetsToRun().isEmpty()) {
            Messages.send(sender, plugin.translator(), TranslationKey.CMD_RECOMMENDED_NONE_LEFT);
            return;
        }

        if (plan.targetsToRun().contains(EcosystemPlugin.NEXUS)) {
            RecommendedService.Result result = plan.undo()
                    ? RecommendedService.undo(plugin, plan.target())
                    : RecommendedService.apply(plugin, plan.target(), plan.force());
            if (result == RecommendedService.Result.APPLIED || result == RecommendedService.Result.UNDONE) {
                reloader.run();
            }
            report(sender, plan.target(), result);
            if (result == RecommendedService.Result.UNKNOWN_TARGET) {
                return;
            }
        }

        if (plan.isCascadeTarget()) {
            List<String> siblings = new ArrayList<>();
            EcosystemRecommended.runWithinCascade(() -> {
                for (EcosystemPlugin sibling : plan.targetsToRun()) {
                    if (sibling == EcosystemPlugin.NEXUS) {
                        continue;
                    }
                    String cmdLine = EcosystemRecommended.buildSiblingCommand(sibling, plan.undo(), plan.target(), plan.force(), installed);
                    CommandSender targetSender = EcosystemRecommended.effectiveSenderFor(sibling, sender);
                    dispatcher.dispatch(targetSender, cmdLine);
                    siblings.add(sibling.id());
                }
            });
            if (!siblings.isEmpty()) {
                Messages.send(sender, plugin.translator(),
                        TranslationKey.CMD_RECOMMENDED_CASCADE,
                        plan.undo() ? "undo " + plan.target() : plan.target(),
                        String.join(", ", siblings));
            }
        }
    }

    /** The translated module name of a recommended target, or "all modules". */
    public static String targetName(dev.zellys.nexus.common.translation.Translator t, String target) {
        return switch (target.toLowerCase(java.util.Locale.ROOT)) {
            case RecommendedService.ALL -> t.get(TranslationKey.RECOMMENDED_ALL);
            case RecommendedService.MODULES -> t.get(TranslationKey.RECOMMENDED_MODULES);
            case RecommendedService.CONFIG -> t.get(TranslationKey.RECOMMENDED_CONFIG);
            default -> t.getModuleTitle(target.toLowerCase(java.util.Locale.ROOT));
        };
    }

    private void report(CommandSender sender, String target, RecommendedService.Result result) {
        switch (result) {
            case APPLIED -> {
                Messages.send(sender, plugin.translator(), TranslationKey.CMD_RECOMMENDED_APPLIED, targetName(plugin.translator(), target));
            }
            case ALREADY -> Messages.send(sender, plugin.translator(), TranslationKey.CMD_RECOMMENDED_ALREADY, targetName(plugin.translator(), target), target);
            case UNDONE -> {
                Messages.send(sender, plugin.translator(), TranslationKey.CMD_RECOMMENDED_UNDONE, targetName(plugin.translator(), target));
            }
            case NOTHING_TO_UNDO -> Messages.send(sender, plugin.translator(), TranslationKey.CMD_RECOMMENDED_NOTHING, targetName(plugin.translator(), target));
            case UNKNOWN_TARGET -> Messages.send(sender, plugin.translator(), TranslationKey.CMD_RECOMMENDED_UNKNOWN, target);
            case FAILED -> Messages.send(sender, plugin.translator(), TranslationKey.CMD_RECOMMENDED_FAILED, targetName(plugin.translator(), target));
        }
    }

    @Override
    public Collection<String> suggest(CommandSourceStack source, String[] args) {
        return EcosystemRecommended.complete(args, RecommendedService.targets(), detector.detect());
    }

    @Override
    public String permission() {
        return null;
    }

    @Override
    public boolean allowConsole() {
        return true;
    }

    @Override
    public boolean canUse(CommandSender sender) {
        if (!(sender instanceof org.bukkit.entity.Player)) {
            return true;
        }
        boolean tiers = plugin != null && plugin.config() != null && plugin.config().adminTiersEnabled();
        return PermissionTiers.owner(sender, tiers);
    }
}
