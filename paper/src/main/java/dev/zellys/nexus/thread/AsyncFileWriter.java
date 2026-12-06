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

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.BiConsumer;
import java.util.function.Consumer;

/**
 * Writes a text file off the calling thread. The caller builds the full text from its own data on its own thread;
 * newer text replaces older text that has not been written yet, so a burst of changes costs one write.
 * The write goes to a temporary file first and is moved over the target, so a crash never leaves half a file.
 */
public final class AsyncFileWriter {
    private final Path file;
    private final BiConsumer<Path, IOException> onError;
    private final Consumer<Runnable> executor;
    private final AtomicReference<String> pending = new AtomicReference<>();
    private final AtomicBoolean scheduled = new AtomicBoolean();
    private final Object ioLock = new Object();

    /**
     * @param onError told which file failed and why, on the writing thread
     * @param executor runs a task off the calling thread (the plugin's async scheduler, or a direct call in tests)
     */
    public AsyncFileWriter(Path file, BiConsumer<Path, IOException> onError, Consumer<Runnable> executor) {
        this.file = file;
        this.onError = onError;
        this.executor = executor;
    }

    /** The executor for a plugin: its async scheduler while enabled, the calling thread otherwise (tests, shutdown). */
    public static Consumer<Runnable> on(org.bukkit.plugin.Plugin plugin) {
        return task -> {
            if (plugin != null && plugin.isEnabled() && plugin.getServer() != null) {
                ThreadRouter.async(plugin, task);
            } else {
                task.run();
            }
        };
    }

    /** Queues {@code text} for writing; returns at once. */
    public void write(String text) {
        pending.set(text);
        if (scheduled.compareAndSet(false, true)) {
            executor.accept(this::drain);
        }
    }

    /** Writes any queued text now, on the calling thread. Used on shutdown, when the scheduler no longer runs tasks. */
    public void flush() {
        String text = pending.getAndSet(null);
        if (text != null) {
            store(text);
        }
    }

    private void drain() {
        try {
            flush();
        } finally {
            scheduled.set(false);
            if (pending.get() != null && scheduled.compareAndSet(false, true)) {
                executor.accept(this::drain);
            }
        }
    }

    private void store(String text) {
        synchronized (ioLock) {
            try {
                Files.createDirectories(file.toAbsolutePath().getParent());
                Path tmp = file.resolveSibling(file.getFileName() + ".tmp");
                Files.writeString(tmp, text);
                Files.move(tmp, file, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
            } catch (IOException e) {
                onError.accept(file, e);
            }
        }
    }
}
