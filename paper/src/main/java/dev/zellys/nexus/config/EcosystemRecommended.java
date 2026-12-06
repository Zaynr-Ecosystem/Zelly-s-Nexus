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
package dev.zellys.nexus.config;

import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import org.bukkit.Bukkit;
import org.bukkit.command.CommandSender;
import org.bukkit.plugin.Plugin;
import org.bukkit.plugin.PluginManager;

public final class EcosystemRecommended {
    public enum EcosystemPlugin {
        NEXUS("nexus", "zn", "ZellysNexus"),
        GUARD("guard", "zg", "ZellysGuard"),
        BLOCKPROT_RELOADED("bpr", "bp", "BlockProtReloaded");

        private final String id;
        private final String commandRoot;
        private final String[] bukkitNames;

        EcosystemPlugin(String id, String commandRoot, String... bukkitNames) {
            this.id = id;
            this.commandRoot = commandRoot;
            this.bukkitNames = bukkitNames;
        }

        public String id() {
            return id;
        }

        public String commandRoot() {
            return commandRoot;
        }

        public static EcosystemPlugin parse(String token) {
            if (token == null) {
                return null;
            }
            String normalized = token.trim().toLowerCase(Locale.ROOT);
            return switch (normalized) {
                case "nexus", "zellysnexus", "zn" -> NEXUS;
                case "guard", "zellysguard", "zg" -> GUARD;
                case "bpr", "bp", "blockprotreloaded", "blockprot-reloaded" -> BLOCKPROT_RELOADED;
                default -> ("block" + "prot").equals(normalized) ? BLOCKPROT_RELOADED : null;
            };
        }
    }

    @FunctionalInterface
    public interface InstalledDetector {
        Set<EcosystemPlugin> detect();
    }

    @FunctionalInterface
    public interface CommandDispatcher {
        boolean dispatch(CommandSender sender, String commandLine);
    }

    public record Plan(
            boolean undo,
            String target,
            boolean force,
            boolean missingExcludeArgs,
            List<String> invalidExcludes,
            List<EcosystemPlugin> targetsToRun
    ) {
        public boolean isCascadeTarget() {
            return EcosystemRecommended.isCascadeTarget(target);
        }
    }

    private EcosystemRecommended() {
    }

    public static final String CASCADE_PROPERTY = "zellys.recommended.cascading";

    public static boolean isExternalCascadeActive() {
        return "true".equals(System.getProperty(CASCADE_PROPERTY));
    }

    public static void runWithinCascade(Runnable action) {
        String previous = System.getProperty(CASCADE_PROPERTY);
        System.setProperty(CASCADE_PROPERTY, "true");
        try {
            action.run();
        } finally {
            if (previous == null) {
                System.clearProperty(CASCADE_PROPERTY);
            } else {
                System.setProperty(CASCADE_PROPERTY, previous);
            }
        }
    }

    public static boolean isCascadeTarget(String target) {
        if (target == null) {
            return false;
        }
        return switch (target.trim().toLowerCase(Locale.ROOT)) {
            case RecommendedService.ALL, RecommendedService.CONFIG, RecommendedService.MODULES -> true;
            default -> false;
        };
    }

    public static Set<EcosystemPlugin> detectInstalled(EcosystemPlugin self) {
        EnumSet<EcosystemPlugin> found = EnumSet.of(self);
        if (Bukkit.getServer() == null) {
            return found;
        }
        PluginManager pm = Bukkit.getPluginManager();
        for (EcosystemPlugin candidate : EcosystemPlugin.values()) {
            for (String name : candidate.bukkitNames) {
                Plugin p = pm.getPlugin(name);
                if (p != null && p.isEnabled()) {
                    found.add(candidate);
                    break;
                }
            }
        }
        return found;
    }

    public static Plan parse(EcosystemPlugin self, String[] args, Set<EcosystemPlugin> installed) {
        Set<EcosystemPlugin> available = EnumSet.copyOf(installed);
        available.add(self);

        boolean undo = args.length > 0 && "undo".equalsIgnoreCase(args[0]);
        int idx = undo ? 1 : 0;
        if (args.length <= idx) {
            return new Plan(undo, null, false, false, List.of(), List.of());
        }

        String target;
        int scanStart;
        if ("exclude".equalsIgnoreCase(args[idx])) {
            target = RecommendedService.ALL;
            scanStart = idx;
        } else {
            target = args[idx].toLowerCase(Locale.ROOT);
            scanStart = idx + 1;
        }

        boolean force = false;
        int excludeIdx = -1;
        for (int i = scanStart; i < args.length; i++) {
            if ("exclude".equalsIgnoreCase(args[i])) {
                excludeIdx = i;
                break;
            }
            if (!undo && "force".equalsIgnoreCase(args[i])) {
                force = true;
            }
        }

        Set<EcosystemPlugin> excluded = EnumSet.noneOf(EcosystemPlugin.class);
        List<String> invalid = new ArrayList<>();
        boolean missingExcludeArgs = false;
        if (excludeIdx >= 0) {
            if (excludeIdx + 1 >= args.length) {
                missingExcludeArgs = true;
            } else {
                for (int i = excludeIdx + 1; i < args.length; i++) {
                    EcosystemPlugin parsed = EcosystemPlugin.parse(args[i]);
                    if (parsed == null) {
                        invalid.add(args[i]);
                    } else {
                        excluded.add(parsed);
                    }
                }
            }
        }

        List<EcosystemPlugin> toRun = new ArrayList<>();
        if (!isCascadeTarget(target)) {
            if (!excluded.contains(self)) {
                toRun.add(self);
            }
        } else {
            if (!excluded.contains(self)) {
                toRun.add(self);
            }
            for (EcosystemPlugin candidate : EcosystemPlugin.values()) {
                if (candidate != self && available.contains(candidate) && !excluded.contains(candidate)) {
                    toRun.add(candidate);
                }
            }
        }

        return new Plan(undo, target, force, missingExcludeArgs, Collections.unmodifiableList(invalid), Collections.unmodifiableList(toRun));
    }

