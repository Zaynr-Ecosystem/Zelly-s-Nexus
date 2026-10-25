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
import dev.zellys.nexus.thread.ThreadRouter;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import org.bukkit.Bukkit;

public final class UtilityDiagnostics implements DiagnosticGroup {
    @Override
    public String id() {
        return "utilities";
    }

    @Override
    public List<DiagnosticResult> run(ZellysNexus plugin) {
        List<DiagnosticResult> r = new ArrayList<>();
        CompletableFuture<Boolean> asyncDone = new CompletableFuture<>();
        ThreadRouter.async(plugin, () -> {
            boolean isAsync = !Bukkit.isGlobalTickThread();
            asyncDone.complete(isAsync);
        });

        try {
            boolean asyncOk = asyncDone.get(2, TimeUnit.SECONDS);
            if (asyncOk) {
                r.add(DiagnosticResult.pass(id(), "async_thread_routing"));
            } else {
                r.add(DiagnosticResult.fail(id(), "async_thread_routing", "Thread was global tick"));
            }
        } catch (Exception e) {
            r.add(DiagnosticResult.fail(id(), "async_thread_routing", e.getMessage()));
        }
        return r;
    }
}
