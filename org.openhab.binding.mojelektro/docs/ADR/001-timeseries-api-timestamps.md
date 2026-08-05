# ADR 001: Persist API timestamps via TimeSeries REPLACE + direct store

- Status: Accepted
- Date: 2026-07-21
- Updated: 2026-07-23

## Context

MojElektro meter readings are historical `{timestamp, value}` pairs. openHAB item `updateState` always persists with the current wall-clock time, which loses the API timestamp. The MojElektro OpenAPI DateTime example uses a space separator (`2023-12-19 00:00:15+02:00`) that standard Java `Instant` / `OffsetDateTime` parsers reject.

`sendTimeSeries` alone only reaches persistence when the item strategy includes `forecast` / `everyUpdate`. Default `everyChange` drops TimeSeries silently — users then only see `updateState` at “now”.

## Decision

1. Parse API timestamps with a dedicated `MojElektroDateTimeParser` that accepts both space and `T` separators with offsets.
2. Build `TimeSeries` with `Policy.REPLACE`.
3. Write points via `MojElektroHistoricStore` → `ModifiablePersistenceService.store(item, apiTimestamp, state)` (bypasses strategy filter).
4. Still call `sendTimeSeries` for event-bus / forecast setups, and `updateState` for live UI state.
5. Build quantities via `Units` constants (`kvarh`/`kvar`), not MojElektro `kVArh` strings; map R+/R− channels to `Number:Energy`.

## Consequences

- API timestamps stored when any ModifiablePersistenceService (InfluxDB/JDBC/…) is available, even with `everyChange`.
- rrd4j/mapdb as sole/default service → warn and no historic timestamps.
- `updateState` may still add one extra “now” point if `everyChange`/`everyUpdate` is configured.
