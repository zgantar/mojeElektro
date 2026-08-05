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

import static org.openhab.binding.mojelektro.internal.MojElektroBindingConstants.*;

import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;

import org.eclipse.jdt.annotation.NonNullByDefault;
import org.eclipse.jdt.annotation.Nullable;
import org.openhab.binding.mojelektro.internal.api.MojElektroApiException;
import org.openhab.binding.mojelektro.internal.api.MojElektroDateTimeParser;
import org.openhab.binding.mojelektro.internal.api.MojElektroQuantity;
import org.openhab.binding.mojelektro.internal.api.model.IntervalBlock;
import org.openhab.binding.mojelektro.internal.api.model.IntervalReading;
import org.openhab.binding.mojelektro.internal.api.model.MeterReadingResponse;
import org.openhab.binding.mojelektro.internal.api.model.ReadingTypeInfo;
import org.openhab.binding.mojelektro.internal.api.model.ReadingTypeRegistry;
import org.openhab.core.library.types.DateTimeType;
import org.openhab.core.library.types.QuantityType;
import org.openhab.core.thing.ChannelUID;
import org.openhab.core.thing.Thing;
import org.openhab.core.thing.ThingStatus;
import org.openhab.core.thing.ThingStatusDetail;
import org.openhab.core.thing.binding.BaseThingHandler;
import org.openhab.core.thing.binding.ThingHandlerService;
import org.openhab.core.types.Command;
import org.openhab.core.types.RefreshType;
import org.openhab.core.types.TimeSeries;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Handles a single MojElektro Metering Point.
 * <p>
 * Schedules a daily fetch for the previous day's data and supports one-off
 * historical fetches via configuration or thing actions.
 *
 * @author Ziga - Initial contribution
 */
@NonNullByDefault
public class MojElektroThingHandler extends BaseThingHandler {

    private final Logger logger = LoggerFactory.getLogger(MojElektroThingHandler.class);

    private final MojElektroHistoricStore historicStore;

    private @Nullable ScheduledFuture<?> cronJob;
    private @Nullable LocalTime activeFetchTime;
    private @Nullable MojElektroMeteringPointConfiguration config;

    /**
     * Tracks the last date range submitted for historical fetch, as
     * {@code "startDate|endDate"}. Prevents re-fetching the same range on every
     * config update.
     */
    private String lastHistoricalFetchKey = "";

    public MojElektroThingHandler(Thing thing, MojElektroHistoricStore historicStore) {
        super(thing);
        this.historicStore = historicStore;
    }

    @Override
    public Collection<Class<? extends ThingHandlerService>> getServices() {
        return Set.of(MojElektroActions.class);
    }

    @Override
    public void handleCommand(ChannelUID channelUID, Command command) {
        if (command instanceof RefreshType) {
            scheduler.execute(this::fetchData);
            return;
        }
        logger.debug("Received unhandled command {} for channel {}", command, channelUID);
    }

    @Override
    public void initialize() {
        MojElektroMeteringPointConfiguration localConfig = getConfigAs(MojElektroMeteringPointConfiguration.class);
        config = localConfig;

        if (localConfig.gsrn.isBlank()) {
            updateStatus(ThingStatus.OFFLINE, ThingStatusDetail.CONFIGURATION_ERROR,
                    "GSRN must be an 18-digit number (e.g., 383...). Got: " + localConfig.gsrn);
            return;
        }

        String timeStr = localConfig.fetchTime != null && !localConfig.fetchTime.isBlank() ? localConfig.fetchTime
                : DEFAULT_FETCH_TIME;
        try {
            activeFetchTime = LocalTime.parse(timeStr);
        } catch (DateTimeParseException e) {
            updateStatus(ThingStatus.OFFLINE, ThingStatusDetail.CONFIGURATION_ERROR,
                    "Daily Fetch Time must be in valid HH:mm format. Got: '" + localConfig.fetchTime + "'");
            return;
        }

        updateStatus(ThingStatus.UNKNOWN, ThingStatusDetail.NONE, "Waiting for initial data fetch.");

        scheduler.execute(this::fetchData);
        LocalTime fetchTime = activeFetchTime;
        if (fetchTime != null) {
            startDailyPolling(fetchTime);
        }
    }

