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

import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashSet;
import java.util.Set;

/**
 * Finds methods of objects whose runtime class is not public (Netty contexts, plugin services).
 * A Method taken from such a class throws IllegalAccessException when invoked from another package,
 * so the lookup walks the super types and returns the same method declared on a public one.
 */
public final class PublicReflect {
    private PublicReflect() {
    }

    public static Method method(Class<?> type, String name, Class<?>... parameters) throws NoSuchMethodException {
        Method direct = type.getMethod(name, parameters);
        if (Modifier.isPublic(direct.getDeclaringClass().getModifiers())) {
            return direct;
        }
        Deque<Class<?>> queue = new ArrayDeque<>();
        Set<Class<?>> seen = new HashSet<>();
        queue.add(type);
        while (!queue.isEmpty()) {
            Class<?> candidate = queue.poll();
            if (!seen.add(candidate)) {
                continue;
            }
            if (Modifier.isPublic(candidate.getModifiers())) {
                try {
                    Method found = candidate.getMethod(name, parameters);
                    if (Modifier.isPublic(found.getDeclaringClass().getModifiers())) {
                        return found;
                    }
                } catch (NoSuchMethodException ignored) {
                    // keep walking the other super types
                }
            }
            if (candidate.getSuperclass() != null) {
                queue.add(candidate.getSuperclass());
            }
            queue.addAll(java.util.List.of(candidate.getInterfaces()));
        }
        // No public declaring type exists (a package-local stub): the plain method is all there is.
        return direct;
    }
}
