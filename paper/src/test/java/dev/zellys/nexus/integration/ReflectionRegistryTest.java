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
package dev.zellys.nexus.integration;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.zellys.nexus.integration.ReflectionRegistry.Spec;
import dev.zellys.nexus.integration.ReflectionRegistry.Target;
import java.util.List;
import org.junit.jupiter.api.Test;

class ReflectionRegistryTest {
    @Test
    void vaultTargetsMatchTheVaultApiTheBuildUses() {
        assertEquals(List.of(), ReflectionRegistry.check(target("vault.permission")));
        assertEquals(List.of(), ReflectionRegistry.check(target("vault.chat")));
    }

    @Test
    void aMissingClassIsReported() {
        List<String> problems = ReflectionRegistry.check(new Target("x.class", null, "no.such.Clazz", List.of(new Spec("go"))));
        assertEquals(1, problems.size());
        assertTrue(problems.getFirst().contains("no.such.Clazz"));
    }

    @Test
    void aMissingMethodAndAWrongSignatureAreReported() {
        Target target = new Target("x.method", null, "java.lang.String",
            List.of(new Spec("length"), new Spec("nope"), new Spec("charAt", "java.lang.String"), Spec.any("isEmpty"), Spec.any("missingAny")));
        List<String> problems = ReflectionRegistry.check(target);
        assertEquals(3, problems.size(), problems.toString());
    }

    @Test
    void pluginsThatAreNotInstalledAreSkipped() {
        assertEquals(List.of(), ReflectionRegistry.problems(name -> false));
    }

    @Test
    void aRegisteredRuntimeCheckIsRun() {
        ReflectionRegistry.register("test.runtime", () -> List.of("broken"));
        assertTrue(ReflectionRegistry.problems(name -> false).contains("test.runtime: broken"));
        ReflectionRegistry.register("test.runtime", List::of);
        assertEquals(List.of(), ReflectionRegistry.problems(name -> false));
    }

    private static Target target(String id) {
        return ReflectionRegistry.targets().stream().filter(t -> t.id().equals(id)).findFirst().orElseThrow();
    }
}
