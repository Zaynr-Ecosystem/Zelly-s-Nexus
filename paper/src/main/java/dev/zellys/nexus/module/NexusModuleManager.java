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
package dev.zellys.nexus.module;

import dev.zellys.nexus.ZellysNexus;
import dev.zellys.nexus.antibot.AntibotModule;
import dev.zellys.nexus.auth.AuthModule;
import dev.zellys.nexus.ban.BanModule;
import dev.zellys.nexus.boot.ModuleLoader;
import dev.zellys.nexus.chat.ChatModule;
import dev.zellys.nexus.clans.ClanModule;
import dev.zellys.nexus.command.SubcommandHandler;
import dev.zellys.nexus.command.ZnRootCommand;
import dev.zellys.nexus.common.boot.BootReport;
import dev.zellys.nexus.common.translation.TranslationKey;
import dev.zellys.nexus.common.update.GitHubTagSource;
import dev.zellys.nexus.common.update.UpdateChecker;
import dev.zellys.nexus.config.NexusConfig;
import dev.zellys.nexus.debug.DebugModule;
import dev.zellys.nexus.homes.HomesModule;
import dev.zellys.nexus.integration.IntegrationsModule;
import dev.zellys.nexus.inventory.InventoryModule;
import dev.zellys.nexus.itemedit.ItemEditModule;
import dev.zellys.nexus.jail.JailModule;
import dev.zellys.nexus.join.JoinModule;
import dev.zellys.nexus.motd.MotdModule;
import dev.zellys.nexus.servercontrol.ServerControlModule;
import dev.zellys.nexus.tab.TabModule;
import dev.zellys.nexus.thor.ThorModule;
import dev.zellys.nexus.thread.ThreadRouter;
import dev.zellys.nexus.toolkit.ToolkitModule;
import dev.zellys.nexus.warps.WarpsModule;
import dev.zellys.nexus.whitelist.WhitelistModule;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import org.bukkit.entity.Player;

public final class NexusModuleManager {

    public interface ModuleLifecycle {
        long enable();
        void disable();
        default void reload() {}
    }

    private final ZellysNexus plugin;
    private final Map<String, ModuleLifecycle> lifecycles = new LinkedHashMap<>();
    private final Set<String> runningModules = Collections.newSetFromMap(new ConcurrentHashMap<>());

    public NexusModuleManager(ZellysNexus plugin) {
        this.plugin = plugin;
        registerLifecycles();
    }

    public boolean isModuleRunning(String id) {
        if (id == null) return false;
        return runningModules.contains(id.toLowerCase());
    }

    public Set<String> runningModules() {
        return Collections.unmodifiableSet(runningModules);
    }

    public List<BootReport.Module> enableWanted(NexusConfig config) {
        List<BootReport.Module> report = new ArrayList<>();
        for (String id : NexusConfig.MODULE_IDS) {
            boolean want = config.isModuleEnabled(id);
            ModuleLifecycle lifecycle = lifecycles.get(id);
            if (lifecycle == null) {
                continue;
            }
            if (!want) {
                report.add(new BootReport.Module(id, BootReport.State.DISABLED, 0L));
                continue;
            }
            long start = System.nanoTime();
            try {
                long duration = lifecycle.enable();
                runningModules.add(id);
                long elapsed = duration > 0 ? duration : (System.nanoTime() - start) / 1_000_000;
                report.add(new BootReport.Module(id, BootReport.State.LOADED, elapsed));
            } catch (Exception | LinkageError e) {
                plugin.getLogger().warning("Failed to enable module '" + id + "': " + e.getMessage());
                report.add(new BootReport.Module(id, BootReport.State.FAILED, 0L));
            }
        }
        return report;
    }

    public void syncModules(NexusConfig newConfig) {
        for (String id : NexusConfig.MODULE_IDS) {
            boolean want = newConfig.isModuleEnabled(id);
            boolean isRunning = runningModules.contains(id);
            ModuleLifecycle lifecycle = lifecycles.get(id);
            if (lifecycle == null) {
                continue;
            }

            if (want && !isRunning) {
                try {
                    lifecycle.enable();
                    runningModules.add(id);
                    plugin.getLogger().info("Module '" + id + "' dynamically activated.");
                } catch (Exception | LinkageError e) {
                    plugin.getLogger().warning("Failed to dynamically enable module '" + id + "': " + e.getMessage());
                }
            } else if (!want && isRunning) {
                try {
                    lifecycle.disable();
                    runningModules.remove(id);
                    plugin.getLogger().info("Module '" + id + "' dynamically deactivated.");
                } catch (Exception e) {
                    plugin.getLogger().warning("Failed to dynamically disable module '" + id + "': " + e.getMessage());
                }
            } else if (want && isRunning) {
                try {
                    lifecycle.reload();
                } catch (Exception e) {
                    plugin.getLogger().warning("Failed to reload module '" + id + "': " + e.getMessage());
                }
            }
        }
    }