    @Override
    public void handleConfigurationUpdate(Map<String, Object> configurationParameters) {
        super.handleConfigurationUpdate(configurationParameters);

        MojElektroMeteringPointConfiguration localConfig = getConfigAs(MojElektroMeteringPointConfiguration.class);
        config = localConfig;

        String timeStr = localConfig.fetchTime != null && !localConfig.fetchTime.isBlank() ? localConfig.fetchTime
                : DEFAULT_FETCH_TIME;
        LocalTime newFetchTime;
        try {
            newFetchTime = LocalTime.parse(timeStr);
        } catch (DateTimeParseException e) {
            updateStatus(ThingStatus.OFFLINE, ThingStatusDetail.CONFIGURATION_ERROR,
                    "Daily Fetch Time must be in valid HH:mm format. Got: '" + localConfig.fetchTime + "'");
            ScheduledFuture<?> job = cronJob;
            if (job != null) {
                job.cancel(true);
                cronJob = null;
            }
            return;
        }

        if (!newFetchTime.equals(activeFetchTime)) {
            logger.debug("Daily fetch time configuration updated from {} to {}. Rescheduling.", activeFetchTime,
                    newFetchTime);
            activeFetchTime = newFetchTime;

            ScheduledFuture<?> job = cronJob;
            if (job != null) {
                job.cancel(true);
            }
            startDailyPolling(newFetchTime);

            if (getThing().getStatus() == ThingStatus.OFFLINE) {
                updateStatus(ThingStatus.UNKNOWN, ThingStatusDetail.NONE, "Configuration repaired.");
            }
        }

        if (!localConfig.fetchStartDate.isBlank() && !localConfig.fetchEndDate.isBlank()) {
            String key = localConfig.fetchStartDate + "|" + localConfig.fetchEndDate;
            if (!key.equals(lastHistoricalFetchKey)) {
                lastHistoricalFetchKey = key;
                try {
                    LocalDate start = LocalDate.parse(localConfig.fetchStartDate);
                    LocalDate end = LocalDate.parse(localConfig.fetchEndDate);
                    scheduler.execute(() -> fetchHistoricalData(start, end));
                } catch (DateTimeParseException e) {
                    logger.warn("Invalid date format for manual fetch. Use YYYY-MM-DD. Got: start={}, end={}",
                            localConfig.fetchStartDate, localConfig.fetchEndDate);
                }
            } else {
                logger.debug("Historical fetch for range {} already completed, skipping.", key);
            }
        }
    }

    private void startDailyPolling(LocalTime targetTime) {
        ScheduledFuture<?> job = cronJob;
        if (job != null) {
            job.cancel(false);
            cronJob = null;
        }
        scheduleNextDailyFetch(targetTime);
    }

    /**
     * Schedule a one-shot run at the next {@code targetTime}, then reschedule after completion.
     * Prefer this over {@code scheduleWithFixedDelay}: a thrown exception must not cancel all
     * future daily imports, and wall-clock time stays aligned across DST.
     */
    private void scheduleNextDailyFetch(LocalTime targetTime) {
        ZoneId zone = ZoneId.systemDefault();
        ZonedDateTime now = ZonedDateTime.now(zone);
        ZonedDateTime nextFetch = ZonedDateTime.of(now.toLocalDate(), targetTime, zone);
        if (!nextFetch.isAfter(now)) {
            nextFetch = ZonedDateTime.of(now.toLocalDate().plusDays(1), targetTime, zone);
        }

        long initialDelay = java.time.Duration.between(now, nextFetch).toSeconds();
        // Avoid zero/negative delay edge cases (clock adjust)
        if (initialDelay < 1) {
            initialDelay = 1;
        }

        logger.info("Scheduled next MojElektro daily fetch at {} (in {} s) for thing {}", nextFetch, initialDelay,
                getThing().getUID());

        final LocalTime scheduledTime = targetTime;
        cronJob = scheduler.schedule(() -> {
            try {
                logger.info("Starting MojElektro daily fetch for thing {}", getThing().getUID());
                fetchData();
                logger.info("Finished MojElektro daily fetch for thing {}", getThing().getUID());
            } catch (RuntimeException e) {
                logger.warn("MojElektro daily fetch failed for thing {}: {}", getThing().getUID(), e.getMessage(), e);
            } finally {
                // Only reschedule if this handler is still active and time unchanged
                if (getThing().getHandler() == this && scheduledTime.equals(activeFetchTime)) {
                    scheduleNextDailyFetch(scheduledTime);
                }
            }
        }, initialDelay, TimeUnit.SECONDS);
    }

    /** Daily fetch: retrieves the previous day's data. */
    private void fetchData() {
        LocalDate today = LocalDate.now();
        logger.info("Executing automatic daily data fetch for {} .. {} (thing {})", today.minusDays(1), today,
                getThing().getUID());
        fetchHistoricalData(today.minusDays(1), today);
    }

