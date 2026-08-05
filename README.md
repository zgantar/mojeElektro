# MojElektro Binding

The MojElektro binding integrates the Slovenian national electricity data portal [Moj Elektro](http://mojelektro.si).
It allows users to track their electricity consumption (15-minute intervals) and general metering point information directly in openHAB.

## Overview

This binding connects to the official API provided by Informatika d.d. to fetch data from smart meters across the Slovenian grid (SODO).
It has two options, either to fetch data from previous day or from a given time interval.

> [!IMPORTANT]
> This binding does not provide "Real-Time" (second-by-second) data.
> Data availability depends on the sync interval of your smart meter to the national system, which typically occurs daily or with a 15-minute lag.

## Prerequisites

Before configuring the binding, you must obtain your API credentials:

1. Log in to the [Moj Elektro Portal](http://mojelektro.si).
1. Navigate to your Profile / User Settings.
1. Locate the API Access section.
1. Generate an API Token.
1. Note down your GSRN (Global Service Relation Number) for each metering point you wish to monitor.

> [!NOTE]
> The API uses an `X-API-TOKEN` header for authentication, not a standard Bearer Authorization header.

> [!IMPORTANT]
> A working internet connection and valid API token are required even to *enumerate* supported channels/reading types.
> If the `/reading-type` API call fails during bridge initialization, the bridge will go OFFLINE.

## Installation

This binding is distributed as a **standalone** JAR (not yet part of the official openHAB add-ons distribution).

1. Build with `mvn clean package` (or download a released JAR).
1. Copy **`target/org.openhab.binding.mojelektro-5.2.4.jar`** into the openHAB `addons/` folder.
   Do **not** reuse an old root-level `mojElektro.jar` (that file is a stale March build).
1. Confirm in openHAB log after start: `MojElektroHandlerFactory 5.2.4 activated`.
   If that line is missing, the old bundle is still loaded.
1. Confirm the binding appears under **Settings → Bindings** (or check the openHAB log for bundle start).

Requires openHAB **5.2** (Java 21) and a compatible persistence service if you use TimeSeries history (see Thing Actions).

## Supported Things

| Thing Type | ID | Description |
| --- | --- | --- |
| MojElektro Bridge | `account` | The central connection point using your API Token. |
| Metering Point | `meteringPoint` | A specific electricity meter (Merilno mesto). |

## Discovery

Manual configuration is required.
You must first create the MojElektro Bridge and then add Metering Points as child things.

## Thing Configuration

### Bridge (Account)

| Parameter | Required | Description |
| --- | --- | --- |
| `accessToken` | Yes | The API Token from your Moj Elektro profile page. |
| `baseUrl` | No | API base URL (default production endpoint). |

### Metering Point

| Parameter | Required | Description |
| --- | --- | --- |
| `gsrn` | Yes | The GSRN identifier of the metering point. |
| `fetchTime` | No | Daily time to pull data in `HH:mm` format (default `02:00`). |
| `fetchStartDate` | No | Start date for a historical fetch (format: `YYYY-MM-DD`). Set together with `fetchEndDate`. |
| `fetchEndDate` | No | End date for a historical fetch (format: `YYYY-MM-DD`). Set together with `fetchStartDate`. |

> [!NOTE]
> There are two limitations when using `fetchStartDate` and `fetchEndDate`:
>
> - The API has a limit of 35 days of data in one call.
> - The API has a limit of 2 years of historical data.

## Channels

> [!NOTE]
> Channels are inside the `meteringPointChannels` channel group.
> When linking items manually, use the full channel ID including the group prefix (e.g. `meteringPointChannels#aplus`).

There are 20 data channels representing all possible MojElektro reading types, which use the TimeSeries API to backfill historical data.
A status channel `readingTime` reports the timestamp of the last successful reading.

### 15-Minute Interval Channels

| Channel ID | Item Type | Label | Description |
| --- | --- | --- | --- |
| `meteringPointChannels#readingTime` | `DateTime` | Reading Time | Timestamp of the last successful reading. |
| `meteringPointChannels#aplus` | `Number:Energy` | A+ Energy | Received 15-min active energy (A+), kWh |
| `meteringPointChannels#aminus` | `Number:Energy` | A- Energy | Delivered 15-min active energy (A-), kWh |
| `meteringPointChannels#pplus` | `Number:Power` | P+ Power | Received 15-min active power (P+), kW |
| `meteringPointChannels#pminus` | `Number:Power` | P- Power | Delivered 15-min active power (P-), kW |
| `meteringPointChannels#rplus` | `Number:Energy` | R+ Energy | Received 15-min reactive energy (R+), kvarh |
| `meteringPointChannels#rminus` | `Number:Energy` | R- Energy | Delivered 15-min reactive energy (R-), kvarh |
| `meteringPointChannels#qplus` | `Number:Power` | Q+ Power | Received 15-min reactive power (Q+), kvar |
| `meteringPointChannels#qminus` | `Number:Power` | Q- Power | Delivered 15-min reactive power (Q-), kvar |

### Daily Cumulative Tariff Channels

Daily cumulative (24h) tariff states use the `_t0`, `_t1`, and `_t2` suffixes (ET / VT / MT).

| Channel ID | Item Type | Label | Description |
| --- | --- | --- | --- |
| `meteringPointChannels#aplus_t0` | `Number:Energy` | A+ Energy ET | Daily cumulative A+ ET (T0), kWh |
| `meteringPointChannels#aplus_t1` | `Number:Energy` | A+ Energy VT | Daily cumulative A+ VT (T1), kWh |
| `meteringPointChannels#aplus_t2` | `Number:Energy` | A+ Energy MT | Daily cumulative A+ MT (T2), kWh |
| `meteringPointChannels#aminus_t0` | `Number:Energy` | A- Energy ET | Daily cumulative A- ET (T0), kWh |
| `meteringPointChannels#aminus_t1` | `Number:Energy` | A- Energy VT | Daily cumulative A- VT (T1), kWh |
| `meteringPointChannels#aminus_t2` | `Number:Energy` | A- Energy MT | Daily cumulative A- MT (T2), kWh |
| `meteringPointChannels#rplus_t0` | `Number:Energy` | R+ Energy ET | Daily cumulative R+ ET (T0), kvarh |
| `meteringPointChannels#rplus_t1` | `Number:Energy` | R+ Energy VT | Daily cumulative R+ VT (T1), kvarh |
| `meteringPointChannels#rplus_t2` | `Number:Energy` | R+ Energy MT | Daily cumulative R+ MT (T2), kvarh |
| `meteringPointChannels#rminus_t0` | `Number:Energy` | R- Energy ET | Daily cumulative R- ET (T0), kvarh |
| `meteringPointChannels#rminus_t1` | `Number:Energy` | R- Energy VT | Daily cumulative R- VT (T1), kvarh |
| `meteringPointChannels#rminus_t2` | `Number:Energy` | R- Energy MT | Daily cumulative R- MT (T2), kvarh |

## Thing Actions

This binding provides a Thing Action to import historical data for a Metering Point.
This is especially useful for backfilling data after a new installation or when you want to retrieve data older than what the daily fetch provides.

### `importHistoricalData(LocalDate from)`

Fetches all historical data from the specified `from` date until the current date.

| Parameter | Type | Required | Description |
| --- | --- | --- | --- |
| `from` | `LocalDate` | No | Total start date of backfill. Defaults to 2 years ago if null. |

Limitations:

- The MojElektro API only provides data up to **2 years back**.
  Requests for older data will be automatically adjusted to the 2-year limit.
- The action fetches data in **30-day chunks** with a **5-second delay** between requests to respect API rate limits.
- Large backfills (e.g., full 2 years) can take several minutes to complete in the background.

> [!IMPORTANT]
> Historical meter points are written **directly** to a `ModifiablePersistenceService` with the **API timestamp**.
>
> - **Compatible Persistence:** InfluxDB, JDBC (MariaDB/MySQL/PostgreSQL), MongoDB, etc.
> - **Incompatible:** `mapdb` and `rrd4j`.
> - Set InfluxDB/JDBC as the **default** persistence service.
>
> ### PostgreSQL + long item names (common failure)
>
> If JDBC uses `tableUseRealItemNames=true` (and especially `tableCaseSensitiveItemNames=true`), PostgreSQL
> truncates table names to **63 characters**. Semantic names like
> `…_Prejeta_15_minutna_delovna_energija_A` and `…_Prejeta_15_minutna_delovna_moc_P` then share **one** table;
> `REPLACE` deletes sibling channels. Symptom: some channels verify OK, others `0 rows` (often power `P`/`Q`).
>
> **Fix (recommended):** in JDBC persistence settings set:
>
> - `tableUseRealItemNames` = `false`
> - optionally `tableCaseSensitiveItemNames` = `false`
>
> Then re-run historical import. Alternatively use short item names unique in the first 63 characters
> (e.g. `MP_Aplus`, `MP_Pplus`).
>
> The binding also stores long names under a short JDBC alias (`me_<hash>`) so imports no longer wipe each other;
> for MainUI charts with real-item-name tables still enabled, prefer the JDBC setting above.

Usage example (JavaScript Scripting):

```javascript
var actions = actions.get("mojelektro", "mojelektro:meteringPoint:383000123456789012");
if (actions != null) {
    // Import 6 months of data
    actions.importHistoricalData(java.time.LocalDate.now().minusMonths(6));
}
```

## Full Example

### `.things` file

```java
Bridge mojelektro:account:myhome [ accessToken="your_token_here" ] {
    Thing meteringPoint mykitchen [ gsrn="383000123456789012" ]
}
```

### `.items` file

```java
Number:Energy MP_Aplus "A+ Energy [%.2f kWh]" { channel="mojelektro:meteringPoint:myhome:mykitchen:meteringPointChannels#aplus" }
Number:Power    MP_Pplus "P+ Power [%.3f kW]"  { channel="mojelektro:meteringPoint:myhome:mykitchen:meteringPointChannels#pplus" }
DateTime        MP_ReadTime "Last Reading"     { channel="mojelektro:meteringPoint:myhome:mykitchen:meteringPointChannels#readingTime" }
```

## Developer Notes

This binding uses the MojElektro API v1.0.
All energy values are handled using the openHAB **Units of Measurement (UoM)** framework, allowing for automatic conversion between Wh and kWh.

The daily fetch runs automatically at the configured `fetchTime` (defaults to **2:00 AM** system time) and retrieves the previous day's data.
Providing both `fetchStartDate` and `fetchEndDate` in the thing configuration triggers a one-off historical data fetch via the TimeSeries API.

API reading timestamps are parsed in both `yyyy-MM-dd'T'HH:mm:ssXXX` and OpenAPI example form `yyyy-MM-dd HH:mm:ssXXX`, then written with `TimeSeries.Policy.REPLACE` so persistence keeps the API timestamps (not "now").
Reactive energy uses openHAB `kvarh` (`Number:Energy`); quantities are built from `Units` constants (not `QuantityType.valueOf("… kVArh")`, which does not parse).

After a successful fetch, openHAB logs `Publishing historical TimeSeries (N points, …)` at INFO — if that line is missing, no historical points were published.

After changing labels or descriptions in `OH-INF` XML, regenerate English defaults (do not hand-edit `OH-INF/i18n/`):

```bash
mvn i18n:generate-default-translations
```

Build and verify before opening a PR:

```bash
mvn spotless:apply
mvn i18n:generate-default-translations
mvn clean install
```