    public static List<String> complete(
            String[] args,
            List<String> localTargets,
            Set<EcosystemPlugin> installed
    ) {
        if (args.length == 0) {
            return List.of();
        }
        String last = args[args.length - 1].toLowerCase(Locale.ROOT);
        boolean canCascade = installed.size() > 1;

        if (args.length == 1) {
            List<String> options = new ArrayList<>(localTargets);
            options.add("undo");
            if (canCascade) {
                options.add("exclude");
            }
            return options.stream().filter(o -> o.startsWith(last)).sorted().toList();
        }

        boolean undo = "undo".equalsIgnoreCase(args[0]);
        if (undo && args.length == 2) {
            List<String> options = new ArrayList<>(localTargets);
            if (canCascade) {
                options.add("exclude");
            }
            return options.stream().filter(o -> o.startsWith(last)).sorted().toList();
        }

        int searchFrom = undo ? 1 : 0;
        int excludeIdx = -1;
        for (int i = searchFrom; i < args.length - 1; i++) {
            if ("exclude".equalsIgnoreCase(args[i])) {
                excludeIdx = i;
                break;
            }
        }

        if (excludeIdx >= 0) {
            if (!canCascade) {
                return List.of();
            }
            Set<EcosystemPlugin> alreadyExcluded = EnumSet.noneOf(EcosystemPlugin.class);
            for (int i = excludeIdx + 1; i < args.length - 1; i++) {
                EcosystemPlugin parsed = EcosystemPlugin.parse(args[i]);
                if (parsed != null && installed.contains(parsed)) {
                    alreadyExcluded.add(parsed);
                }
            }
            int maxExcludes = installed.size() - 1;
            if (alreadyExcluded.size() >= maxExcludes) {
                return List.of();
            }
            return installed.stream()
                    .filter(p -> !alreadyExcluded.contains(p))
                    .map(EcosystemPlugin::id)
                    .filter(id -> id.startsWith(last))
                    .sorted()
                    .toList();
        }

        String target = undo ? args[1] : args[0];
        boolean cascadeTarget = isCascadeTarget(target);
        if (!undo && args.length == 2) {
            List<String> options = new ArrayList<>();
            options.add("force");
            if (canCascade && cascadeTarget) {
                options.add("exclude");
            }
            return options.stream().filter(o -> o.startsWith(last)).sorted().toList();
        }

        if ((undo && args.length == 3) || (!undo && args.length == 3 && "force".equalsIgnoreCase(args[1]))) {
            if (canCascade && cascadeTarget && "exclude".startsWith(last)) {
                return List.of("exclude");
            }
        }

        return List.of();
    }

    public static String buildSiblingCommand(
            EcosystemPlugin sibling,
            boolean undo,
            String target,
            boolean force,
            Set<EcosystemPlugin> installed
    ) {
        String mappedTarget = (sibling == EcosystemPlugin.BLOCKPROT_RELOADED && RecommendedService.MODULES.equals(target))
                ? "blocks"
                : target;
        StringBuilder sb = new StringBuilder();
        sb.append(sibling.commandRoot()).append(" recommended ");
        if (undo) {
            sb.append("undo ");
        }
        sb.append(mappedTarget);
        if (!undo && force) {
            sb.append(" force");
        }
        return sb.toString();
    }

    public static CommandSender effectiveSenderFor(EcosystemPlugin sibling, CommandSender caller) {
        if (sibling == EcosystemPlugin.BLOCKPROT_RELOADED
                && Bukkit.getServer() != null
                && !caller.isOp()
                && !caller.hasPermission("block" + "prot.user.admin.owner")) {
            return Bukkit.getConsoleSender();
        }
        return caller;
    }

    public static String installedCsv(Set<EcosystemPlugin> installed) {
        return String.join(", ", installed.stream().map(EcosystemPlugin::id).sorted().toList());
    }
}
