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
package dev.zellys.nexus.thread;

import dev.zellys.nexus.common.translation.TranslationKey;
import dev.zellys.nexus.text.ConsoleLog;
import java.util.concurrent.CompletableFuture;
import java.util.logging.Level;
import java.util.logging.Logger;

/** An exception inside an async callback is logged with its cause instead of vanishing with the future. */
public final class AsyncFailures {
    private static final Logger LOGGER = Logger.getLogger("ZellysNexus");

    private AsyncFailures() {
    }

    public static <T> CompletableFuture<T> logged(CompletableFuture<T> future) {
        return future.exceptionally(error -> {
            LOGGER.log(Level.WARNING, ConsoleLog.text(TranslationKey.CONSOLE_ASYNC_FAILED, String.valueOf(error)), error);
            return null;
        });
    }
}
