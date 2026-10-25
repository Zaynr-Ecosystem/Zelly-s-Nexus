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
import dev.zellys.nexus.common.translation.Translator;
import java.util.ArrayList;
import java.util.List;

public final class LocalizationDiagnostics implements DiagnosticGroup {
    @Override
    public String id() {
        return "localization";
    }

    @Override
    public List<DiagnosticResult> run(ZellysNexus plugin) {
        List<DiagnosticResult> r = new ArrayList<>();
        Translator t = plugin.translator();
        if (t == null) {
            r.add(DiagnosticResult.fail(id(), "translator_present", "Translator is null"));
            return r;
        }
        r.add(DiagnosticResult.pass(id(), "translator_present"));

        int en = t.completion("en");
        if (en >= 100) {
            r.add(DiagnosticResult.pass(id(), "en_completion_100"));
        } else {
            r.add(DiagnosticResult.fail(id(), "en_completion_100", "en=" + en + "%"));
        }

        int es = t.completion("es");
        if (es >= 100) {
            r.add(DiagnosticResult.pass(id(), "es_completion_100"));
        } else {
            r.add(DiagnosticResult.fail(id(), "es_completion_100", "es=" + es + "%"));
        }
        return r;
    }
}
