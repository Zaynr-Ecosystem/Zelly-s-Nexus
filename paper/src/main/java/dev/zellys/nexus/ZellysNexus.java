/*
 * Copyright (c) 2026 Zar
 *
 * This file is part of Zelly's Nexus <https://github.com/Zaynr-Ecosystem/Zelly-s-Nexus>.
 *
 * Zelly's Nexus is licensed under the PolyForm Noncommercial License 1.0.0,
 * plus this project's additional terms. Both are included in full in the
 * LICENSE file at the root of this repository.
 */
package dev.zellys.nexus;

import dev.zellys.nexus.antibot.AntibotModule;
import dev.zellys.nexus.auth.AuthModule;
import dev.zellys.nexus.auth.CredentialLogFilter;
import dev.zellys.nexus.ban.BanModule;
import dev.zellys.nexus.ban.BanService;
import dev.zellys.nexus.boot.ModuleLoader;
import dev.zellys.nexus.boot.PaperBoot;
import dev.zellys.nexus.boot.SetupNotice;
import dev.zellys.nexus.boot.SetupNoticeListener;
import dev.zellys.nexus.chat.ChatModule;
import dev.zellys.nexus.clans.ClanModule;
import dev.zellys.nexus.command.RootAliasCommand;
import dev.zellys.nexus.command.ConfigCommand;
import dev.zellys.nexus.command.RecommendedCommand;
import dev.zellys.nexus.command.SubcommandHandler;
import dev.zellys.nexus.command.ZnRootCommand;
import dev.zellys.nexus.common.boot.BootPrinter;
import dev.zellys.nexus.common.boot.BootReport;
import dev.zellys.nexus.common.translation.TranslationKey;
import dev.zellys.nexus.common.translation.Translator;
import dev.zellys.nexus.common.update.GitHubTagSource;
import dev.zellys.nexus.common.update.UpdateChecker;
import dev.zellys.nexus.config.ConfigMigrator;
import dev.zellys.nexus.config.NexusConfig;
import dev.zellys.nexus.config.RecommendedService;
import dev.zellys.nexus.debug.DebugModule;
import dev.zellys.nexus.dialog.DialogManager;
import dev.zellys.nexus.toolkit.ToolkitModule;
import dev.zellys.nexus.integration.IntegrationsModule;
import dev.zellys.nexus.inventory.InventoryModule;
import dev.zellys.nexus.itemedit.ItemEditModule;
import dev.zellys.nexus.join.JoinModule;
import dev.zellys.nexus.tab.TabModule;
import dev.zellys.nexus.tab.TabService;
import dev.zellys.nexus.thread.ThreadRouter;
import dev.zellys.nexus.world.WorldProfileService;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.bukkit.permissions.Permission;
import org.bukkit.permissions.PermissionDefault;
import org.bukkit.plugin.Plugin;
import org.bukkit.plugin.java.JavaPlugin;

public final class ZellysNexus extends JavaPlugin {
    private Translator translator;
    private DialogManager dialogs;
    private TabService tab;
    private dev.zellys.nexus.clans.ClanService clans;
    private dev.zellys.nexus.homes.HomesService homes;
    private dev.zellys.nexus.warps.WarpsService warps;
    private BanService bans;
    private dev.zellys.nexus.api.NexusApi api;
    private ZnRootCommand znCommand;
    private NexusConfig config;
    private CredentialLogFilter credentialFilter;
    private WorldProfileService worldProfiles;
    private final List<RootAliasCommand> rootAliases = new ArrayList<>();
    private dev.zellys.nexus.module.NexusModuleManager moduleManager;
    private dev.zellys.nexus.config.AutoReloadService autoReloadService;
    private final Map<String, List<org.bukkit.event.Listener>> moduleListeners = new java.util.concurrent.ConcurrentHashMap<>();

