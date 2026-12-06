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

package dev.zellys.nexus.network;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.regex.Pattern;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;

/**
 * Fails when source code uses a network API in a file that is not listed here, so a new outgoing call
 * cannot ship without an entry in {@link NetworkCall}, a config switch and a line in {@code legal/PRIVACY.md}.
 */
class NetworkCallScanTest {
    private static final Pattern NETWORK_API = Pattern.compile(
            "java\\.net\\.http|HttpClient|HttpURLConnection|URLConnection|\\.openConnection\\(|\\.openStream\\(|"
                    + "new\\s+Socket\\(|new\\s+ServerSocket\\(|DatagramSocket|SocketChannel|WebSocket|"
                    + "java\\.sql\\.|DriverManager|jdbc:|org\\.bstats\\.bukkit\\.Metrics|new\\s+Metrics\\(|"
                    + "InetAddress\\.getBy|JDABuilder|WebhookClient");

    /** The only files allowed to reach the network, each with the call that covers it. */
    private static final Map<String, NetworkCall> ALLOWED = Map.of(
            "common/update/GitHubTagSource.java", NetworkCall.UPDATER,
            "auth/MojangResolver.java", NetworkCall.MOJANG,
            "metrics/PluginMetrics.java", NetworkCall.METRICS);

    private static final Path MAIN = Path.of("src/main/java");
    private static final Path COMMON = Path.of("..", "common", "src", "main", "java");
    private static final Path API = Path.of("..", "api", "src", "main", "java");
    private static final Path PRIVACY = Path.of("..", "legal", "PRIVACY.md");

    @Test
    void everyNetworkApiUseIsListed() throws IOException {
        Map<String, NetworkCall> found = new TreeMap<>();
        List<String> unlisted = new ArrayList<>();
        for (Path root : List.of(MAIN, COMMON, API)) {
            if (!Files.isDirectory(root)) {
                continue;
            }
            try (Stream<Path> files = Files.walk(root)) {
                for (Path file : (Iterable<Path>) files.filter(f -> f.toString().endsWith(".java"))::iterator) {
                    String text = Files.readString(file, StandardCharsets.UTF_8);
                    if (!NETWORK_API.matcher(text).find()) {
                        continue;
                    }
                    String rel = relative(root, file);
                    NetworkCall call = ALLOWED.get(rel);
                    if (call == null) {
                        unlisted.add(rel);
                    } else {
                        found.put(rel, call);
                    }
                }
            }
        }
        assertTrue(unlisted.isEmpty(), "Network API used without an entry in NetworkCall and legal/PRIVACY.md: " + unlisted);
        assertEquals(ALLOWED.keySet(), found.keySet(), "A listed file no longer uses the network: remove it from ALLOWED");
    }

    @Test
    void everyCallHasASwitchInTheShippedConfig() throws IOException {
        String config = Files.readString(Path.of("src", "main", "resources", "config.yml"), StandardCharsets.UTF_8);
        for (NetworkCall call : NetworkCall.values()) {
            String leaf = call.configKey().substring(call.configKey().indexOf('.') + 1);
            assertTrue(config.contains("  " + leaf + ": true"), call + " has no default-on switch " + call.configKey());
        }
    }

    @Test
    void privacyFileListsExactlyTheseCalls() throws IOException {
        String privacy = Files.readString(PRIVACY, StandardCharsets.UTF_8);
        for (NetworkCall call : NetworkCall.values()) {
            assertTrue(privacy.contains("`" + call.host() + "`"), "legal/PRIVACY.md misses host " + call.host());
            assertTrue(privacy.contains("`" + call.configKey() + "`"), "legal/PRIVACY.md misses switch " + call.configKey());
        }
    }

    private static String relative(Path root, Path file) {
        String rel = root.relativize(file).toString().replace('\\', '/');
        return rel.replaceFirst("^dev/zellys/nexus/", "");
    }
}
