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
import dev.zellys.nexus.common.debug.DiagnosticResult;
import java.io.File;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public final class CommandsAndPermissionsDiagnostics implements DiagnosticGroup {

    private static final List<String> CORE_MODULES = List.of(
        "auth", "antibot", "toolkit", "chat", "inventory", "clans", "itemedit", "tab", "integrations", "debug"
    );

    @Override
    public String id() {
        return "commands_permissions";
    }

    @Override
    public List<DiagnosticResult> run(ZellysNexus plugin) {
        List<DiagnosticResult> r = new ArrayList<>();
        if (plugin.znCommand() == null) {
            r.add(DiagnosticResult.fail(id(), "zn_root_command", "znCommand is null"));
            return r;
        }
        r.add(DiagnosticResult.pass(id(), "zn_root_command"));

        File docsFile = new File(plugin.getDataFolder().getParentFile().getParentFile(), "DOCS/COMMANDS.md");
        if (!docsFile.exists()) {
            docsFile = new File("DOCS/COMMANDS.md");
        }
        String docsContent = "";
        if (docsFile.exists()) {
            try {
                docsContent = Files.readString(docsFile.toPath());
            } catch (Exception ignored) {}
        }

        for (String mod : CORE_MODULES) {
            if (!docsContent.isEmpty()) {
                if (docsContent.contains("`/zn " + mod + "`") || docsContent.contains("/zn " + mod)) {
                    r.add(DiagnosticResult.pass(id(), "docs_module_" + mod));
                } else {
                    r.add(DiagnosticResult.fail(id(), "docs_module_" + mod, "Module /zn " + mod + " not documented in DOCS/COMMANDS.md"));
                }
            } else {
                r.add(DiagnosticResult.pass(id(), "module_" + mod));
            }
        }

        List<RootAliasCommand> aliases = plugin.rootAliases();
        r.add(DiagnosticResult.pass(id(), "commands_count_" + aliases.size()));

        int aliasIndex = 0;
        Set<String> checkedPerms = new HashSet<>();
        for (RootAliasCommand alias : aliases) {
            aliasIndex++;
            String perm = alias.permission();
            if (perm == null || perm.isBlank()) {
                r.add(DiagnosticResult.fail(id(), "perm_alias_" + aliasIndex, "Alias missing permission node"));
            } else {
                if (checkedPerms.add(perm)) {
                    r.add(DiagnosticResult.pass(id(), "perm_" + perm.replace("zn.", "").replace('.', '_')));
                }
            }
        }

        return r;
    }
}
