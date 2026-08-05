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
package org.openhab.binding.mojelektro.internal.api;

import static org.junit.jupiter.api.Assertions.fail;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;

import org.eclipse.jdt.annotation.NonNullByDefault;

/**
 * Loads classpath test fixtures from {@code src/test/resources}.
 *
 * @author Ziga - Initial contribution
 */
@NonNullByDefault
public final class TestFixtureReader {

    private TestFixtureReader() {
    }

    /**
     * Read a fixture file relative to the test classpath root.
     *
     * @param resourcePath e.g. {@code fixtures/meter-readings-ok.json}
     * @return file contents as UTF-8 string
     */
    public static String read(String resourcePath) {
        ClassLoader classLoader = TestFixtureReader.class.getClassLoader();
        if (classLoader == null) {
            fail("ClassLoader is null");
            return "";
        }
        try (InputStream in = classLoader.getResourceAsStream(resourcePath)) {
            if (in == null) {
                fail("Missing test resource: " + resourcePath);
                return "";
            }
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        } catch (IOException e) {
            fail("Failed to read test resource " + resourcePath + ": " + e.getMessage());
            return "";
        }
    }
}
