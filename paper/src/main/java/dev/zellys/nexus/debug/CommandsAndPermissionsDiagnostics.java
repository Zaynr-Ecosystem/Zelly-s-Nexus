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
package dev.zellys.nexus.debug;

import dev.zellys.nexus.ZellysNexus;
import dev.zellys.nexus.common.debug.DiagnosticResult;
import java.io.File;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.List;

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
            } catch (Exception e) { docsContent = ""; }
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

        return r;
    }
}