    @Override
    public void onEnable() {
        credentialFilter = CredentialLogFilter.install();
        if (!getDataFolder().exists()) {
            getDataFolder().mkdirs();
        }
        ConfigMigrator.migrate(this);
        RecommendedService.applyOnStart(this);
        this.config = NexusConfig.load(this);
        String language = config.language();
        boolean useDialogs = config.dialogs();

        registerTiers();
        long start = System.nanoTime();
        translator = new Translator(language);
        dialogs = new DialogManager();
        dialogs.useDialogs(useDialogs);
        znCommand = new ZnRootCommand(this, translator, dialogs);
        znCommand.registerHandler("recommended", "recommended", null, TranslationKey.CMD_RECOMMENDED_DESCRIPTION, new RecommendedCommand(this));
        znCommand.registerHandler("config", "cfg", "zn.admin", TranslationKey.MENU_ADMIN_CONFIG, new ConfigCommand(this));

        this.getLifecycleManager().registerEventHandler(io.papermc.paper.plugin.lifecycle.event.types.LifecycleEvents.COMMANDS, event -> {
            event.registrar().register("zn", "Zelly's Nexus", List.of(), znCommand);
        });

        long translationMs = (System.nanoTime() - start) / 1_000_000;
        List<BootReport.Integration> integrations = List.of(
                integration("PlaceholderAPI"),
                integration("LuckPerms"),
                integration("Geyser-Spigot"),
                integration("Floodgate"),
                blockProtIntegration());

        List<BootReport.Module> modules = new ArrayList<>();
        modules.add(new BootReport.Module("translation", BootReport.State.LOADED, translationMs));
        this.moduleManager = new dev.zellys.nexus.module.NexusModuleManager(this);
        modules.addAll(this.moduleManager.enableWanted(config));

        this.worldProfiles = new WorldProfileService(this);
        getServer().getServicesManager().register(WorldProfileService.class, this.worldProfiles, this, org.bukkit.plugin.ServicePriority.Normal);

        BootReport report = new BootReport(getDescription().getVersion(), integrations, modules);
        this.api = new dev.zellys.nexus.api.NexusApiImpl(this);
        getServer().getServicesManager().register(dev.zellys.nexus.api.NexusApi.class, this.api, this, org.bukkit.plugin.ServicePriority.Normal);
        getLogger().info(translator.get(TranslationKey.BOOT_VERSION, report.version()));
        PaperBoot.send(getServer().getConsoleSender(), BootPrinter.renderEcosystem(report, ecosystemPlugins(), translator));
        SetupNotice.refresh(this);
        SetupNotice.printBanner(this);
        getServer().getPluginManager().registerEvents(new SetupNoticeListener(this), this);
        dev.zellys.nexus.integration.HollowKraftBridge.init(this);

        this.autoReloadService = new dev.zellys.nexus.config.AutoReloadService(this);
        this.autoReloadService.start();
    }

    private void checkForUpdates() {
        String version = getDescription().getVersion();
        ThreadRouter.async(this, () -> {
            UpdateChecker.UpdateResult result = UpdateChecker.check(version, "Zaynr-Ecosystem/Zelly-s-Nexus",
                    new GitHubTagSource("Zaynr-Ecosystem/Zelly-s-Nexus"));
            if (result.status() == UpdateChecker.Status.UPDATE_AVAILABLE) {
                getLogger().info(translator.get(TranslationKey.UPDATE_AVAILABLE, result.latestVersion(), result.url()));
            } else if (result.status() == UpdateChecker.Status.CHECK_FAILED) {
                getLogger().fine(translator.get(TranslationKey.UPDATE_CHECK_FAILED));
            } else {
                getLogger().info(translator.get(TranslationKey.UPDATE_UPTODATE, version));
            }
        });
    }

