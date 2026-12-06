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
package dev.zellys.nexus;

import dev.zellys.nexus.text.ConsoleLog;
import dev.zellys.nexus.auth.CredentialLogFilter;
import dev.zellys.nexus.ban.BanService;
import dev.zellys.nexus.boot.SetupNotice;
import dev.zellys.nexus.boot.SetupNoticeListener;
import dev.zellys.nexus.command.ConfigCommand;
import dev.zellys.nexus.command.ClientModCommand;
import dev.zellys.nexus.command.RecommendedCommand;
import dev.zellys.nexus.command.ZnRootCommand;
import dev.zellys.nexus.common.boot.BootPrinter;
import dev.zellys.nexus.common.boot.BootReport;
import dev.zellys.nexus.common.translation.TranslationKey;
import dev.zellys.nexus.common.translation.Translator;
import dev.zellys.nexus.config.ConfigMigrator;
import dev.zellys.nexus.config.NexusConfig;
import dev.zellys.nexus.config.RecommendedService;
import dev.zellys.nexus.dialog.DialogManager;
import dev.zellys.nexus.join.JoinModule;
import dev.zellys.nexus.tab.TabService;
import dev.zellys.nexus.thread.ThreadRouter;
import dev.zellys.nexus.world.WorldProfileService;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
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
    private dev.zellys.nexus.module.NexusModuleManager moduleManager;
    private dev.zellys.nexus.config.AutoReloadService autoReloadService;
    private dev.zellys.nexus.config.LogFiles logFiles;
    private final Map<String, List<org.bukkit.event.Listener>> moduleListeners = new java.util.concurrent.ConcurrentHashMap<>();

    @Override
    public void onEnable() {
        credentialFilter = CredentialLogFilter.install();
        if (!getDataFolder().exists()) {
            getDataFolder().mkdirs();
        }
        ConfigMigrator.migrate(this);
        RecommendedService.applyOnStart(this);
        this.logFiles = dev.zellys.nexus.config.LogFiles.install(getLogger(), getDataFolder().toPath(),
                getConfig().getBoolean("logs.file-enabled", true), getConfig().getInt("logs.retention-days", 14));
        this.config = NexusConfig.load(this);
        dev.zellys.nexus.metrics.PluginMetrics.start(this);
        String language = config.language();
        boolean useDialogs = config.dialogs();

        registerTiers();
        translator = new Translator(language);
        dev.zellys.nexus.text.ConsoleLog.use(translator);
        screens = new dev.zellys.nexus.screens.ScreensService(this);
        onReload(screens::reload);
        getServer().getPluginManager().registerEvents(new dev.zellys.nexus.screens.ScreensListener(screens), this);
        dialogs = new DialogManager();
        dialogs.useDialogs(useDialogs);
        znCommand = new ZnRootCommand(this, translator);
        znCommand.registerHandler("recommended", null, null, TranslationKey.CMD_RECOMMENDED_DESCRIPTION, new RecommendedCommand(this));
        permission(dev.zellys.nexus.guide.GuideService.PERMISSION, PermissionDefault.TRUE);
        guide = new dev.zellys.nexus.guide.GuideService(this);
        getServer().getPluginManager().registerEvents(new dev.zellys.nexus.guide.GuideListener(this, guide), this);
        znCommand.registerHandler("guide", null, dev.zellys.nexus.guide.GuideService.PERMISSION, null, new dev.zellys.nexus.guide.GuideCommand(guide));
        znCommand.menuRegistry().register(new dev.zellys.nexus.command.MenuRegistry.MenuEntry("guide",
                p -> net.kyori.adventure.text.Component.text(translator.getRaw("guide.menu_label")),
                p -> p.performCommand("zn guide"),
                p -> p.hasPermission(dev.zellys.nexus.guide.GuideService.PERMISSION) && guide.enabled()));
        znCommand.registerHandler("config", null, "zn.admin", TranslationKey.MENU_ADMIN_CONFIG, new ConfigCommand(this));
        permission(dev.zellys.nexus.command.ModulesCommand.PERMISSION, PermissionDefault.TRUE);
        znCommand.registerHandler("modules", null, dev.zellys.nexus.command.ModulesCommand.PERMISSION,
                TranslationKey.CMD_MODULES_DESCRIPTION, new dev.zellys.nexus.command.ModulesCommand(this));
        permission(dev.zellys.nexus.privacy.DataSubcommand.PERMISSION, PermissionDefault.OP);
        znCommand.registerHandler("data", null, dev.zellys.nexus.privacy.DataSubcommand.PERMISSION,
                TranslationKey.DATA_COMMAND_DESCRIPTION, new dev.zellys.nexus.privacy.DataSubcommand(this));
        permission(dev.zellys.nexus.privacy.MyDataSubcommand.PERMISSION, PermissionDefault.TRUE);
        znCommand.registerHandler("mydata", null, dev.zellys.nexus.privacy.MyDataSubcommand.PERMISSION,
                TranslationKey.MYDATA_COMMAND_DESCRIPTION, new dev.zellys.nexus.privacy.MyDataSubcommand(this));
        znCommand.menuRegistry().register(new dev.zellys.nexus.command.MenuRegistry.MenuEntry("mydata",
                p -> net.kyori.adventure.text.Component.text(translator.get(TranslationKey.MENU_MYDATA),
                        dev.zellys.nexus.dialog.NexusDialogStyles.PASTEL_MINT),
                p -> dev.zellys.nexus.dialog.MyDataDialog.show(this, p),
                p -> p.hasPermission(dev.zellys.nexus.privacy.MyDataSubcommand.PERMISSION)));
        znCommand.registerHandler("clientmod", null, ClientModCommand.PERMISSION, TranslationKey.CMD_CLIENTMOD_DESCRIPTION, new ClientModCommand(this));
        permission(ClientModCommand.PERMISSION, PermissionDefault.OP);
        znCommand.registerHandler("screens", null, dev.zellys.nexus.screens.ScreensService.PERMISSION,
                TranslationKey.CMD_SCREENS_DESCRIPTION, new dev.zellys.nexus.screens.ScreensCommand(this));
        znCommand.registerHandler("messages", null, dev.zellys.nexus.text.DeliverySettings.PERMISSION,
                TranslationKey.CMD_MESSAGES_DESCRIPTION, new dev.zellys.nexus.command.MessagesCommand(this));

        this.getLifecycleManager().registerEventHandler(io.papermc.paper.plugin.lifecycle.event.types.LifecycleEvents.COMMANDS, event -> {
            event.registrar().register("zn", "Zelly's Nexus", List.of(), znCommand);
        });

        List<BootReport.Integration> integrations = List.of(
                integration("PlaceholderAPI"),
                integration("LuckPerms"),
                integration("Geyser-Spigot"),
                floodgateIntegration(),
                blockProtIntegration());

        List<BootReport.Module> modules = new ArrayList<>();
        if (!ThreadRouter.REGIONIZED) {
            dev.zellys.nexus.tab.TabService.sweepTeams(getServer().getScoreboardManager().getMainScoreboard());
        }
        this.moduleManager = new dev.zellys.nexus.module.NexusModuleManager(this);
        modules.addAll(this.moduleManager.enableWanted(config));

        dev.zellys.nexus.privacy.Retention.schedule(this);
        dev.zellys.nexus.integration.ReflectionRegistry.logAtStartup(this);

        this.worldProfiles = new WorldProfileService(this);
        getServer().getServicesManager().register(WorldProfileService.class, this.worldProfiles, this, org.bukkit.plugin.ServicePriority.Normal);

        BootReport report = new BootReport(getPluginMeta().getVersion(), integrations, modules);
        this.api = new dev.zellys.nexus.api.NexusApiImpl(this);
        getServer().getServicesManager().register(dev.zellys.nexus.api.NexusApi.class, this.api, this, org.bukkit.plugin.ServicePriority.Normal);
        SetupNotice.refresh(this);
        getServer().getPluginManager().registerEvents(new dev.zellys.nexus.boot.BootBlock(this, report, this::ecosystemPlugins), this);
        getServer().getPluginManager().registerEvents(new SetupNoticeListener(this), this);
        getServer().getPluginManager().registerEvents(new dev.zellys.nexus.privacy.PiiListener(this), this);
        getServer().getPluginManager().registerEvents(new dev.zellys.nexus.command.CommandVisibilityListener(this), this);
        dev.zellys.nexus.dialog.DialogBridgeFactory.probeBedrockBridge(this);
        dev.zellys.nexus.integration.ClientModBridge.init(this);
        if (getServer().getPluginManager().isPluginEnabled("PlaceholderAPI")) {
            dev.zellys.nexus.integration.NexusPlaceholders.register(this);
        }
        dev.zellys.nexus.migration.ImportSubcommand.register(this);

        this.autoReloadService = new dev.zellys.nexus.config.AutoReloadService(this);
        this.autoReloadService.start();
    }

    @Override
    public void onDisable() {
        dev.zellys.nexus.config.LogFiles.uninstall(getLogger(), logFiles);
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
        org.bukkit.event.HandlerList.unregisterAll(this);
        reloadListeners.clear();
        moduleReloadHooks.clear();
        if (getServer() != null) {
            if (getServer().getGlobalRegionScheduler() != null) {
                getServer().getGlobalRegionScheduler().cancelTasks(this);
            }
            if (getServer().getAsyncScheduler() != null) {
                getServer().getAsyncScheduler().cancelTasks(this);
            }
        }
        if (!ThreadRouter.REGIONIZED && getServer() != null && getServer().getScoreboardManager() != null) {
            dev.zellys.nexus.tab.TabService.sweepTeams(getServer().getScoreboardManager().getMainScoreboard());
        }
        if (credentialFilter != null) {
            credentialFilter.uninstall();
        }
        if (this.worldProfiles != null) {
            this.worldProfiles.clearCache();
            if (getServer() != null && getServer().getServicesManager() != null) {
                getServer().getServicesManager().unregister(WorldProfileService.class, this.worldProfiles);
            }
        }
        if (this.api != null && getServer() != null && getServer().getServicesManager() != null) {
            getServer().getServicesManager().unregister(dev.zellys.nexus.api.NexusApi.class, this.api);
        }
        dev.zellys.nexus.integration.ClientModBridge.shutdown(this);
        dev.zellys.nexus.dialog.DialogActionGuard.clearAll();
        dev.zellys.nexus.dialog.PaperDialogs.clearState();
        dev.zellys.nexus.dialog.impl.ClientModDialogBridge.clearState();
        if (translator != null) {
            getLogger().info(translator.get(TranslationKey.PLUGIN_DISABLED));
        }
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

    private dev.zellys.nexus.screens.ScreensService screens;

    public dev.zellys.nexus.screens.ScreensService screens() {
        return screens;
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

    private dev.zellys.nexus.guide.GuideService guide;

    public dev.zellys.nexus.guide.GuideService guide() {
        return guide;
    }

    public boolean isClientModActive() {
        return dev.zellys.nexus.integration.ClientModBridge.currentEnvironment(this).isClientModActive();
    }

    public WorldProfileService worldProfiles() {
        return worldProfiles;
    }

    private final List<Runnable> reloadListeners = new ArrayList<>();

    public void onReload(Runnable runnable) {
        reloadListeners.add(runnable);
    }

    private final Map<String, Runnable> moduleReloadHooks = new java.util.concurrent.ConcurrentHashMap<>();

    public void onModuleReload(String moduleId, Runnable hook) {
        if (moduleId == null || hook == null) {
            return;
        }
        moduleReloadHooks.put(moduleId.toLowerCase(java.util.Locale.ROOT), hook);
    }

    public void clearModuleReload(String moduleId) {
        if (moduleId == null) {
            return;
        }
        moduleReloadHooks.remove(moduleId.toLowerCase(java.util.Locale.ROOT));
        eraseHooks.remove(moduleId.toLowerCase(java.util.Locale.ROOT));
    }

    private final Map<String, java.util.function.Consumer<dev.zellys.nexus.privacy.ErasedPlayer>> eraseHooks =
            new java.util.concurrent.ConcurrentHashMap<>();

    /** A running module drops one person from memory and saves, so a later save cannot bring the data back. */
    public void onPlayerErase(String moduleId, java.util.function.Consumer<dev.zellys.nexus.privacy.ErasedPlayer> hook) {
        if (moduleId == null || hook == null) {
            return;
        }
        eraseHooks.put(moduleId.toLowerCase(java.util.Locale.ROOT), hook);
    }

    /** Runs every erase hook; returns the modules whose hook failed. */
    public List<String> runPlayerErase(dev.zellys.nexus.privacy.ErasedPlayer person) {
        List<String> failed = new ArrayList<>();
        eraseHooks.forEach((module, hook) -> {
            try {
                hook.accept(person);
            } catch (RuntimeException e) {
                ConsoleLog.warning(this, TranslationKey.CONSOLE_ERASE_MODULE, module, e.getMessage());
                failed.add(module);
            }
        });
        return failed;
    }

    public boolean moduleRunning(String id) {
        return moduleManager != null && moduleManager.isModuleRunning(id);
    }

    private dev.zellys.nexus.auth.AdminAccess adminAccess;

    /** The admin access code that guards sensitive data, with the current limits of the auth settings. */
    public synchronized dev.zellys.nexus.auth.AdminAccess adminAccess() {
        if (adminAccess == null) {
            adminAccess = new dev.zellys.nexus.auth.AdminAccess(new dev.zellys.nexus.common.store.YamlStore(
                    dev.zellys.nexus.config.ModulePaths.resolveDataFile(getDataFolder().toPath(), "auth", "admin-access.yml")), null);
        }
        org.bukkit.configuration.file.YamlConfiguration cfg = org.bukkit.configuration.file.YamlConfiguration
                .loadConfiguration(dev.zellys.nexus.config.ModuleLayout.configFile(getDataFolder(), "auth"));
        adminAccess.update(cfg.getInt("admin-access.min-code-length", 6), cfg.getInt("admin-access.max-attempts", 3),
                cfg.getLong("admin-access.lockout-seconds", 300L));
        return adminAccess;
    }

    public dev.zellys.nexus.auth.AccessAudit accessAudit() {
        return new dev.zellys.nexus.auth.AccessAudit(
                dev.zellys.nexus.config.ModulePaths.logsDir(getDataFolder().toPath()).resolve("audit"));
    }

    public void runModuleReload(String moduleId) {
        if (moduleId == null) {
            return;
        }
        Runnable hook = moduleReloadHooks.get(moduleId.toLowerCase(java.util.Locale.ROOT));
        if (hook != null) {
            hook.run();
        }
    }

    public boolean reloadConfiguration() {
        reloadConfig();
        ConsoleLog.info(this, TranslationKey.CONSOLE_CONFIG_RELOADED);
        NexusConfig newConfig = NexusConfig.load(this);
        String language = newConfig.language();
        boolean useDialogs = newConfig.dialogs();
        this.translator = new Translator(language);
        dev.zellys.nexus.text.ConsoleLog.use(this.translator);
        if (this.dialogs != null) {
            this.dialogs.useDialogs(useDialogs);
        }
        if (this.znCommand != null) {
            this.znCommand.updateTranslator(this.translator);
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
        dev.zellys.nexus.integration.ClientModBridge.broadcastProfileState();
        dev.zellys.nexus.integration.ClientModBridge.broadcastHubData();
        dev.zellys.nexus.dialog.NexusDialogStyles.configure(getConfig());
        applyAdminTiers();
        dev.zellys.nexus.dialog.impl.ClientModDialogBridge.refreshOpen();
        return false;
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

    /** What zn.admin grants. With admin tiers off it grants every tier; on, only the first. */
    static String[] adminChildren(boolean tiersEnabled) {
        return new String[] {tiersEnabled ? "zn.admin.t1" : "zn.admin.owner",
                dev.zellys.nexus.screens.ScreensService.PERMISSION, dev.zellys.nexus.text.DeliverySettings.PERMISSION,
                "zn.admin.t1"};
    }

    /** Grants {@code zn.admin} the tiers the configuration asks for now, without a restart. */
    private void applyAdminTiers() {
        Permission admin = getServer().getPluginManager().getPermission("zn.admin");
        if (admin == null) {
            return;
        }
        Map<String, Boolean> wanted = new LinkedHashMap<>();
        for (String child : adminChildren(getConfig().getBoolean("admin_tiers.enabled", false))) {
            wanted.put(child, true);
        }
        if (!wanted.equals(admin.getChildren())) {
            admin.getChildren().clear();
            admin.getChildren().putAll(wanted);
            admin.recalculatePermissibles();
        }
    }

    private void registerTiers() {
        dev.zellys.nexus.dialog.NexusDialogStyles.configure(getConfig());
        permission(dev.zellys.nexus.screens.ScreensService.PERMISSION, PermissionDefault.OP);
        permission(dev.zellys.nexus.text.DeliverySettings.PERMISSION, PermissionDefault.OP);
        permission("zn.admin", PermissionDefault.OP, adminChildren(getConfig().getBoolean("admin_tiers.enabled", false)));
        permission("zn.admin.t1", PermissionDefault.OP);
        permission("zn.admin.t2", PermissionDefault.OP, "zn.admin.t1");
        permission("zn.admin.t3", PermissionDefault.OP, "zn.admin.t2");
        permission("zn.admin.owner", PermissionDefault.OP, "zn.admin.t3");
        permission("zn.admin.custom", PermissionDefault.FALSE);
    }

    private List<BootReport.EcosystemPlugin> ecosystemPlugins() {
        return List.of(
                ecosystemPlugin(BootPrinter.GUARD, "ZellysGuard"),
                new BootReport.EcosystemPlugin("Zelly's Nexus", getPluginMeta().getVersion(), BootReport.EcosystemState.LOADED),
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
        return new BootReport.EcosystemPlugin(name, plugin.getPluginMeta().getVersion(), BootReport.EcosystemState.LOADED);
    }

    private BootReport.Integration integration(String name) {
        Plugin plugin = getServer().getPluginManager().getPlugin(name);
        return new BootReport.Integration(name, plugin != null && plugin.isEnabled());
    }

    private BootReport.Integration floodgateIntegration() {
        Plugin plugin = getServer().getPluginManager().getPlugin("floodgate");
        if (plugin == null) {
            plugin = getServer().getPluginManager().getPlugin("Floodgate");
        }
        return new BootReport.Integration("Floodgate", plugin != null && plugin.isEnabled());
    }

    private BootReport.Integration blockProtIntegration() {
        boolean bp = getServer().getPluginManager().getPlugin("BlockProt") != null
                || getServer().getPluginManager().getPlugin("BlockProtReloaded") != null;
        return new BootReport.Integration("BlockProt Reloaded", bp);
    }
}
