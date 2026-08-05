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

import java.time.Instant;
import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeFormatterBuilder;
import java.time.format.DateTimeParseException;

import org.eclipse.jdt.annotation.NonNullByDefault;

/**
 * Parses MojElektro API timestamps.
 * <p>
 * The OpenAPI schema documents DateTime as ISO with offset, but the official
 * example uses a space separator ({@code 2023-12-19 00:00:15+02:00}) instead of
 * {@code T}. Production responses may use either form.
 *
 * @author Ziga - Initial contribution
 */
@NonNullByDefault
public final class MojElektroDateTimeParser {

    /**
     * Accepts {@code yyyy-MM-dd['T'|' ']HH:mm:ss[.SSS][offset]} where offset is
     * {@code Z}, {@code +HH:MM}, or {@code +HHMM}.
     */
    private static final DateTimeFormatter OFFSET_DATE_TIME = new DateTimeFormatterBuilder()
            .append(DateTimeFormatter.ISO_LOCAL_DATE).optionalStart().appendLiteral('T').optionalEnd().optionalStart()
            .appendLiteral(' ').optionalEnd().append(DateTimeFormatter.ISO_LOCAL_TIME).optionalStart().appendOffsetId()
            .optionalEnd().optionalStart().appendOffset("+HHMM", "Z").optionalEnd().toFormatter();

    private static final DateTimeFormatter LOCAL_DATE_TIME = new DateTimeFormatterBuilder()
            .append(DateTimeFormatter.ISO_LOCAL_DATE).optionalStart().appendLiteral('T').optionalEnd().optionalStart()
            .appendLiteral(' ').optionalEnd().append(DateTimeFormatter.ISO_LOCAL_TIME).toFormatter();

    private MojElektroDateTimeParser() {
    }

    /**
     * Parse an API timestamp string to an {@link Instant}.
     *
     * @param timestamp raw timestamp from the API
     * @return instant in UTC
     * @throws DateTimeParseException if the value cannot be parsed
     * @throws IllegalArgumentException if {@code timestamp} is blank
     */
    public static Instant parseToInstant(String timestamp) {
        String value = timestamp.trim();
        if (value.isEmpty()) {
            throw new IllegalArgumentException("timestamp is blank");
        }

        try {
            return Instant.parse(value);
        } catch (DateTimeParseException ignored) {
            // fall through to offset / local formats
        }

        try {
            return OffsetDateTime.parse(value).toInstant();
        } catch (DateTimeParseException ignored) {
            // fall through
        }

        try {
            return OffsetDateTime.parse(value, OFFSET_DATE_TIME).toInstant();
        } catch (DateTimeParseException ignored) {
            // fall through
        }

        try {
            return LocalDateTime.parse(value, LOCAL_DATE_TIME).atZone(ZoneId.systemDefault()).toInstant();
        } catch (DateTimeParseException ignored) {
            // fall through
        }

        String normalized = value.replace(' ', 'T');
        try {
            return OffsetDateTime.parse(normalized).toInstant();
        } catch (DateTimeParseException ex) {
            throw new DateTimeParseException("Unsupported MojElektro timestamp: " + timestamp, timestamp, 0, ex);
        }
    }
}