    @Override
    public void onDisable() {
        if (autoReloadService != null) {
            autoReloadService.stop();
        }
        if (moduleManager != null) {
            moduleManager.disableAll();
        }
        for (List<org.bukkit.event.Listener> list : moduleListeners.values()) {
            for (org.bukkit.event.Listener l : list) {
                org.bukkit.event.HandlerList.unregisterAll(l);
            }
        }
        moduleListeners.clear();
        if (tab != null) {
            tab.clear();
        }
        if (credentialFilter != null) {
            credentialFilter.uninstall();
        }
        if (this.worldProfiles != null) {
            this.worldProfiles.clearCache();
            getServer().getServicesManager().unregister(WorldProfileService.class, this.worldProfiles);
        }
        if (this.api != null) {
            getServer().getServicesManager().unregister(dev.zellys.nexus.api.NexusApi.class, this.api);
        }
        dev.zellys.nexus.integration.HollowKraftBridge.shutdown(this);
        getLogger().info(translator.get(TranslationKey.PLUGIN_DISABLED));
    }

    public void registerEvents(String moduleId, org.bukkit.event.Listener listener) {
        if (moduleId != null && listener != null) {
            moduleListeners.computeIfAbsent(moduleId.toLowerCase(java.util.Locale.ROOT), k -> new ArrayList<>()).add(listener);
            getServer().getPluginManager().registerEvents(listener, this);
        }
    }

    public void unregisterEvents(String moduleId) {
        if (moduleId == null) return;
        List<org.bukkit.event.Listener> list = moduleListeners.remove(moduleId.toLowerCase(java.util.Locale.ROOT));
        if (list != null) {
            for (org.bukkit.event.Listener listener : list) {
                org.bukkit.event.HandlerList.unregisterAll(listener);
            }
        }
    }

    public dev.zellys.nexus.module.NexusModuleManager moduleManager() {
        return moduleManager;
    }

    public boolean isModuleEnabled(String moduleId) {
        if (moduleManager != null) {
            return moduleManager.isModuleRunning(moduleId);
        }
        return config != null && config.isModuleEnabled(moduleId);
    }

    public Translator translator() {
        return translator;
    }

    public DialogManager dialogs() {
        return dialogs;
    }

    public dev.zellys.nexus.clans.ClanService clans() {
        return clans;
    }

    public void setClanService(dev.zellys.nexus.clans.ClanService clans) {
        this.clans = clans;
    }

    public dev.zellys.nexus.homes.HomesService homes() {
        return homes;
    }

    public void setHomesService(dev.zellys.nexus.homes.HomesService homes) {
        this.homes = homes;
    }

    public dev.zellys.nexus.warps.WarpsService warps() {
        return warps;
    }

    public void setWarpsService(dev.zellys.nexus.warps.WarpsService warps) {
        this.warps = warps;
    }

    public TabService tab() {
        return tab;
    }

    public void setTabService(TabService tab) {
        this.tab = tab;
    }

    public BanService bans() {
        return bans;
    }

    public void setBanService(BanService bans) {
        this.bans = bans;
    }

    public dev.zellys.nexus.join.JoinService join() {
        return dev.zellys.nexus.join.JoinModule.service();
    }

    public ZnRootCommand znCommand() {
        return znCommand;
    }

    public NexusConfig config() {
        return config;
    }

    public WorldProfileService worldProfiles() {
        return worldProfiles;
    }

    private final List<Runnable> reloadListeners = new ArrayList<>();

    public void onReload(Runnable runnable) {
        reloadListeners.add(runnable);
    }

