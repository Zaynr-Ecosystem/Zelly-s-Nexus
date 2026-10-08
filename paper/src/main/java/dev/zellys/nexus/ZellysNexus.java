/*
 * Copyright (c) 2026 Zar
 *
 * This file is part of Zelly's Nexus <https://github.com/VictorGugug/Zelly-s-Nexus>.
 *
 * Zelly's Nexus is licensed under the PolyForm Noncommercial License 1.0.0,
 * plus this project's additional terms. Both are included in full in the
 * LICENSE file at the root of this repository.
 */
package dev.zellys.nexus;

import dev.zellys.nexus.antibot.AntibotModule;
import dev.zellys.nexus.auth.AuthModule;
import dev.zellys.nexus.auth.CredentialLogFilter;
import dev.zellys.nexus.boot.ModuleLoader;
import dev.zellys.nexus.boot.PaperBoot;
import dev.zellys.nexus.chat.ChatModule;
import dev.zellys.nexus.clans.ClanModule;
import dev.zellys.nexus.command.RootAliasCommand;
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
import dev.zellys.nexus.debug.DebugModule;
import dev.zellys.nexus.dialog.DialogManager;
import dev.zellys.nexus.toolkit.ToolkitModule;
import dev.zellys.nexus.integration.IntegrationsModule;
import dev.zellys.nexus.inventory.InventoryModule;
import dev.zellys.nexus.itemedit.ItemEditModule;
import dev.zellys.nexus.tab.TabModule;
import dev.zellys.nexus.tab.TabService;
import dev.zellys.nexus.thread.ThreadRouter;
import java.util.ArrayList;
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
    private dev.zellys.nexus.api.NexusApi api;
    private ZnRootCommand znCommand;
    private NexusConfig config;
    private CredentialLogFilter credentialFilter;
    private final List<RootAliasCommand> rootAliases = new ArrayList<>();

    @Override
    public void onEnable() {
        credentialFilter = CredentialLogFilter.install();
        if (!getDataFolder().exists()) {
            getDataFolder().mkdirs();
        }
        ConfigMigrator.migrate(this);
        this.config = NexusConfig.load(this);
        String language = config.language();
        boolean useDialogs = config.dialogs();

        long start = System.nanoTime();
        translator = new Translator(language);
        dialogs = new DialogManager();
        dialogs.useDialogs(useDialogs);
        znCommand = new ZnRootCommand(this, translator, dialogs);

        this.getLifecycleManager().registerEventHandler(io.papermc.paper.plugin.lifecycle.event.types.LifecycleEvents.COMMANDS, event -> {
            event.registrar().register("zn", "Zelly's Nexus", List.of("nexus"), znCommand);
        });

        long translationMs = (System.nanoTime() - start) / 1_000_000;
        List<BootReport.Integration> integrations = List.of(
                integration("PlaceholderAPI"),
                integration("LuckPerms"),
                integration("Geyser-Spigot"),
                integration("Floodgate"));

        List<BootReport.Module> modules = new ArrayList<>();
        modules.add(new BootReport.Module("translation", BootReport.State.LOADED, translationMs));
        modules.add(ModuleLoader.load(this, translator, "auth", config.isModuleEnabled("auth"), () -> AuthModule.enable(this, znCommand, config.auth())));
        modules.add(ModuleLoader.load(this, translator, "antibot", config.isModuleEnabled("antibot"), () -> AntibotModule.enable(this, znCommand, config.antibot())));
        modules.add(ModuleLoader.load(this, translator, "toolkit", config.isModuleEnabled("toolkit"), () -> ToolkitModule.enable(this, znCommand, config.toolkit())));
        modules.add(ModuleLoader.load(this, translator, "chat", config.isModuleEnabled("chat"), () -> ChatModule.enable(this, znCommand, config.chat())));
        modules.add(ModuleLoader.load(this, translator, "inventory", config.isModuleEnabled("inventory"), () -> InventoryModule.enable(this, znCommand)));
        modules.add(ModuleLoader.load(this, translator, "clans", config.isModuleEnabled("clans"), () -> {
            long begun = System.nanoTime();
            clans = dev.zellys.nexus.clans.ClanModule.enable(this, znCommand, config.clans());
            return (System.nanoTime() - begun) / 1_000_000;
        }));
        modules.add(ModuleLoader.load(this, translator, "itemedit", config.isModuleEnabled("itemedit"), () -> ItemEditModule.enable(this, znCommand, config.itemedit())));
        modules.add(ModuleLoader.load(this, translator, "tab", config.isModuleEnabled("tab"), () -> {
            long begun = System.nanoTime();
            tab = TabModule.enable(this, znCommand, config.tab());
            return (System.nanoTime() - begun) / 1_000_000;
        }));
        modules.add(ModuleLoader.load(this, translator, "integrations", config.isModuleEnabled("integrations"), () -> IntegrationsModule.enable(this, znCommand)));
        modules.add(ModuleLoader.load(this, translator, "updater", config.isModuleEnabled("updater") && config.updater().checkOnBoot(), () -> {
            checkForUpdates();
            return 0L;
        }));
        modules.add(ModuleLoader.load(this, translator, "debug", config.isModuleEnabled("debug"), () -> DebugModule.enable(this, znCommand)));

        BootReport report = new BootReport(getDescription().getVersion(), integrations, modules);
        this.api = new dev.zellys.nexus.api.NexusApiImpl(this);
        getServer().getServicesManager().register(dev.zellys.nexus.api.NexusApi.class, this.api, this, org.bukkit.plugin.ServicePriority.Normal);
        getLogger().info(translator.get(TranslationKey.BOOT_VERSION, report.version()));
        PaperBoot.send(getServer().getConsoleSender(), BootPrinter.render(report, translator));
    }

    private void checkForUpdates() {
        String version = getDescription().getVersion();
        ThreadRouter.async(this, () -> {
            UpdateChecker.UpdateResult result = UpdateChecker.check(version, "VictorGugug/Zelly-s-Nexus",
                    new GitHubTagSource("VictorGugug/Zelly-s-Nexus"));
            if (result.status() == UpdateChecker.Status.UPDATE_AVAILABLE) {
                getLogger().info(translator.get(TranslationKey.UPDATE_AVAILABLE, result.latestVersion(), result.url()));
            } else if (result.status() == UpdateChecker.Status.CHECK_FAILED) {
                getLogger().warning(translator.get(TranslationKey.UPDATE_CHECK_FAILED));
            } else {
                getLogger().info(translator.get(TranslationKey.UPDATE_UPTODATE, version));
            }
        });
    }

    @Override
    public void onDisable() {
        if (tab != null) {
            tab.clear();
        }
        if (credentialFilter != null) {
            credentialFilter.uninstall();
        }
        if (this.api != null) {
            getServer().getServicesManager().unregister(dev.zellys.nexus.api.NexusApi.class, this.api);
        }
        getLogger().info(translator.get(TranslationKey.PLUGIN_DISABLED));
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

    public ZnRootCommand znCommand() {
        return znCommand;
    }

    public NexusConfig config() {
        return config;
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
        for (Runnable runnable : reloadListeners) {
            runnable.run();
        }
        boolean restartNeeded = this.config != null && List.of("auth", "antibot", "toolkit", "chat", "inventory", "clans", "itemedit", "tab", "integrations", "updater", "debug")
                .stream().anyMatch(mod -> this.config.isModuleEnabled(mod) != newConfig.isModuleEnabled(mod));
        if (restartNeeded) {
            getLogger().warning(translator.get(TranslationKey.CMD_RELOAD_RESTART_NEEDED));
        }
        this.config = newConfig;
        return restartNeeded;
    }

    public void registerRootAlias(String label, SubcommandHandler handler) {
        RootAliasCommand alias = new RootAliasCommand(handler, translator, znCommand.loginGate());
        rootAliases.add(alias);
        registerCommand(label, alias);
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

    private BootReport.Integration integration(String name) {
        Plugin plugin = getServer().getPluginManager().getPlugin(name);
        return new BootReport.Integration(name, plugin != null && plugin.isEnabled());
    }
}
