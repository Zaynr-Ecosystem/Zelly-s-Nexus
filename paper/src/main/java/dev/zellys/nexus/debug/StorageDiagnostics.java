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
import java.io.File;
import java.util.ArrayList;
import java.util.List;

public final class StorageDiagnostics implements DiagnosticGroup {
    @Override
    public String id() {
        return "storage";
    }

    @Override
    public List<DiagnosticResult> run(ZellysNexus plugin) {
        List<DiagnosticResult> r = new ArrayList<>();
        File dataFolder = plugin.getDataFolder();
        if (dataFolder.exists() && dataFolder.canWrite()) {
            r.add(DiagnosticResult.pass(id(), "data_folder_writable"));
        } else {
            r.add(DiagnosticResult.fail(id(), "data_folder_writable", "Cannot write to " + dataFolder));
        }

        File configFile = new File(dataFolder, "config.yml");
        if (configFile.exists()) {
            r.add(DiagnosticResult.pass(id(), "config_file_present"));
        } else {
            r.add(DiagnosticResult.fail(id(), "config_file_present", "Missing config.yml"));
        }
        return r;
    }
}
