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
 * Configuration POJO for the MojElektro Bridge (account) thing type.
 *
 * @author Ziga - Initial contribution
 */
@NonNullByDefault
public class MojElektroBridgeConfiguration {
    /** The API token obtained from the Moj Elektro portal. */
    public String accessToken = "";

    /**
     * Base URL of the MojElektro REST API.
     * Defaults to the production endpoint; can be overridden to the test endpoint
     * ({@code https://api-test.informatika.si/mojelektro/v1}) for development.
     */
    public String baseUrl = "https://api.informatika.si/mojelektro/v1";
}
