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

/**
 * Configuration POJO for a MojElektro Metering Point thing.
 *
 * @author Ziga - Initial contribution
 */
@NonNullByDefault
public class MojElektroMeteringPointConfiguration {
    /** GSRN identifier of the metering point. */
    public String gsrn = "";

    /** Optional: start date for a one-off historical fetch (YYYY-MM-DD). */
    public String fetchStartDate = "";

    /** Optional: end date for a one-off historical fetch (YYYY-MM-DD). */
    public String fetchEndDate = "";

    /** Time of day to run the daily fetch in HH:mm format (Default "02:00"). */
    public String fetchTime = "02:00";
}
