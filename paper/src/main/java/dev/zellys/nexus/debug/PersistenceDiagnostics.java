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
import dev.zellys.nexus.common.store.YamlStore;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public final class PersistenceDiagnostics implements DiagnosticGroup {
    @Override
    public String id() {
        return "persistence";
    }

    @Override
    public List<DiagnosticResult> run(ZellysNexus plugin) {
        List<DiagnosticResult> r = new ArrayList<>();
        Path temp = null;
        try {
            temp = Files.createTempFile("zn-persist-test", ".yml");
            YamlStore store = new YamlStore(temp);
            Map<String, Object> map = new HashMap<>();
            map.put("nexus_key", "nexus_val");
            map.put("sub", Map.of("active", true));
            store.save(map);

            Map<String, Object> back = store.load();
            if ("nexus_val".equals(back.get("nexus_key")) && back.get("sub") instanceof Map) {
                r.add(DiagnosticResult.pass(id(), "yaml_roundtrip"));
            } else {
                r.add(DiagnosticResult.fail(id(), "yaml_roundtrip", "Data corrupted on load"));
            }
        } catch (Exception e) {
            r.add(DiagnosticResult.fail(id(), "yaml_roundtrip", e.getMessage()));
        } finally {
            if (temp != null) {
                try {
                    Files.deleteIfExists(temp);
                } catch (Exception ignored) {}
            }
        }
        return r;
    }
}
