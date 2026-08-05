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

import static org.openhab.binding.mojelektro.internal.MojElektroBindingConstants.THING_TYPE_ACCOUNT;
import static org.openhab.binding.mojelektro.internal.MojElektroBindingConstants.THING_TYPE_METERING_POINT;

import org.eclipse.jdt.annotation.NonNullByDefault;
import org.eclipse.jdt.annotation.Nullable;
import org.eclipse.jetty.client.HttpClient;
import org.openhab.core.io.net.http.HttpClientFactory;
import org.openhab.core.persistence.PersistenceServiceRegistry;
import org.openhab.core.thing.Bridge;
import org.openhab.core.thing.Thing;
import org.openhab.core.thing.ThingTypeUID;
import org.openhab.core.thing.binding.BaseThingHandlerFactory;
import org.openhab.core.thing.binding.ThingHandler;
import org.openhab.core.thing.binding.ThingHandlerFactory;
import org.openhab.core.thing.link.ItemChannelLinkRegistry;
import org.osgi.framework.Bundle;
import org.osgi.service.component.ComponentContext;
import org.osgi.service.component.annotations.Activate;
import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Reference;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Factory that creates handlers for all MojElektro thing types.
 * Uses the shared {@link HttpClient} from openHAB's OSGi service rather than
 * managing its own, which avoids thread-pool leaks and respects system-wide
 * SSL/proxy configuration.
 *
 * @author Ziga - Initial contribution
 */
@NonNullByDefault
@Component(service = ThingHandlerFactory.class, configurationPid = "binding.mojelektro")
public class MojElektroHandlerFactory extends BaseThingHandlerFactory {

    private final Logger logger = LoggerFactory.getLogger(MojElektroHandlerFactory.class);

    private final HttpClient httpClient;
    private final MojElektroHistoricStore historicStore;

    @Activate
    public MojElektroHandlerFactory(final @Reference HttpClientFactory httpClientFactory,
            final @Reference PersistenceServiceRegistry persistenceServiceRegistry,
            final @Reference ItemChannelLinkRegistry itemChannelLinkRegistry, final ComponentContext ctx) {
        this.httpClient = httpClientFactory.getCommonHttpClient();
        this.historicStore = new MojElektroHistoricStore(persistenceServiceRegistry, itemChannelLinkRegistry);
        Bundle bundle = ctx.getBundleContext().getBundle();
        String version = bundle != null ? bundle.getVersion().toString() : "dev";
        logger.info("MojElektroHandlerFactory {} activated (direct historic persistence enabled)", version);
    }

    @Override
    public boolean supportsThingType(ThingTypeUID thingTypeUID) {
        return THING_TYPE_ACCOUNT.equals(thingTypeUID) || THING_TYPE_METERING_POINT.equals(thingTypeUID);
    }

    @Override
    protected @Nullable ThingHandler createHandler(Thing thing) {
        ThingTypeUID thingTypeUID = thing.getThingTypeUID();
        logger.debug("Creating handler for thingTypeUID={}, thingUID={}", thingTypeUID, thing.getUID());

        if (THING_TYPE_ACCOUNT.equals(thingTypeUID)) {
            return new MojElektroBridgeHandler((Bridge) thing, httpClient);
        }
        if (THING_TYPE_METERING_POINT.equals(thingTypeUID)) {
            return new MojElektroThingHandler(thing, historicStore);
        }
        return null;
    }
}
