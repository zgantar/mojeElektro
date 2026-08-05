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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeParseException;

import org.eclipse.jdt.annotation.NonNullByDefault;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/**
 * Unit tests for {@link MojElektroDateTimeParser}.
 *
 * @author Ziga - Initial contribution
 */
@NonNullByDefault
public class MojElektroDateTimeParserTest {

    @ParameterizedTest
    @CsvSource({ //
            "2023-12-19 00:00:15+02:00, 2023-12-18T22:00:15Z", //
            "2025-10-26T00:00:00+02:00, 2025-10-25T22:00:00Z", //
            "2023-12-19T00:00:15Z, 2023-12-19T00:00:15Z" //
    })
    void whenTimestampHasOffset_thenInstantIsUtc(String input, String expectedUtc) {
        Instant instant = MojElektroDateTimeParser.parseToInstant(input);

        assertEquals(Instant.parse(expectedUtc), instant);
    }

    @Test
    void whenTimestampIsBlank_thenIllegalArgumentException() {
        assertThrows(IllegalArgumentException.class, () -> MojElektroDateTimeParser.parseToInstant("  "));
    }

    @Test
    void whenTimestampIsLocalDateTime_thenSystemZoneApplied() {
        Instant instant = MojElektroDateTimeParser.parseToInstant("2023-12-19T00:00:15");

        assertEquals(15, instant.atZone(ZoneId.systemDefault()).getSecond());
        assertEquals(0, instant.atZone(ZoneId.systemDefault()).getMinute());
    }

    @Test
    void whenTimestampIsGarbage_thenDateTimeParseException() {
        assertThrows(DateTimeParseException.class, () -> MojElektroDateTimeParser.parseToInstant("not-a-date"));
    }
}
