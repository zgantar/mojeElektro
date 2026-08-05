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

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.List;
import java.util.Set;

import org.eclipse.jdt.annotation.NonNullByDefault;
import org.eclipse.jdt.annotation.Nullable;
import org.openhab.core.items.Item;
import org.openhab.core.persistence.FilterCriteria;
import org.openhab.core.persistence.HistoricItem;
import org.openhab.core.persistence.ModifiablePersistenceService;
import org.openhab.core.persistence.PersistenceService;
import org.openhab.core.persistence.PersistenceServiceRegistry;
import org.openhab.core.persistence.QueryablePersistenceService;
import org.openhab.core.thing.ChannelUID;
import org.openhab.core.thing.link.ItemChannelLinkRegistry;
import org.openhab.core.types.TimeSeries;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Writes historical meter readings straight into a {@link ModifiablePersistenceService}.
 * <p>
 * PostgreSQL (and some other DBs) truncate identifiers to 63 characters. With JDBC
 * {@code tableUseRealItemNames=true}, long semantic item names like
 * {@code …_Prejeta_15_minutna_delovna_energija_A} and {@code …_Prejeta_15_minutna_delovna_moc_P}
 * collapse to the <em>same</em> table; {@code REPLACE} then deletes sibling channels.
 * For names longer than {@link #PG_IDENTIFIER_LIMIT}, this class stores under a short unique
 * alias so each item gets its own table.
 *
 * @author Ziga - Initial contribution
 */
@NonNullByDefault
public class MojElektroHistoricStore {

    /** PostgreSQL {@code NAMEDATALEN-1} limit for identifiers. */
    static final int PG_IDENTIFIER_LIMIT = 63;

    private final Logger logger = LoggerFactory.getLogger(MojElektroHistoricStore.class);

    private final PersistenceServiceRegistry persistenceServiceRegistry;
    private final ItemChannelLinkRegistry itemChannelLinkRegistry;

    public MojElektroHistoricStore(PersistenceServiceRegistry persistenceServiceRegistry,
            ItemChannelLinkRegistry itemChannelLinkRegistry) {
        this.persistenceServiceRegistry = persistenceServiceRegistry;
        this.itemChannelLinkRegistry = itemChannelLinkRegistry;
    }

    /**
     * Result of queueing historic writes for one channel.
     */
    public record PersistJob(String itemName, String serviceId, @Nullable String tableAlias, Instant begin, Instant end,
            int pointCount) {
    }

    /**
     * Persist a channel TimeSeries onto linked items. Returns one job per linked item
     * (for later {@link #verify}).
     */
    public List<PersistJob> persist(ChannelUID channelUID, TimeSeries timeSeries) {
        List<PersistJob> jobs = new ArrayList<>();
        if (timeSeries.size() == 0) {
            return jobs;
        }

        ModifiablePersistenceService service = resolveModifiableService();
        if (service == null) {
            logger.warn(
                    "No ModifiablePersistenceService available (need InfluxDB/JDBC/MongoDB/…). "
                            + "Cannot store API timestamps for channel {}. Current default='{}'.",
                    channelUID, persistenceServiceRegistry.getDefaultId());
            return jobs;
        }

        Set<Item> items = itemChannelLinkRegistry.getLinkedItems(channelUID);
        if (items.isEmpty()) {
            logger.debug("No linked items for {}, skipping historic persist", channelUID);
            return jobs;
        }

        ZoneId zone = ZoneId.systemDefault();
        Instant begin = timeSeries.getBegin();
        Instant end = timeSeries.getEnd();

        for (Item item : items) {
            String itemName = item.getName();
            String tableAlias = tableAliasFor(itemName);
            try {
                if (timeSeries.getPolicy() == TimeSeries.Policy.REPLACE) {
                    FilterCriteria removeFilter = new FilterCriteria().setItemName(itemName)
                            .setBeginDate(begin.atZone(zone)).setEndDate(end.atZone(zone));
                    service.remove(removeFilter, tableAlias);
                }
                for (TimeSeries.Entry entry : timeSeries.getStates().toList()) {
                    service.store(item, entry.timestamp().atZone(ZoneId.of("UTC")), entry.state(), tableAlias);
                }
                if (tableAlias != null) {
                    logger.info("Queued {} historic points for item '{}' via {} alias='{}' (API time {} .. {}). "
                            + "Long item name exceeds {} chars — short JDBC alias avoids DB table-name collisions.",
                            timeSeries.size(), itemName, service.getId(), tableAlias, begin, end, PG_IDENTIFIER_LIMIT);
                } else {
                    logger.info(
                            "Queued {} historic points for item '{}' via {} (API time {} .. {}). "
                                    + "JDBC/Influx write is async — check verify log in ~30s.",
                            timeSeries.size(), itemName, service.getId(), begin, end);
                }
                jobs.add(new PersistJob(itemName, service.getId(), tableAlias, begin, end, timeSeries.size()));
            } catch (RuntimeException e) {
                logger.warn("Failed to queue historic TimeSeries for item '{}' on {}: {}", itemName, channelUID,
                        e.getMessage());
            }
        }
        return jobs;
    }

    /**
     * Confirm rows exist in persistence with timestamps inside the API range (not clustered at
     * wall-clock now).
     */
    public void verify(PersistJob job) {
        PersistenceService service = persistenceServiceRegistry.get(job.serviceId());
        if (!(service instanceof QueryablePersistenceService queryable)) {
            logger.warn("Cannot verify historic persist for '{}': service '{}' not queryable", job.itemName(),
                    job.serviceId());
            return;
        }

        ZoneId zone = ZoneId.systemDefault();
        FilterCriteria filter = new FilterCriteria().setItemName(job.itemName()).setBeginDate(job.begin().atZone(zone))
                .setEndDate(job.end().atZone(zone)).setOrdering(FilterCriteria.Ordering.ASCENDING);

        List<HistoricItem> rows = new ArrayList<>();
        try {
            for (HistoricItem hi : queryable.query(filter, job.tableAlias())) {
                rows.add(hi);
            }
        } catch (RuntimeException e) {
            logger.warn("Historic verify query failed for '{}': {}", job.itemName(), e.getMessage());
            return;
        }

        if (rows.isEmpty()) {
            logger.warn("Historic verify FAILED for '{}': 0 rows in {} .. {} on '{}' (alias={}). "
                    + "If jdbc tableUseRealItemNames=true and item name length>{}, sibling channels share one PG table. "
                    + "Redeploy binding with short-alias fix, or set tableUseRealItemNames=false.", job.itemName(),
                    job.begin(), job.end(), job.serviceId(), job.tableAlias(), PG_IDENTIFIER_LIMIT);
            return;
        }

        Instant first = rows.getFirst().getInstant();
        Instant last = rows.getLast().getInstant();
        Instant now = Instant.now();
        long nearNow = rows.stream().filter(r -> Duration.between(r.getInstant(), now).abs().toMinutes() < 5).count();

        if (nearNow > rows.size() / 2) {
            logger.warn(
                    "Historic verify FAILED for '{}': {}/{} rows have timestamp within 5 min of now (first={}, last={}).",
                    job.itemName(), nearNow, rows.size(), first, last);
            return;
        }

        logger.info("Historic verify OK for '{}': {} rows on '{}' (persisted time {} .. {}, expected {} .. {})",
                job.itemName(), rows.size(), job.serviceId(), first, last, job.begin(), job.end());
    }

    /**
     * Short stable JDBC table alias when the item name would exceed {@link #PG_IDENTIFIER_LIMIT}.
     *
     * @return alias, or {@code null} to use the item name as table name
     */
    static @Nullable String tableAliasFor(String itemName) {
        if (itemName.length() <= PG_IDENTIFIER_LIMIT) {
            return null;
        }
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256").digest(itemName.getBytes(StandardCharsets.UTF_8));
            // me_ + 40 hex chars = 43 chars, unique, safe for PostgreSQL
            return "me_" + HexFormat.of().formatHex(digest, 0, 20);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 not available", e);
        }
    }

    private @Nullable ModifiablePersistenceService resolveModifiableService() {
        PersistenceService defaultService = persistenceServiceRegistry.getDefault();
        if (defaultService instanceof ModifiablePersistenceService modifiable) {
            return modifiable;
        }
        for (PersistenceService candidate : persistenceServiceRegistry.getAll()) {
            if (candidate instanceof ModifiablePersistenceService modifiable) {
                logger.debug("Default persistence '{}' is not modifiable; using '{}' instead",
                        persistenceServiceRegistry.getDefaultId(), candidate.getId());
                return modifiable;
            }
        }
        return null;
    }
}
