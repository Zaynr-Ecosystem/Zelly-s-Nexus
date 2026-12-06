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
package dev.zellys.nexus.common.boot;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import dev.zellys.nexus.common.translation.Translator;
import java.util.List;
import org.junit.jupiter.api.Test;

class NetworkTableTest {
    private static String text(BootLine line) {
        return line.segments().stream().map(BootLine.Segment::text).reduce("", String::concat);
    }

    @Test
    void rowsFromTwoPluginsShareOneFormat() {
        List<NetworkTable.Row> rows = new java.util.ArrayList<>();
        rows.add(new NetworkTable.Row("Nexus", "Update check", "api.github.com", NetworkTable.ON, "no player data", "network.update-checks"));
        rows.addAll(NetworkTable.parse("Guard", List.of(new NetworkTable.Row("", "bStats", "bstats.org", NetworkTable.OFF, "usage", "network.metrics_enabled").encode())));
        List<String> out = NetworkTable.render(rows, new Translator("en")).stream().map(NetworkTableTest::text).toList();
        assertTrue(out.get(0).contains("Outgoing network calls"));
        assertTrue(out.get(1).contains("Nexus") && out.get(1).contains("ON") && out.get(1).contains("network.update-checks"));
        assertTrue(out.get(2).contains("sends: no player data"));
        assertTrue(out.get(3).contains("Guard") && out.get(3).contains("OFF"));
        assertEquals(out.get(1).indexOf("api.github.com"), out.get(3).indexOf("bstats.org"), "columns line up");
    }

    @Test
    void malformedRowsAreSkippedAndEmptyTablePrintsNothing() {
        assertTrue(NetworkTable.parse("Guard", List.of("only	three	cells")).isEmpty());
        assertTrue(NetworkTable.render(List.of(), new Translator("en")).isEmpty());
    }
}
