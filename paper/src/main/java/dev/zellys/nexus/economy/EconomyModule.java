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
package dev.zellys.nexus.economy;

import dev.zellys.nexus.text.ConsoleLog;
import dev.zellys.nexus.ZellysNexus;
import dev.zellys.nexus.command.MenuRegistry;
import dev.zellys.nexus.command.ZnRootCommand;
import dev.zellys.nexus.common.translation.TranslationKey;
import dev.zellys.nexus.config.ModulePaths;
import dev.zellys.nexus.dialog.NexusDialogStyles;
import dev.zellys.nexus.thread.ThreadRouter;
import java.io.File;
import java.io.IOException;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;
import net.kyori.adventure.text.Component;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.permissions.PermissionDefault;

public final class EconomyModule {
    public static final String ID = "economy";
    public static final List<String> COMMANDS = List.of("balance", "pay", "baltop", "eco", "economy");
    private static volatile EconomyService active;
    private static volatile ZellysNexus owner;
    private static volatile boolean vaultRegistered;
    private static final AtomicBoolean saving = new AtomicBoolean();

    private EconomyModule() {
    }

    public static EconomyService service() {
        return active;
    }

    public static long enable(ZellysNexus plugin, ZnRootCommand znCommand) {
        long start = System.nanoTime();
        File config = dev.zellys.nexus.config.ModuleLayout.configFile(plugin.getDataFolder(), "economy");
        EconomyService service = new EconomyService(
            ModulePaths.resolveDataFile(plugin.getDataFolder().toPath(), ID, "balances.yml"),
            EconomyService.Settings.load(config));
        active = service;
        owner = plugin;
        plugin.onPlayerErase(ID, person -> service.forget(person.ids()));
        plugin.onModuleReload(ID, () -> service.update(EconomyService.Settings.load(config)));
        plugin.permission(EconomyCommands.PERM_BALANCE, PermissionDefault.TRUE);
        plugin.permission(EconomyCommands.PERM_PAY, PermissionDefault.TRUE);
        plugin.permission(EconomyCommands.PERM_TOP, PermissionDefault.TRUE);
        plugin.permission(EconomyCommands.PERM_BALANCE_OTHERS, PermissionDefault.OP);
        plugin.permission(EconomyCommands.PERM_ADMIN, PermissionDefault.OP,
            EconomyCommands.PERM_BALANCE, EconomyCommands.PERM_BALANCE_OTHERS, EconomyCommands.PERM_PAY, EconomyCommands.PERM_TOP);
        EconomyCommands commands = new EconomyCommands(plugin, service);
        for (org.bukkit.entity.Player online : plugin.getServer().getOnlinePlayers()) {
            service.createAccount(online.getUniqueId(), online.getName());
        }
        plugin.registerEvents(ID, new Listener() {
            @EventHandler(priority = EventPriority.MONITOR)
            public void onJoin(PlayerJoinEvent event) {
                if (dev.zellys.nexus.OnlinePlayers.listed(event.getPlayer()) && service.createAccount(event.getPlayer().getUniqueId(), event.getPlayer().getName())) {
                    markDirty();
                }
            }
        });
        if (znCommand != null) {
            znCommand.registerHandler("balance", null, commands.balance());
            znCommand.registerHandler("pay", null, commands.pay());
            znCommand.registerHandler("paytoggle", null, commands.payToggle());
            znCommand.registerHandler("baltop", null, commands.baltop());
            znCommand.registerHandler("eco", null, commands.eco());
            znCommand.registerHandler("economy", null, commands.root());
            znCommand.menuRegistry().register(new MenuRegistry.MenuEntry(ID,
                p -> Component.text(plugin.translator().get(TranslationKey.ECONOMY_DIALOG_TITLE), NexusDialogStyles.PASTEL_GOLD),
                p -> EconomyDialog.show(plugin, p, service, commands),
                p -> p.hasPermission(EconomyCommands.PERM_BALANCE)));
        }
        if (service.settings().vault() && plugin.getServer().getPluginManager().isPluginEnabled("Vault")) {
            VaultHook.register(plugin, service);
            vaultRegistered = true;
            ConsoleLog.info(plugin, TranslationKey.CONSOLE_ECONOMY_VAULT_REGISTERED);
        }
        markDirty();
        return (System.nanoTime() - start) / 1_000_000;
    }

    public static void disable(ZellysNexus plugin) {
        EconomyService service = active;
        if (vaultRegistered) {
            VaultHook.unregister(plugin);
            vaultRegistered = false;
        }
        if (plugin.znCommand() != null) {
            for (String sub : COMMANDS) {
                plugin.znCommand().unregister(sub);
            }
            plugin.znCommand().menuRegistry().unregister(ID);
        }
        plugin.unregisterEvents(ID);
        flush(plugin, service);
        active = null;
        owner = null;
    }

    public static void markDirty() {
        ZellysNexus plugin = owner;
        EconomyService service = active;
        if (plugin == null || service == null || !plugin.isEnabled() || !saving.compareAndSet(false, true)) {
            return;
        }
        ThreadRouter.async(plugin, () -> {
            saving.set(false);
            flush(plugin, service);
        });
    }

    private static void flush(ZellysNexus plugin, EconomyService service) {
        if (service == null) {
            return;
        }
        try {
            service.saveIfDirty();
        } catch (IOException e) {
            ConsoleLog.severe(plugin, TranslationKey.CONSOLE_ECONOMY_SAVE_FAILED, e.getMessage());
        }
    }
}
