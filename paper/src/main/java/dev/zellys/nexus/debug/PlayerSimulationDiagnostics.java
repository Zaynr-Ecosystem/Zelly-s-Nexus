/*
 * Copyright (c) 2026 Zar
 *
 * This file is part of Zelly's Nexus <https://github.com/Zaynr-Ecosystem/Zelly-s-Nexus>.
 *
 * Zelly's Nexus is licensed under the PolyForm Noncommercial License 1.0.0,
 * plus this project's additional terms. Both are included in full in the
 * LICENSE file at the root of this repository.
 */
package dev.zellys.nexus.debug;

import dev.zellys.nexus.ZellysNexus;
import dev.zellys.nexus.command.RootAliasCommand;
import dev.zellys.nexus.command.ZnRootCommand;
import dev.zellys.nexus.common.debug.DiagnosticResult;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

public final class PlayerSimulationDiagnostics implements DiagnosticGroup {

    @Override
    public String id() {
        return "player_simulation";
    }

    @Override
    public List<DiagnosticResult> run(ZellysNexus plugin) {
        List<DiagnosticResult> r = new ArrayList<>();
        List<Component> allowedMsgs = new ArrayList<>();
        List<Component> deniedMsgs = new ArrayList<>();

        Player allowedPlayer = createMockPlayer(UUID.randomUUID(), "AllowedTester", true, allowedMsgs);
        Player deniedPlayer = createMockPlayer(UUID.randomUUID(), "DeniedTester", false, deniedMsgs);
        CommandSourceStack allowedSource = createSource(allowedPlayer);
        CommandSourceStack deniedSource = createSource(deniedPlayer);

        ZnRootCommand root = plugin.znCommand();
        if (root != null) {
            Map<String, ZnRootCommand.ModuleInfo> modules = root.modules();
            Set<String> seenModules = new HashSet<>();
            for (Map.Entry<String, ZnRootCommand.ModuleInfo> entry : modules.entrySet()) {
                String mod = entry.getValue().module();
                if (!seenModules.add(mod)) continue;

                try {
                    allowedMsgs.clear();
                    root.execute(allowedSource, new String[]{mod});
                    root.execute(allowedSource, new String[]{mod, "test_bad_arg_999"});
                    root.suggest(allowedSource, new String[]{mod, ""});

                    deniedMsgs.clear();
                    root.execute(deniedSource, new String[]{mod});

                    r.add(DiagnosticResult.pass(id(), "zn_module_" + mod));
                } catch (Throwable t) {
                    r.add(DiagnosticResult.fail(id(), "zn_module_" + mod, t.getMessage()));
                }
            }
        }

        List<RootAliasCommand> aliases = plugin.rootAliases();
        int aliasIndex = 0;
        for (RootAliasCommand alias : aliases) {
            aliasIndex++;
            String name = "alias_" + aliasIndex;
            try {
                if (alias.permission() != null && !alias.permission().isBlank()) {
                    name = alias.permission().replace("zn.", "").replace('.', '_');
                }

                allowedMsgs.clear();
                alias.execute(allowedSource, new String[]{});
                alias.execute(allowedSource, new String[]{"invalid_arg_999"});
                Collection<String> completions = alias.suggest(allowedSource, new String[]{""});
                if (completions == null) {
                    r.add(DiagnosticResult.fail(id(), "cmd_sim_" + name, "Tab completion returned null"));
                    continue;
                }

                deniedMsgs.clear();
                alias.execute(deniedSource, new String[]{});

                r.add(DiagnosticResult.pass(id(), "cmd_sim_" + name));
            } catch (Throwable t) {
                r.add(DiagnosticResult.fail(id(), "cmd_sim_" + name, t.getMessage()));
            }
        }

        return r;
    }

    private Player createMockPlayer(UUID uuid, String name, boolean allowAllPerms, List<Component> received) {
        return (Player) Proxy.newProxyInstance(
            Player.class.getClassLoader(),
            new Class<?>[]{Player.class},
            (proxy, method, args) -> {
                String mName = method.getName();
                if ("getName".equals(mName)) return name;
                if ("getUniqueId".equals(mName)) return uuid;
                if ("hasPermission".equals(mName)) return allowAllPerms;
                if ("isOp".equals(mName)) return allowAllPerms;
                if ("sendMessage".equals(mName)) {
                    if (args != null && args.length > 0 && args[0] instanceof Component c) {
                        received.add(c);
                    }
                    return null;
                }
                if ("getServer".equals(mName)) return Bukkit.getServer();
                if ("getWorld".equals(mName)) {
                    return Bukkit.getWorlds().isEmpty() ? null : Bukkit.getWorlds().get(0);
                }
                if ("getLocation".equals(mName)) {
                    return Bukkit.getWorlds().isEmpty() ? new Location(null, 0, 64, 0) : Bukkit.getWorlds().get(0).getSpawnLocation();
                }
                if ("isOnline".equals(mName)) return true;
                if ("isValid".equals(mName)) return true;
                if ("equals".equals(mName)) return proxy == (args != null && args.length > 0 ? args[0] : null);
                if ("hashCode".equals(mName)) return uuid.hashCode();
                if ("toString".equals(mName)) return "MockPlayer[" + name + "]";
                if (method.getReturnType().equals(boolean.class)) return allowAllPerms;
                return defaultValue(method.getReturnType());
            }
        );
    }

    private CommandSourceStack createSource(CommandSender sender) {
        return (CommandSourceStack) Proxy.newProxyInstance(
            CommandSourceStack.class.getClassLoader(),
            new Class<?>[]{CommandSourceStack.class},
            (proxy, method, args) -> {
                if ("getSender".equals(method.getName())) return sender;
                if ("getLocation".equals(method.getName())) {
                    return Bukkit.getWorlds().isEmpty() ? new Location(null, 0, 64, 0) : Bukkit.getWorlds().get(0).getSpawnLocation();
                }
                if ("equals".equals(method.getName())) return proxy == (args != null && args.length > 0 ? args[0] : null);
                if ("hashCode".equals(method.getName())) return System.identityHashCode(proxy);
                if ("toString".equals(method.getName())) return "MockSource[" + sender.getName() + "]";
                return defaultValue(method.getReturnType());
            }
        );
    }

    private static Object defaultValue(Class<?> type) {
        if (type == boolean.class) return false;
        if (type == int.class) return 0;
        if (type == long.class) return 0L;
        if (type == double.class) return 0.0;
        return null;
    }
}
