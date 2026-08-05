/*
 * Copyright (c) 2010-2026 Contributors to the openHAB project
 *
 * See the NOTICE file(s) distributed with this work for additional
 * information.
 *
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License 2.0 which is available at
 * http://www.eclipse.org/legal/epl-2.0
 *
 * SPDX-License-Identifier: EPL-2.0
 */
package org.openhab.binding.mojelektro.internal.api.model;

import java.util.HashMap;
import java.util.Map;

import org.eclipse.jdt.annotation.NonNullByDefault;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@NonNullByDefault
public class ReadingTypeRegistry {
    @SuppressWarnings("null")
    private static final Logger logger = LoggerFactory.getLogger(ReadingTypeRegistry.class);
    private static final Map<String, ReadingTypeInfo> registry = new HashMap<>();

    public static synchronized void setReadingTypes(java.util.List<ReadingTypeInfo> list) {
        registry.clear();
        for (ReadingTypeInfo info : list) {
            // Key by exact readingType from the API
            registry.put(info.readingType, info);
        }
        logger.debug("Updated registry with {} reading types from MojElektro API.", registry.size());
    }

    public static synchronized void clear() {
        registry.clear();
    }

    public static synchronized boolean isEmpty() {
        return registry.isEmpty();
    }

    public static @org.eclipse.jdt.annotation.Nullable ReadingTypeInfo get(String readingType) {
        return registry.get(readingType);
    }

    @SuppressWarnings("null")
    public static java.util.Collection<ReadingTypeInfo> getAll() {
        return registry.values();
    }
}
