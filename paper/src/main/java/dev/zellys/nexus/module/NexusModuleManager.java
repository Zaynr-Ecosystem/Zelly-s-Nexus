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
package dev.zellys.nexus.module;

import dev.zellys.nexus.text.ConsoleLog;
import dev.zellys.nexus.text.Messages;

import dev.zellys.nexus.ZellysNexus;
import dev.zellys.nexus.antibot.AntibotModule;
import dev.zellys.nexus.auth.AuthModule;
import dev.zellys.nexus.ban.BanModule;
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
import dev.zellys.nexus.kits.KitsModule;
import dev.zellys.nexus.jail.JailModule;
import dev.zellys.nexus.join.JoinModule;
import dev.zellys.nexus.motd.MotdModule;
import dev.zellys.nexus.servercontrol.ServerControlModule;
import dev.zellys.nexus.tab.TabModule;
import dev.zellys.nexus.thread.ThreadRouter;
import dev.zellys.nexus.toolkit.ToolkitModule;
import dev.zellys.nexus.warps.WarpsModule;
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
                ConsoleLog.log(plugin, java.util.logging.Level.WARNING, e, TranslationKey.CONSOLE_MODULE_ENABLE_FAILED, id, e);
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
                    ConsoleLog.info(plugin, TranslationKey.CONSOLE_MODULE_ACTIVATED, id);
                } catch (Exception | LinkageError e) {
                    ConsoleLog.warning(plugin, TranslationKey.CONSOLE_MODULE_ACTIVATE_FAILED, id, e.getMessage());
                }
            } else if (!want && isRunning) {
                runningModules.remove(id);
                if (teardown(id, lifecycle, plugin::unregisterEvents, plugin::clearModuleReload, plugin.getLogger())) {
                    ConsoleLog.info(plugin, TranslationKey.CONSOLE_MODULE_DEACTIVATED, id);
                }
            } else if (want && isRunning) {
                try {
                    lifecycle.reload();
                    plugin.runModuleReload(id);
                } catch (Exception e) {
                    ConsoleLog.warning(plugin, TranslationKey.CONSOLE_MODULE_RELOAD_FAILED, id, e.getMessage());
                }
            }
        }
    }

    /**
     * Runs the module's own disable, then always removes its listeners and reload hooks, even when disable fails or
     * the module forgot to; returns false when disable threw.
     */
    static boolean teardown(String id, ModuleLifecycle lifecycle, java.util.function.Consumer<String> unregisterEvents,
                            java.util.function.Consumer<String> clearReload, java.util.logging.Logger log) {
        boolean clean = true;
        try {
            lifecycle.disable();
        } catch (Exception | LinkageError e) {
            clean = false;
            log.warning(ConsoleLog.text(TranslationKey.CONSOLE_MODULE_DISABLE_FAILED, id, e.getMessage()));
        } finally {
            unregisterEvents.accept(id);
            clearReload.accept(id);
        }
        return clean;
    }

    public void disableAll() {
        for (String id : NexusConfig.MODULE_IDS) {
            if (runningModules.contains(id)) {
                ModuleLifecycle lifecycle = lifecycles.get(id);
                if (lifecycle != null) {
                    teardown(id, lifecycle, plugin::unregisterEvents, plugin::clearModuleReload, plugin.getLogger());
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
                AuthModule.disable();
                if (plugin.znCommand() != null) {
                    plugin.znCommand().loginGate().clear();
                    plugin.znCommand().unregister("auth");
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
                }
                ToolkitModule.disable();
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
                JoinModule.disable();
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
                ChatModule.disable();
                if (plugin.znCommand() != null) {
                    plugin.znCommand().unregister("chat");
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
                }
                InventoryModule.disable();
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
                }
            }
        });

        lifecycles.put("kits", new ModuleLifecycle() {
            @Override
            public long enable() {
                return KitsModule.enable(plugin);
            }

            @Override
            public void disable() {
                // The kit commands read the module switch on every call.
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
                TabModule.disable();
                TabModule.disableHud();
                if (plugin.znCommand() != null) {
                    plugin.znCommand().unregister("sidebar");
                }
                if (plugin.tab() != null) {
                    plugin.tab().clear();
                }
                if (plugin.znCommand() != null) {
                    plugin.znCommand().unregister("tab");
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
                dev.zellys.nexus.integration.DiscordRelay.disable();
                if (plugin.znCommand() != null) {
                    plugin.znCommand().unregister("integrations");
                }
            }
        });

        lifecycles.put("updater", new ModuleLifecycle() {
            @Override
            public long enable() {
                if (plugin.config().updater().checkOnBoot()) {
                    checkForUpdates(null);
                }
                ZnRootCommand zn = plugin.znCommand();
                if (zn != null) {
                    zn.registerHandler("updater", null, new SubcommandHandler() {
                        @Override
                        public String permission() {
                            return "zn.admin";
                        }

                        @Override
                        public void execute(CommandSourceStack source, String[] args) {
                            if (!(source.getSender() instanceof Player player)) {
                                checkForUpdates(source.getSender());
                                return;
                            }
                            if (args.length == 0 || args[0].equalsIgnoreCase("menu")) {
                                dev.zellys.nexus.dialog.UpdaterMenuDialog.show(plugin, player, dev.zellys.nexus.dialog.DialogOrigin.ADMIN_MENU);
                                return;
                            }
                            if (args[0].equalsIgnoreCase("check")) {
                                checkForUpdates(player);
                                return;
                            }
                            Messages.send(player, plugin.translator(), TranslationKey.CMD_USAGE, "/zn updater [menu|check]");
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

            private void checkForUpdates(org.bukkit.command.CommandSender requester) {
                if (!dev.zellys.nexus.network.NetworkCall.UPDATER.enabled(plugin)) {
                    if (requester != null) {
                        Messages.send(requester, plugin.translator(), TranslationKey.NETWORK_UPDATES_OFF);
                    }
                    return;
                }
                String version = plugin.getPluginMeta().getVersion();
                ThreadRouter.async(plugin, () -> {
                    UpdateChecker.UpdateResult result = UpdateChecker.check(version, plugin.config().updater().repository(),
                            new GitHubTagSource(plugin.config().updater().repository()));
                    TranslationKey key = switch (result.status()) {
                        case UPDATE_AVAILABLE -> TranslationKey.UPDATE_AVAILABLE;
                        case CHECK_FAILED -> TranslationKey.UPDATE_CHECK_FAILED;
                        default -> TranslationKey.UPDATE_UPTODATE;
                    };
                    Object[] values = switch (result.status()) {
                        case UPDATE_AVAILABLE -> new Object[] {result.latestVersion(), result.url()};
                        case CHECK_FAILED -> new Object[0];
                        default -> new Object[] {version};
                    };
                    if (requester != null) {
                        // Someone asked: answer them, including when the check failed.
                        Messages.send(requester, plugin.translator(), key, values);
                    } else if (result.status() != UpdateChecker.Status.CHECK_FAILED) {
                        plugin.getLogger().info(plugin.translator().get(key, values));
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
                ServerControlModule.disable();
                if (plugin.znCommand() != null) {
                    plugin.znCommand().unregister("servercontrol");
                }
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
                }
                plugin.unregisterEvents("jail");
            }
        });

        lifecycles.put("homes", new ModuleLifecycle() {
            @Override
            public long enable() {
                return HomesModule.enable(plugin, plugin.znCommand());
            }

            @Override
            public void disable() {
                if (plugin.homes() != null) {
                    plugin.homes().flush();
                }
                plugin.setHomesService(null);
                if (plugin.znCommand() != null) {
                    plugin.znCommand().unregister("homes");
                    plugin.znCommand().unregister("home");
                    plugin.znCommand().unregister("sethome");
                    plugin.znCommand().unregister("delhome");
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
                WarpsModule.disable();
                if (plugin.warps() != null) {
                    plugin.warps().flush();
                }
                plugin.setWarpsService(null);
                if (plugin.znCommand() != null) {
                    plugin.znCommand().unregister("warps");
                    plugin.znCommand().unregister("warp");
                    plugin.znCommand().unregister("setwarp");
                    plugin.znCommand().unregister("delwarp");
                    plugin.znCommand().unregister("warpinfo");
                }
            }
        });

        lifecycles.put("economy", new ModuleLifecycle() {
            @Override
            public long enable() {
                return dev.zellys.nexus.economy.EconomyModule.enable(plugin, plugin.znCommand());
            }

            @Override
            public void disable() {
                dev.zellys.nexus.economy.EconomyModule.disable(plugin);
            }
        });

        lifecycles.put("trades", new ModuleLifecycle() {
            @Override
            public long enable() {
                return dev.zellys.nexus.trades.TradesModule.enable(plugin, plugin.znCommand());
            }

            @Override
            public void disable() {
                dev.zellys.nexus.trades.TradesModule.disable(plugin);
            }
        });
    }
}