    private void fetchHistoricalData(LocalDate start, LocalDate end) {
        MojElektroBridgeHandler bridge = getBridgeHandler();
        if (bridge == null) {
            updateStatus(ThingStatus.OFFLINE, ThingStatusDetail.BRIDGE_OFFLINE, "Bridge is not available.");
            return;
        }
        var apiClient = bridge.getApiClient();
        if (apiClient == null) {
            updateStatus(ThingStatus.OFFLINE, ThingStatusDetail.BRIDGE_OFFLINE, "API Client is not available.");
            return;
        }

        MojElektroMeteringPointConfiguration localConfig = config;
        if (localConfig == null) {
            localConfig = getConfigAs(MojElektroMeteringPointConfiguration.class);
            config = localConfig;
        }
        String gsrn = localConfig.gsrn;

        List<String> linkedReadingTypes = new ArrayList<>();
        for (ReadingTypeInfo info : ReadingTypeRegistry.getAll()) {
            if (isLinked(CHANNEL_GROUP_METERING_POINT + "#" + info.getChannelId())) {
                linkedReadingTypes.add(info.readingType);
            }
        }

        if (linkedReadingTypes.isEmpty()) {
            if (ReadingTypeRegistry.isEmpty()) {
                logger.warn(
                        "Skipping fetch for GSRN {}: reading-type registry empty (bridge not ready?). Will retry on next daily run.",
                        gsrn);
                updateStatus(ThingStatus.UNKNOWN, ThingStatusDetail.NONE, "Waiting for reading types from bridge.");
                return;
            }
            if (isLinked(CHANNEL_GROUP_READING_TIME)) {
                logger.info("Only readingTime linked for GSRN {}. Fetching default A+ reading type.", gsrn);
                linkedReadingTypes.add(DEFAULT_READING_TYPE_APLUS);
            } else {
                logger.warn("Skipping fetch for GSRN {}: no metering channels linked.", gsrn);
                updateStatus(ThingStatus.ONLINE);
                return;
            }
        }

        try {
            MeterReadingResponse data = apiClient.getMeterReadings(gsrn, start, end, linkedReadingTypes);
            if (data == null || data.intervalBlocks == null) {
                logger.debug("Empty response for GSRN {}", gsrn);
                updateStatus(ThingStatus.OFFLINE, ThingStatusDetail.COMMUNICATION_ERROR,
                        "Empty response from MojElektro API.");
                return;
            }

            Map<ChannelUID, TimeSeries> timeSeriesMap = new HashMap<>();
            Map<String, QuantityType<?>> latestStateMap = new HashMap<>();
            @Nullable
            Instant latestOverallInstant = null;

            for (IntervalBlock block : data.intervalBlocks) {
                String readingType = block.readingType;
                List<IntervalReading> intervalReadings = block.intervalReadings;

                logger.debug("Processing interval block {} for GSRN {}", readingType, gsrn);
                if (intervalReadings == null || readingType == null) {
                    continue;
                }

                ReadingTypeInfo info = ReadingTypeRegistry.get(readingType);
                if (info == null) {
                    continue;
                }

                String channelId = CHANNEL_GROUP_METERING_POINT + "#" + info.getChannelId();

                ChannelUID uid = new ChannelUID(getThing().getUID(), channelId);
                TimeSeries ts = timeSeriesMap.computeIfAbsent(uid, k -> new TimeSeries(TimeSeries.Policy.REPLACE));
                @Nullable
                QuantityType<?> lastBlockState = null;

                for (IntervalReading reading : intervalReadings) {
                    if (reading.timestamp == null || reading.value == null) {
                        continue;
                    }
                    logger.trace("Processing interval reading for time {} with value {}", reading.timestamp,
                            reading.value);
                    if (reading.hasInvalidQuality()) {
                        continue;
                    }
                    try {
                        Instant instant = MojElektroDateTimeParser.parseToInstant(reading.timestamp);
                        QuantityType<?> state = MojElektroQuantity.fromReading(reading.value, info.opis);
                        logger.trace("Adding interval reading for time {} with value {}", instant, state);
                        ts.add(instant, state);
                        lastBlockState = state;

                        if (latestOverallInstant == null || instant.isAfter(latestOverallInstant)) {
                            latestOverallInstant = instant;
                        }
                    } catch (DateTimeParseException | IllegalArgumentException e) {
                        logger.warn("Failed to parse interval reading for {} at '{}': {}", info.oznaka,
                                reading.timestamp, e.getMessage());
                    }
                }

                if (lastBlockState != null) {
                    latestStateMap.put(channelId, lastBlockState);
                }
            }

            // Direct ModifiablePersistenceService write keeps API timestamps even when item
            // strategy is everyChange (sendTimeSeries alone is dropped without forecast/everyUpdate).
            // JDBC store() is async — verify runs later. updateState is UI-only and persists at "now".
            List<MojElektroHistoricStore.PersistJob> persistJobs = new ArrayList<>();
            for (Map.Entry<ChannelUID, TimeSeries> entry : timeSeriesMap.entrySet()) {
                TimeSeries ts = entry.getValue();
                if (ts.size() == 0) {
                    continue;
                }
                logger.info("Publishing historical TimeSeries ({} points, {} .. {}) for {}", ts.size(), ts.getBegin(),
                        ts.getEnd(), entry.getKey());
                persistJobs.addAll(historicStore.persist(entry.getKey(), ts));
                sendTimeSeries(entry.getKey(), ts);
            }
            if (!timeSeriesMap.isEmpty() && persistJobs.isEmpty()) {
                logger.warn(
                        "Fetched meter readings but queued 0 historic points. Check that a ModifiablePersistenceService "
                                + "(InfluxDB/JDBC/…) is installed and set as default — rrd4j/mapdb cannot store API timestamps.");
            }

            // UI current state only — persistence timestamp for these updates is wall-clock "now".
            // Historic API timestamps are in the PersistJob writes above; do not judge success by Item Last-update.
            for (Map.Entry<String, QuantityType<?>> entry : latestStateMap.entrySet()) {
                updateState(entry.getKey(), entry.getValue());
            }

            if (latestOverallInstant != null) {
                updateState(CHANNEL_GROUP_READING_TIME,
                        new DateTimeType(ZonedDateTime.ofInstant(latestOverallInstant, ZoneId.systemDefault())));
            }

            if (!persistJobs.isEmpty()) {
                scheduler.schedule(() -> persistJobs.forEach(historicStore::verify), 30, TimeUnit.SECONDS);
            }

            updateStatus(ThingStatus.ONLINE);
        } catch (MojElektroApiException e) {
            updateStatus(ThingStatus.OFFLINE, ThingStatusDetail.COMMUNICATION_ERROR,
                    "API error " + e.getHttpStatus() + ": " + e.getMessage());
        } catch (Exception e) {
            logger.debug("Unexpected error fetching data for GSRN {}: {}", gsrn, e.getMessage(), e);
            updateStatus(ThingStatus.OFFLINE, ThingStatusDetail.COMMUNICATION_ERROR, e.getMessage());
        }
    }

