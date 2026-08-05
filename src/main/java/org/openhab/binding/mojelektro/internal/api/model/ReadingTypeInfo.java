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

/**
 * Model class for entries in readingType-MojElektro.json.
 */
public class ReadingTypeInfo {
    public String naziv = "";
    public String opis = "";
    public String oznaka = "";
    public String perioda = "";
    public String readingType = "";
    public String readingTypeBrezObracuna = "";
    public String readingTypeObracun = "";
    public String tip = "";
    public String vrsta = "";

    /**
     * Generates a safe openHAB channel ID from the 'oznaka' property.
     */
    @SuppressWarnings("null")
    public String getChannelId() {
        return oznaka.replace("+", "plus").replace("-", "minus").toLowerCase();
    }
}
