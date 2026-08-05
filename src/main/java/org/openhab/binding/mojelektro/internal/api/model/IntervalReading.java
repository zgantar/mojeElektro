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

import java.util.List;

import org.eclipse.jdt.annotation.Nullable;

import com.google.gson.annotations.SerializedName;

/**
 * A single 15-minute interval reading from the MojElektro API.
 *
 * <p>
 * Per the API spec: if {@code readingQualities} is empty or absent, the
 * reading is considered valid.
 */
public class IntervalReading {

    @SerializedName("timestamp")
    public @Nullable String timestamp = "";

    @SerializedName("value")
    public @Nullable String value = "";

    @SerializedName("readingQualities")
    public @Nullable List<ReadingQuality> readingQualities;

    /**
     * Returns {@code true} if the reading carries any quality flags (i.e. is
     * non-empty), meaning the data may be estimated or otherwise invalid.
     */
    public boolean hasInvalidQuality() {
        List<ReadingQuality> qualities = readingQualities;
        return qualities != null && !qualities.isEmpty();
    }
}
