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
package org.openhab.binding.mojelektro.internal.api;

import java.time.LocalDate;
import java.util.Collections;
import java.util.List;

import org.eclipse.jdt.annotation.NonNullByDefault;
import org.eclipse.jdt.annotation.Nullable;
import org.eclipse.jetty.client.HttpClient;
import org.eclipse.jetty.client.api.ContentResponse;
import org.eclipse.jetty.client.api.Request;
import org.eclipse.jetty.http.HttpHeader;
import org.openhab.binding.mojelektro.internal.api.model.MeterReadingResponse;
import org.openhab.binding.mojelektro.internal.api.model.ReadingTypeInfo;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;

/**
 * HTTP client wrapper for the MojElektro REST API v1.
 * <p>
 * Authentication uses an {@code X-API-TOKEN} header (API key), not a Bearer
 * Authorization header.
 * <p>
 * All non-200 responses are converted to {@link MojElektroApiException} so
 * callers receive a typed, actionable error instead of a silent null model.
 *
 * @author Ziga - Initial contribution
 */
@NonNullByDefault
public class MojElektroApiClient {

    private final Logger logger = LoggerFactory.getLogger(MojElektroApiClient.class);

    private final String baseUrl;
    private final String accessToken;
    private final HttpClient httpClient;
    private final Gson gson;

    public MojElektroApiClient(String accessToken, HttpClient httpClient, String baseUrl) {
        this.accessToken = accessToken.trim();
        this.httpClient = httpClient;
        this.baseUrl = baseUrl.isBlank() ? "https://api.informatika.si/mojelektro/v1" : baseUrl.trim();
        this.gson = new Gson();
        logger.debug("MojElektroApiClient created, baseUrl={}", this.baseUrl);
    }

    /**
     * Fetches 15-minute meter readings for the given GSRN between {@code start}
     * (inclusive) and {@code end} (inclusive).
     *
     * @throws MojElektroApiException if the API returns a non-200 HTTP status
     * @throws Exception for network or timeout errors
     */
    @SuppressWarnings("null")
    public MeterReadingResponse getMeterReadings(String gsrn, LocalDate start, LocalDate end,
            @Nullable List<String> readingTypes) throws Exception {
        Request request = httpClient.newRequest(baseUrl + "/meter-readings").param("usagePoint", gsrn.trim())
                .param("startTime", start.toString()).param("endTime", end.toString())
                .header("X-API-TOKEN", accessToken).header(HttpHeader.ACCEPT.asString(), "application/json")
                .method("GET");

        // Dynamically add requested reading options
        if (readingTypes == null || readingTypes.isEmpty()) {
            for (org.openhab.binding.mojelektro.internal.api.model.ReadingTypeInfo info : org.openhab.binding.mojelektro.internal.api.model.ReadingTypeRegistry
                    .getAll()) {
                request.param("option", "ReadingType=" + info.readingType);
            }
        } else {
            for (String type : readingTypes) {
                request.param("option", "ReadingType=" + type);
            }
        }

        logger.debug("API request: GET {}", request.getURI());

        ContentResponse response = request.send();
        String responseBody = response.getContentAsString();

        logger.debug("API response: HTTP {} (body length={})", response.getStatus(), responseBody.length());
        logger.trace("API response body: {}", responseBody);

        if (response.getStatus() != 200) {
            throw new MojElektroApiException(response.getStatus(), "Unexpected response from API: " + responseBody);
        }

        return gson.fromJson(responseBody, MeterReadingResponse.class);
    }

    /**
     * Fetches all supported reading types from the API.
     *
     * @throws MojElektroApiException if the API returns a non-200 HTTP status
     * @throws Exception for network or timeout errors
     */
    @SuppressWarnings("null")
    public List<ReadingTypeInfo> getReadingTypes() throws Exception {
        Request request = httpClient.newRequest(baseUrl + "/reading-type").header("X-API-TOKEN", accessToken)
                .header(HttpHeader.ACCEPT.asString(), "application/json").method("GET");

        logger.debug("API request: GET {}", request.getURI());

        ContentResponse response = request.send();
        String responseBody = response.getContentAsString();

        logger.debug("API response: HTTP {} (body length={})", response.getStatus(), responseBody.length());

        if (response.getStatus() != 200) {
            throw new MojElektroApiException(response.getStatus(),
                    "Unexpected response from API during reading types fetch: " + responseBody);
        }

        List<ReadingTypeInfo> list = gson.fromJson(responseBody, new TypeToken<List<ReadingTypeInfo>>() {
        }.getType());

        return list != null ? list : Collections.emptyList();
    }
}