    public void disableAll() {
        for (String id : NexusConfig.MODULE_IDS) {
            if (runningModules.contains(id)) {
                ModuleLifecycle lifecycle = lifecycles.get(id);
                if (lifecycle != null) {
                    try {
                        lifecycle.disable();
                    } catch (Exception e) {
                        plugin.getLogger().warning("Error disabling module '" + id + "': " + e.getMessage());
                    }
                }
            }
        }
        runningModules.clear();
    }

    private void registerLifecycles() {
        lifecycles.put("auth", new ModuleLifecycle() {
            @Override
            public long enable() {
                return AuthModule.enable(plugin, plugin.znCommand(), plugin.config().auth());
            }

            @Override
            public void disable() {
                if (plugin.znCommand() != null) {
                    AuthModule.disable();
                    plugin.znCommand().loginGate().clear();
                    plugin.znCommand().unregister("auth");
                    plugin.znCommand().menuRegistry().unregister("auth");
                }
                plugin.unregisterEvents("auth");
            }
        });

        lifecycles.put("antibot", new ModuleLifecycle() {
            @Override
            public long enable() {
                return AntibotModule.enable(plugin, plugin.znCommand(), plugin.config().antibot());
            }

            @Override
            public void disable() {
                if (plugin.znCommand() != null) {
                    plugin.znCommand().unregister("antibot");
                }
                plugin.unregisterEvents("antibot");
            }
        });

        lifecycles.put("toolkit", new ModuleLifecycle() {
            @Override
            public long enable() {
                return ToolkitModule.enable(plugin, plugin.znCommand(), plugin.config().toolkit());
            }

            @Override
            public void disable() {
                if (plugin.znCommand() != null) {
                    plugin.znCommand().unregister("toolkit");
                    plugin.znCommand().unregister("tools");
                    List<dev.zellys.nexus.toolkit.commands.DomainCommands> domains = ToolkitModule.activeDomains();
                    if (domains != null) {
                        for (dev.zellys.nexus.toolkit.commands.DomainCommands domain : domains) {
                            for (String action : domain.handlers().keySet()) {
                                plugin.znCommand().unregister(action);
                            }
                        }
                    }
                    plugin.znCommand().unregister("craft");
                    plugin.znCommand().unregister("wb");
                    plugin.znCommand().unregister("ec");
                    plugin.znCommand().unregister("trash");
                    plugin.znCommand().unregister("tpr");
                    plugin.znCommand().unregister("bc");
                    plugin.znCommand().unregister("ci");
                    plugin.znCommand().unregister("lightning");
                    plugin.znCommand().unregister("pranks");
                    plugin.znCommand().unregister("i");
                    plugin.znCommand().menuRegistry().unregister("toolkit");
                }
                plugin.unregisterEvents("toolkit");
            }
        });

        lifecycles.put("ban", new ModuleLifecycle() {
            @Override
            public long enable() {
                long start = System.nanoTime();
                plugin.setBanService(BanModule.enable(plugin, plugin.config().ban()));
                return (System.nanoTime() - start) / 1_000_000;
            }

            @Override
            public void disable() {
                plugin.setBanService(null);
                plugin.unregisterEvents("ban");
            }
        });

        lifecycles.put("join", new ModuleLifecycle() {
            @Override
            public long enable() {
                return JoinModule.enable(plugin, plugin.znCommand(), plugin.config().join());
            }

            @Override
            public void disable() {
                if (plugin.znCommand() != null) {
                    plugin.znCommand().unregister("join");
                }
                plugin.unregisterEvents("join");
            }
        });

        lifecycles.put("chat", new ModuleLifecycle() {
            @Override
            public long enable() {
                return ChatModule.enable(plugin, plugin.znCommand(), plugin.config().chat());
            }

            @Override
            public void disable() {
                if (plugin.znCommand() != null) {
                    ChatModule.disable();
                    plugin.znCommand().unregister("chat");
                    plugin.znCommand().menuRegistry().unregister("chat");
                }
                plugin.unregisterEvents("chat");
            }
        });

        lifecycles.put("inventory", new ModuleLifecycle() {
            @Override
            public long enable() {
                return InventoryModule.enable(plugin, plugin.znCommand());
            }

            @Override
            public void disable() {
                if (plugin.znCommand() != null) {
                    plugin.znCommand().unregister("inventory");
                    plugin.znCommand().menuRegistry().unregister("inventory");
                }
                plugin.unregisterEvents("inventory");
            }
        });

        lifecycles.put("clans", new ModuleLifecycle() {
            @Override
            public long enable() {
                long start = System.nanoTime();
                plugin.setClanService(ClanModule.enable(plugin, plugin.znCommand(), plugin.config().clans()));
                return (System.nanoTime() - start) / 1_000_000;
            }

            @Override
            public void disable() {
                if (plugin.znCommand() != null) {
                    plugin.znCommand().unregister("clans");
                    plugin.znCommand().menuRegistry().unregister("clans");
                }
                plugin.unregisterEvents("clans");
                plugin.setClanService(null);
            }
        });

        lifecycles.put("itemedit", new ModuleLifecycle() {
            @Override
            public long enable() {
                return ItemEditModule.enable(plugin, plugin.znCommand(), plugin.config().itemedit());
            }

            @Override
            public void disable() {
                if (plugin.znCommand() != null) {
                    plugin.znCommand().unregister("itemedit");
                    plugin.znCommand().menuRegistry().unregister("itemedit");
                }
            }
        });

        lifecycles.put("tab", new ModuleLifecycle() {
            @Override
            public long enable() {
                long start = System.nanoTime();
                plugin.setTabService(TabModule.enable(plugin, plugin.znCommand(), plugin.config().tab()));
                return (System.nanoTime() - start) / 1_000_000;
            }

            @Override
            public void disable() {
                if (plugin.tab() != null) {
                    plugin.tab().clear();
                }
                if (plugin.znCommand() != null) {
                    plugin.znCommand().unregister("tab");
                    plugin.znCommand().menuRegistry().unregister("tab");
                }
                plugin.unregisterEvents("tab");
                plugin.setTabService(null);
            }
        });

        lifecycles.put("integrations", new ModuleLifecycle() {
            @Override
            public long enable() {
                return IntegrationsModule.enable(plugin, plugin.znCommand());
            }

            @Override
            public void disable() {
                if (plugin.znCommand() != null) {
                    plugin.znCommand().unregister("integrations");
                    plugin.znCommand().menuRegistry().unregister("integrations");
                }
            }
        });

        lifecycles.put("updater", new ModuleLifecycle() {
            @Override
            public long enable() {
                if (plugin.config().updater().checkOnBoot()) {
                    checkForUpdates();
                }
                ZnRootCommand zn = plugin.znCommand();
                if (zn != null) {
                    zn.registerHandler("updater", "update", new SubcommandHandler() {
                        @Override
                        public String permission() {
                            return "zn.admin";
                        }

                        @Override
                        public void execute(CommandSourceStack source, String[] args) {
                            if (!(source.getSender() instanceof Player player)) {
                                checkForUpdates();
                                return;
                            }
                            if (args.length == 0 || args[0].equalsIgnoreCase("menu")) {
                                dev.zellys.nexus.dialog.UpdaterMenuDialog.show(plugin, player, dev.zellys.nexus.dialog.DialogOrigin.ADMIN_MENU);
                                return;
                            }
                            if (args[0].equalsIgnoreCase("check")) {
                                checkForUpdates();
                                player.sendMessage(net.kyori.adventure.text.Component.text("Update check initiated."));
                                return;
                            }
                            player.sendMessage(plugin.translator().get(TranslationKey.CMD_USAGE, "/zn updater [menu|check]"));
                        }

                        @Override
                        public Collection<String> suggest(CommandSourceStack source, String[] args) {
                            return List.of("menu", "check");
                        }
                    });
                }
                return 0L;
            }

            @Override
            public void disable() {
                if (plugin.znCommand() != null) {
                    plugin.znCommand().unregister("updater");
                }
            }

            private void checkForUpdates() {
                String version = plugin.getDescription().getVersion();
                ThreadRouter.async(plugin, () -> {
                    UpdateChecker.UpdateResult result = UpdateChecker.check(version, "Zaynr-Ecosystem/Zelly-s-Nexus",
                            new GitHubTagSource("Zaynr-Ecosystem/Zelly-s-Nexus"));
                    if (result.status() == UpdateChecker.Status.UPDATE_AVAILABLE) {
                        plugin.getLogger().info(plugin.translator().get(TranslationKey.UPDATE_AVAILABLE, result.latestVersion(), result.url()));
                    } else if (result.status() == UpdateChecker.Status.CHECK_FAILED) {
                        plugin.getLogger().fine(plugin.translator().get(TranslationKey.UPDATE_CHECK_FAILED));
                    } else {
                        plugin.getLogger().info(plugin.translator().get(TranslationKey.UPDATE_UPTODATE, version));
                    }
                });
            }
        });

        lifecycles.put("debug", new ModuleLifecycle() {
            @Override
            public long enable() {
                return DebugModule.enable(plugin, plugin.znCommand());
            }

            @Override
            public void disable() {
                if (plugin.znCommand() != null) {
                    plugin.znCommand().unregister("debug");
                }
            }
        });

        lifecycles.put("servercontrol", new ModuleLifecycle() {
            @Override
            public long enable() {
                return ServerControlModule.enable(plugin, plugin.znCommand());
            }

            @Override
            public void disable() {
                if (plugin.znCommand() != null) {
                    plugin.znCommand().unregister("servercontrol");
                    plugin.znCommand().menuRegistry().unregister("servercontrol");
                }
            }
        });

        lifecycles.put("whitelist", new ModuleLifecycle() {
            @Override
            public long enable() {
                return WhitelistModule.enable(plugin, plugin.znCommand());
            }

            @Override
            public void disable() {
                if (plugin.znCommand() != null) {
                    plugin.znCommand().unregister("whitelist");
                    plugin.znCommand().menuRegistry().unregister("whitelist");
                }
                plugin.unregisterEvents("whitelist");
            }
        });

        lifecycles.put("motd", new ModuleLifecycle() {
            @Override
            public long enable() {
                return MotdModule.enable(plugin, plugin.znCommand());
            }

            @Override
            public void disable() {
                if (plugin.znCommand() != null) {
                    plugin.znCommand().unregister("motd");
                    plugin.znCommand().menuRegistry().unregister("motd");
                }
                plugin.unregisterEvents("motd");
            }
        });

        lifecycles.put("jail", new ModuleLifecycle() {
            @Override
            public long enable() {
                return JailModule.enable(plugin, plugin.znCommand());
            }

            @Override
            public void disable() {
                if (plugin.znCommand() != null) {
                    plugin.znCommand().unregister("jail");
                    plugin.znCommand().menuRegistry().unregister("jail");
                }
                plugin.unregisterEvents("jail");
            }
        });

        lifecycles.put("thor", new ModuleLifecycle() {
            @Override
            public long enable() {
                return ThorModule.enable(plugin, plugin.znCommand());
            }

            @Override
            public void disable() {
                if (plugin.znCommand() != null) {
                    plugin.znCommand().unregister("thor");
                    plugin.znCommand().menuRegistry().unregister("thor");
                }
                plugin.unregisterEvents("thor");
            }
        });

        lifecycles.put("homes", new ModuleLifecycle() {
            @Override
            public long enable() {
                return HomesModule.enable(plugin, plugin.znCommand());
            }

            @Override
            public void disable() {
                plugin.setHomesService(null);
                if (plugin.znCommand() != null) {
                    plugin.znCommand().unregister("homes");
                    plugin.znCommand().unregister("home");
                    plugin.znCommand().unregister("sethome");
                    plugin.znCommand().unregister("delhome");
                    plugin.znCommand().menuRegistry().unregister("homes");
                }
            }
        });

        lifecycles.put("warps", new ModuleLifecycle() {
            @Override
            public long enable() {
                return WarpsModule.enable(plugin, plugin.znCommand());
            }

            @Override
            public void disable() {
                plugin.setWarpsService(null);
                if (plugin.znCommand() != null) {
                    plugin.znCommand().unregister("warps");
                    plugin.znCommand().unregister("warp");
                    plugin.znCommand().unregister("setwarp");
                    plugin.znCommand().unregister("delwarp");
                    plugin.znCommand().unregister("warpinfo");
                    plugin.znCommand().menuRegistry().unregister("warps");
                }
            }
        });
    }
}
