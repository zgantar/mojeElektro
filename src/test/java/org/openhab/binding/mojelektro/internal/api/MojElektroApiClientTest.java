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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.net.URI;
import java.time.LocalDate;
import java.util.List;
import java.util.concurrent.TimeoutException;

import org.eclipse.jdt.annotation.NonNullByDefault;
import org.eclipse.jetty.client.HttpClient;
import org.eclipse.jetty.client.api.ContentResponse;
import org.eclipse.jetty.client.api.Request;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.openhab.binding.mojelektro.internal.api.model.MeterReadingResponse;
import org.openhab.binding.mojelektro.internal.api.model.ReadingTypeInfo;

import com.google.gson.JsonSyntaxException;

/**
 * Unit tests for {@link MojElektroApiClient} using a mocked Jetty {@link HttpClient}.
 *
 * @author Ziga - Initial contribution
 */
@NonNullByDefault
public class MojElektroApiClientTest {

    private static final String BASE_URL = "https://api.test.local/mojelektro/v1";
    private static final String TOKEN = "test-token";
    private static final String GSRN = "383000123456789012";

    private HttpClient httpClient = mock(HttpClient.class);
    private Request request = mock(Request.class);
    private ContentResponse response = mock(ContentResponse.class);
    private MojElektroApiClient apiClient = new MojElektroApiClient(TOKEN, httpClient, BASE_URL);

    @BeforeEach
    void setUp() throws Exception {
        httpClient = mock(HttpClient.class);
        request = mock(Request.class);
        response = mock(ContentResponse.class);
        apiClient = new MojElektroApiClient(TOKEN, httpClient, BASE_URL);

        when(httpClient.newRequest(anyString())).thenReturn(request);
        when(request.param(anyString(), anyString())).thenReturn(request);
        when(request.header(anyString(), anyString())).thenReturn(request);
        when(request.method(anyString())).thenReturn(request);
        when(request.getURI()).thenReturn(URI.create(BASE_URL + "/meter-readings"));
        when(request.send()).thenReturn(response);
    }

    @Test
    void whenMeterReadingsReturnOk_thenResponseIsDeserialized() throws Exception {
        // Arrange
        when(response.getStatus()).thenReturn(200);
        when(response.getContentAsString()).thenReturn(TestFixtureReader.read("fixtures/meter-readings-ok.json"));

        // Act
        MeterReadingResponse result = apiClient.getMeterReadings(GSRN, LocalDate.of(2026, 3, 18),
                LocalDate.of(2026, 3, 19), List.of("1.8.0"));

        // Assert
        assertNotNull(result);
        assertEquals(GSRN, result.usagePoint);
        assertNotNull(result.intervalBlocks);
        assertEquals(1, result.intervalBlocks.size());
        assertNotNull(result.intervalBlocks.get(0).intervalReadings);
        assertEquals(2, result.intervalBlocks.get(0).intervalReadings.size());
        assertEquals("0.123", result.intervalBlocks.get(0).intervalReadings.get(0).value);
    }

    @Test
    void whenMeterReadingsReturnEmptyBlocks_thenListIsEmpty() throws Exception {
        when(response.getStatus()).thenReturn(200);
        when(response.getContentAsString()).thenReturn(TestFixtureReader.read("fixtures/meter-readings-empty.json"));

        MeterReadingResponse result = apiClient.getMeterReadings(GSRN, LocalDate.of(2026, 3, 18),
                LocalDate.of(2026, 3, 19), List.of("1.8.0"));

        assertNotNull(result.intervalBlocks);
        assertTrue(result.intervalBlocks.isEmpty());
    }

    @Test
    void whenMeterReadingsReturn401_thenApiExceptionWithStatus() throws Exception {
        when(response.getStatus()).thenReturn(401);
        when(response.getContentAsString()).thenReturn(TestFixtureReader.read("fixtures/error-401.json"));

        MojElektroApiException ex = assertThrows(MojElektroApiException.class, () -> apiClient.getMeterReadings(GSRN,
                LocalDate.of(2026, 3, 18), LocalDate.of(2026, 3, 19), List.of("1.8.0")));

        assertEquals(401, ex.getHttpStatus());
    }

    @Test
    void whenMeterReadingsReturn500_thenApiExceptionWithStatus() throws Exception {
        when(response.getStatus()).thenReturn(500);
        when(response.getContentAsString()).thenReturn(TestFixtureReader.read("fixtures/error-500.json"));

        MojElektroApiException ex = assertThrows(MojElektroApiException.class, () -> apiClient.getMeterReadings(GSRN,
                LocalDate.of(2026, 3, 18), LocalDate.of(2026, 3, 19), List.of("1.8.0")));

        assertEquals(500, ex.getHttpStatus());
    }

    @Test
    void whenMeterReadingsBodyIsMalformed_thenJsonSyntaxExceptionPropagates() throws Exception {
        when(response.getStatus()).thenReturn(200);
        when(response.getContentAsString()).thenReturn(TestFixtureReader.read("fixtures/malformed.json"));

        assertThrows(JsonSyntaxException.class, () -> apiClient.getMeterReadings(GSRN, LocalDate.of(2026, 3, 18),
                LocalDate.of(2026, 3, 19), List.of("1.8.0")));
    }

    @Test
    void whenRequestTimesOut_thenTimeoutExceptionPropagates() throws Exception {
        when(request.send()).thenThrow(new TimeoutException("timed out"));

        assertThrows(TimeoutException.class, () -> apiClient.getMeterReadings(GSRN, LocalDate.of(2026, 3, 18),
                LocalDate.of(2026, 3, 19), List.of("1.8.0")));
    }

    @Test
    void whenReadingTypesReturnOk_thenListIsDeserialized() throws Exception {
        when(response.getStatus()).thenReturn(200);
        when(response.getContentAsString()).thenReturn(TestFixtureReader.read("fixtures/reading-types-ok.json"));

        List<ReadingTypeInfo> types = apiClient.getReadingTypes();

        assertEquals(1, types.size());
        assertEquals("1.8.0", types.get(0).readingType);
        assertEquals("aplus", types.get(0).getChannelId());
    }

    @Test
    void whenReadingTypesReturn401_thenApiExceptionWithStatus() throws Exception {
        when(response.getStatus()).thenReturn(401);
        when(response.getContentAsString()).thenReturn(TestFixtureReader.read("fixtures/error-401.json"));

        MojElektroApiException ex = assertThrows(MojElektroApiException.class, () -> apiClient.getReadingTypes());

        assertEquals(401, ex.getHttpStatus());
    }
}
