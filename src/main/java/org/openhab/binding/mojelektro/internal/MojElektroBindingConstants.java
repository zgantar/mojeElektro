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
package org.openhab.binding.mojelektro.internal;

import org.eclipse.jdt.annotation.NonNullByDefault;
import org.openhab.core.thing.ThingTypeUID;

/**
 * Binding constants for MojElektro.
 *
 * @author Ziga - Initial contribution
 */
@NonNullByDefault
public final class MojElektroBindingConstants {

    public static final String BINDING_ID = "mojelektro";

    public static final ThingTypeUID THING_TYPE_ACCOUNT = new ThingTypeUID(BINDING_ID, "account");
    public static final ThingTypeUID THING_TYPE_METERING_POINT = new ThingTypeUID(BINDING_ID, "meteringPoint");

    public static final String CHANNEL_GROUP_METERING_POINT = "meteringPointChannels";
    public static final String CHANNEL_READING_TIME = "readingTime";
    public static final String CHANNEL_GROUP_READING_TIME = CHANNEL_GROUP_METERING_POINT + "#" + CHANNEL_READING_TIME;

    public static final String DEFAULT_FETCH_TIME = "02:00";
    public static final String DEFAULT_READING_TYPE_APLUS = "1.8.0";

    public static final int HISTORICAL_CHUNK_DAYS = 30;
    public static final long HISTORICAL_CHUNK_DELAY_MS = 5000L;
    public static final int API_HISTORY_YEARS = 2;

    private MojElektroBindingConstants() {
    }
}
