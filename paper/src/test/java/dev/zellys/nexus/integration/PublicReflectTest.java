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
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.lang.reflect.Method;
import org.junit.jupiter.api.Test;

/** AUTH-J1 class of bug: a Method taken from a non-public runtime class fails when invoked from another package. */
class PublicReflectTest {
    public interface Greeter {
        String greet(String name);
    }

    private static final class Hidden implements Greeter {
        @Override
        public String greet(String name) {
            return "hi " + name;
        }
    }

    @Test
    void methodOfNonPublicRuntimeClassIsInvokable() throws Exception {
        Object target = new Hidden();
        Method method = PublicReflect.method(target.getClass(), "greet", String.class);
        assertEquals("hi zar", method.invoke(target, "zar"));
    }

    @Test
    void missingMethodStillThrows() {
        assertThrows(NoSuchMethodException.class, () -> PublicReflect.method(Hidden.class, "nope"));
    }
}
