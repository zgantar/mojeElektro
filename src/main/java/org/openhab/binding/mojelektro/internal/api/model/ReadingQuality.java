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

import org.eclipse.jdt.annotation.Nullable;

import com.google.gson.annotations.SerializedName;

/**
 * Represents a single reading quality/status flag from the MojElektro API.
 * Per the API spec: if the list is empty or absent, the reading is considered
 * valid.
 */
public class ReadingQuality {
    @SerializedName("readingQualityType")
    public @Nullable String readingQualityType;
}
