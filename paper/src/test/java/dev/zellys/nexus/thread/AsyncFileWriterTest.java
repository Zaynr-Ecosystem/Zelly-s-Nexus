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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.logging.Logger;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** Homes and warps are written off the command thread, coalesced, with a temp file moved into place. */
class AsyncFileWriterTest {
    @TempDir
    Path dir;

    @Test
    void writeReturnsBeforeTheFileExistsAndTheTaskWritesIt() throws Exception {
        List<Runnable> queue = new ArrayList<>();
        Path file = dir.resolve("homes.yml");
        AsyncFileWriter writer = new AsyncFileWriter(file, (p, e) -> { }, queue::add);
        writer.write("a: 1\n");
        assertFalse(Files.exists(file), "nothing is written on the calling thread");
        queue.removeFirst().run();
        assertEquals("a: 1\n", Files.readString(file));
        assertFalse(Files.exists(dir.resolve("homes.yml.tmp")));
    }

    @Test
    void aMissingFolderIsCreatedBeforeTheFirstWrite() throws Exception {
        Path file = dir.resolve("data").resolve("travel").resolve("homes.yml");
        List<IOException> errors = new ArrayList<>();
        AsyncFileWriter writer = new AsyncFileWriter(file, (p, e) -> errors.add(e), Runnable::run);
        writer.write("h: 1\n");
        assertEquals(List.of(), errors);
        assertEquals("h: 1\n", Files.readString(file));
    }

    @Test
    void aBurstOfChangesIsOneTaskAndOneWriteOfTheNewestText() throws Exception {
        List<Runnable> queue = new ArrayList<>();
        Path file = dir.resolve("warps.yml");
        AsyncFileWriter writer = new AsyncFileWriter(file, (p, e) -> { }, queue::add);
        writer.write("v: 1\n");
        writer.write("v: 2\n");
        writer.write("v: 3\n");
        assertEquals(1, queue.size());
        queue.removeFirst().run();
        assertEquals("v: 3\n", Files.readString(file));
        assertEquals(0, queue.size());
    }

    @Test
    void flushWritesPendingTextOnTheCallingThread() throws Exception {
        Path file = dir.resolve("flush.yml");
        AsyncFileWriter writer = new AsyncFileWriter(file, (p, e) -> { }, task -> { });
        writer.write("x: 1\n");
        writer.flush();
        assertEquals("x: 1\n", Files.readString(file));
    }

    @Test
    void aChangeArrivingDuringTheWriteIsScheduledAgain() throws Exception {
        List<Runnable> queue = new ArrayList<>();
        Path file = dir.resolve("late.yml");
        AsyncFileWriter[] holder = new AsyncFileWriter[1];
        holder[0] = new AsyncFileWriter(file, (p, e) -> { }, queue::add);
        holder[0].write("n: 1\n");
        Runnable first = queue.removeFirst();
        first.run();
        holder[0].write("n: 2\n");
        assertEquals(1, queue.size());
        queue.removeFirst().run();
        assertEquals("n: 2\n", Files.readString(file));
    }
}