    public boolean reloadConfiguration() {
        reloadConfig();
        NexusConfig newConfig = NexusConfig.load(this);
        String language = newConfig.language();
        boolean useDialogs = newConfig.dialogs();
        this.translator = new Translator(language);
        if (this.dialogs != null) {
            this.dialogs.useDialogs(useDialogs);
        }
        if (this.znCommand != null) {
            this.znCommand.updateTranslator(this.translator);
        }
        for (RootAliasCommand alias : rootAliases) {
            alias.updateTranslator(this.translator);
        }
        if (this.worldProfiles != null) {
            this.worldProfiles.clearCache();
        }
        this.config = newConfig;
        if (this.moduleManager != null) {
            this.moduleManager.syncModules(newConfig);
        }
        for (Runnable runnable : reloadListeners) {
            runnable.run();
        }
        if (this.autoReloadService != null) {
            this.autoReloadService.start();
        }
        SetupNotice.refresh(this);
        dev.zellys.nexus.integration.HollowKraftBridge.broadcastHubData();
        return false;
    }

    public void registerRootAlias(String label, SubcommandHandler handler) {
        String module = ZnRootCommand.moduleFor(label);
        RootAliasCommand alias = new RootAliasCommand(handler, translator, znCommand.loginGate(), () -> isModuleEnabled(module), module);
        rootAliases.add(alias);
    }

    public List<RootAliasCommand> rootAliases() {
        return Collections.unmodifiableList(rootAliases);
    }

    public Set<String> registerRootAliases(Map<String, SubcommandHandler> aliases) {
        Map<String, SubcommandHandler> enabled = config.commands().enabled(aliases);
        enabled.forEach(this::registerRootAlias);
        return new LinkedHashSet<>(enabled.keySet());
    }

    public void permission(String node, PermissionDefault def, String... children) {
        if (getServer().getPluginManager().getPermission(node) == null) {
            Map<String, Boolean> granted = new LinkedHashMap<>();
            for (String child : children) {
                granted.put(child, true);
            }
            getServer().getPluginManager().addPermission(new Permission(node, def, granted));
        }
    }

    private void registerTiers() {
        permission("zn.admin", PermissionDefault.OP, "zn.admin.t1");
        permission("zn.admin.t1", PermissionDefault.OP);
        permission("zn.admin.t2", PermissionDefault.OP, "zn.admin.t1");
        permission("zn.admin.t3", PermissionDefault.OP, "zn.admin.t2");
        permission("zn.admin.owner", PermissionDefault.OP, "zn.admin.t3");
        permission("zn.admin.custom", PermissionDefault.FALSE);
    }

    private List<BootReport.EcosystemPlugin> ecosystemPlugins() {
        return List.of(
                ecosystemPlugin("Zelly's Guard", "ZellysGuard"),
                new BootReport.EcosystemPlugin("Zelly's Nexus", getDescription().getVersion(), BootReport.EcosystemState.LOADED),
                blockProtEcosystem());
    }

    private BootReport.EcosystemPlugin blockProtEcosystem() {
        Plugin plugin = getServer().getPluginManager().getPlugin("BlockProtReloaded");
        if (plugin == null) {
            plugin = getServer().getPluginManager().getPlugin("BlockProt");
        }
        return ecosystemPlugin("BlockProt Reloaded", plugin);
    }

    private BootReport.EcosystemPlugin ecosystemPlugin(String name, String id) {
        return ecosystemPlugin(name, getServer().getPluginManager().getPlugin(id));
    }

    private BootReport.EcosystemPlugin ecosystemPlugin(String name, Plugin plugin) {
        if (plugin == null) {
            return new BootReport.EcosystemPlugin(name, "", BootReport.EcosystemState.MISSING);
        }
        return new BootReport.EcosystemPlugin(name, plugin.getDescription().getVersion(), BootReport.EcosystemState.LOADED);
    }

    private BootReport.Integration integration(String name) {
        Plugin plugin = getServer().getPluginManager().getPlugin(name);
        return new BootReport.Integration(name, plugin != null && plugin.isEnabled());
    }

    private BootReport.Integration blockProtIntegration() {
        boolean bp = getServer().getPluginManager().getPlugin("BlockProt") != null
                || getServer().getPluginManager().getPlugin("BlockProtReloaded") != null;
        return new BootReport.Integration("BlockProt Reloaded", bp);
    }
}