    /**
     * Fetches historical data from the given start date (or two years ago if null) until today.
     * Iterates in chunks with a delay between requests.
     *
     * @param from start date of the fetch; if {@code null}, defaults to two years ago
     */
    public void fetchAllHistoricalData(@Nullable LocalDate from) {
        scheduler.execute(() -> {
            LocalDate today = LocalDate.now();
            LocalDate start = (from != null) ? from : today.minusYears(API_HISTORY_YEARS);

            LocalDate limit = today.minusYears(API_HISTORY_YEARS);
            if (start.isBefore(limit)) {
                logger.debug("Historical fetch start date {} is older than {}-year limit. Adjusting to {}.", start,
                        API_HISTORY_YEARS, limit);
                start = limit;
            }

            MojElektroMeteringPointConfiguration localConfig = config;
            String gsrn = localConfig != null ? localConfig.gsrn
                    : getConfigAs(MojElektroMeteringPointConfiguration.class).gsrn;
            logger.debug("Starting full historical data fetch for GSRN {} from {} to {}", gsrn, start, today);

            LocalDate currentStart = start;
            while (currentStart.isBefore(today)) {
                LocalDate currentEnd = currentStart.plusDays(HISTORICAL_CHUNK_DAYS);
                if (currentEnd.isAfter(today)) {
                    currentEnd = today;
                }

                logger.debug("Fetching historical chunk: {} to {}", currentStart, currentEnd);
                fetchHistoricalData(currentStart, currentEnd);

                currentStart = currentEnd;

                if (currentStart.isBefore(today)) {
                    try {
                        logger.debug("Waiting {} ms before next historical chunk.", HISTORICAL_CHUNK_DELAY_MS);
                        Thread.sleep(HISTORICAL_CHUNK_DELAY_MS);
                    } catch (InterruptedException e) {
                        logger.debug("Historical data fetch interrupted: {}", e.getMessage());
                        Thread.currentThread().interrupt();
                        return;
                    }
                }
            }
            logger.debug("Full historical data fetch completed for GSRN {}.", gsrn);
        });
    }

    private @Nullable MojElektroBridgeHandler getBridgeHandler() {
        var bridge = getBridge();
        return (bridge != null) ? (MojElektroBridgeHandler) bridge.getHandler() : null;
    }

    @Override
    public void dispose() {
        activeFetchTime = null;
        ScheduledFuture<?> job = cronJob;
        if (job != null) {
            job.cancel(false);
            cronJob = null;
        }
    }
}
