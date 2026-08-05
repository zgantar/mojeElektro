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
import org.eclipse.jdt.annotation.Nullable;
import org.eclipse.jetty.client.HttpClient;
import org.openhab.binding.mojelektro.internal.api.MojElektroApiClient;
import org.openhab.binding.mojelektro.internal.api.model.ReadingTypeRegistry;
import org.openhab.core.thing.Bridge;
import org.openhab.core.thing.ChannelUID;
import org.openhab.core.thing.ThingStatus;
import org.openhab.core.thing.ThingStatusDetail;
import org.openhab.core.thing.binding.BaseBridgeHandler;
import org.openhab.core.types.Command;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Bridge handler for the MojElektro account. Manages the HTTP connection and
 * exposes an {@link MojElektroApiClient} to child Metering Point handlers.
 *
 * @author Ziga - Initial contribution
 */
@NonNullByDefault
public class MojElektroBridgeHandler extends BaseBridgeHandler {

    private final Logger logger = LoggerFactory.getLogger(MojElektroBridgeHandler.class);

    private final HttpClient httpClient;
    private @Nullable MojElektroApiClient apiClient;

    public MojElektroBridgeHandler(Bridge bridge, HttpClient httpClient) {
        super(bridge);
        this.httpClient = httpClient;
    }

    @Override
    public void initialize() {
        updateStatus(ThingStatus.UNKNOWN);
        scheduler.execute(this::connect);
    }

    private void connect() {
        try {
            MojElektroBridgeConfiguration localConfig = getConfigAs(MojElektroBridgeConfiguration.class);

            if (localConfig.accessToken.isBlank()) {
                updateStatus(ThingStatus.OFFLINE, ThingStatusDetail.CONFIGURATION_ERROR,
                        "Access Token is missing. Please check your Moj Elektro portal.");
                return;
            }

            var client = new MojElektroApiClient(localConfig.accessToken, httpClient, localConfig.baseUrl);
            apiClient = client;

            try {
                ReadingTypeRegistry.setReadingTypes(client.getReadingTypes());
                if (ReadingTypeRegistry.isEmpty()) {
                    logger.debug("No reading types retrieved from API. Meter readings might fail.");
                }
            } catch (Exception e) {
                updateStatus(ThingStatus.OFFLINE, ThingStatusDetail.COMMUNICATION_ERROR,
                        "Failed to fetch reading types: " + e.getMessage());
                return;
            }

            updateStatus(ThingStatus.ONLINE);
        } catch (Exception e) {
            logger.debug("Exception during bridge initialization: {}", e.getMessage(), e);
            updateStatus(ThingStatus.OFFLINE, ThingStatusDetail.HANDLER_INITIALIZING_ERROR, e.getMessage());
        }
    }

    /**
     * Provides the shared API client to child Metering Point handlers.
     *
     * @return the API client, or {@code null} if not yet initialized
     */
    public @Nullable MojElektroApiClient getApiClient() {
        return apiClient;
    }

    @Override
    public void handleCommand(ChannelUID channelUID, Command command) {
        // Bridges do not handle commands
    }

    @Override
    public void dispose() {
        apiClient = null;
        super.dispose();
    }
}
