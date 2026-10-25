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
import dev.zellys.nexus.common.debug.DiagnosticResult;
import java.util.ArrayList;
import java.util.List;

public final class ConfigurationDiagnostics implements DiagnosticGroup {
    @Override
    public String id() {
        return "configuration";
    }

    @Override
    public List<DiagnosticResult> run(ZellysNexus plugin) {
        List<DiagnosticResult> r = new ArrayList<>();
        if (plugin.config() != null) {
            r.add(DiagnosticResult.pass(id(), "config_loaded"));
            r.add(DiagnosticResult.pass(id(), "language_" + plugin.config().language()));
            r.add(DiagnosticResult.pass(id(), "dialogs_enabled_" + plugin.config().dialogs()));
        } else {
            r.add(DiagnosticResult.fail(id(), "config_loaded", "Config is null"));
        }
        return r;
    }
}
