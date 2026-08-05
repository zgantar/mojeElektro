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

import java.time.LocalDate;

import org.eclipse.jdt.annotation.NonNullByDefault;
import org.eclipse.jdt.annotation.Nullable;
import org.openhab.core.automation.annotation.ActionInput;
import org.openhab.core.automation.annotation.RuleAction;
import org.openhab.core.thing.binding.ThingActions;
import org.openhab.core.thing.binding.ThingActionsScope;
import org.openhab.core.thing.binding.ThingHandler;
import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.ServiceScope;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Thing actions for the MojElektro binding.
 * Allows users to trigger historical data backfilling from rules.
 *
 * @author Ziga - Initial contribution
 */
@NonNullByDefault
@Component(scope = ServiceScope.PROTOTYPE, service = MojElektroActions.class)
@ThingActionsScope(name = "mojelektro")
public class MojElektroActions implements ThingActions {

    private final Logger logger = LoggerFactory.getLogger(MojElektroActions.class);

    private @Nullable MojElektroThingHandler handler;

    @Override
    public void setThingHandler(ThingHandler handler) {
        if (handler instanceof MojElektroThingHandler mojHandler) {
            this.handler = mojHandler;
        }
    }

    @Override
    public @Nullable ThingHandler getThingHandler() {
        return handler;
    }

    /**
     * Imports historical data for all linked channels.
     *
     * @param from Optional start date (ISO-8601 string, e.g. "2024-01-01").
     *            If null or blank, defaults to 2 years ago.
     */
    @RuleAction(label = "Import Historical Data", description = "Fetches historical readings (up to 2 years) and stores them with API timestamps via ModifiablePersistenceService (InfluxDB/JDBC/… — not rrd4j/mapdb).")
    public void importHistoricalData(
            @ActionInput(name = "from", label = "From Date", required = false, description = "Start date (YYYY-MM-DD). If null, defaults to 2 years ago.") @Nullable String from) {
        MojElektroThingHandler localHandler = handler;
        if (localHandler == null) {
            logger.warn("importHistoricalData called but thing handler is null.");
            return;
        }
        LocalDate fromDate = null;
        if (from != null && !from.isBlank()) {
            try {
                fromDate = LocalDate.parse(from);
            } catch (Exception e) {
                logger.warn(
                        "importHistoricalData: invalid 'from' date '{}'. Must be YYYY-MM-DD. Defaulting to 2 years ago.",
                        from);
            }
        }
        localHandler.fetchAllHistoricalData(fromDate);
    }

    // Static method for Rules DSL backward compatibility
    public static void importHistoricalData(ThingActions actions, @Nullable String from) {
        if (actions instanceof MojElektroActions mojActions) {
            mojActions.importHistoricalData(from);
        } else {
            throw new IllegalArgumentException("Instance is not a MojElektroActions class.");
        }
    }
}
