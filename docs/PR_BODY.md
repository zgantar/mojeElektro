## Summary

This PR adds the **MojElektro** openHAB binding — integration with the Slovenian national electricity portal [Moj Elektro](http://mojelektro.si) (Informatika d.d. / SODO smart meters).

**Features**

- **Bridge + metering point** thing model with manual configuration (no discovery)
- **21 channels** in the `meteringPointChannels` group:
  - 15-minute interval readings (A±, P±, R±, Q±) with UoM (`Number:Energy`, `Number:Power`)
  - Daily cumulative tariff states (ET / VT / MT suffixes `_t0`, `_t1`, `_t2`)
  - `readingTime` status channel
- **Scheduled daily fetch** at configurable `fetchTime` (default 02:00)
- **One-off historical range** via `fetchStartDate` / `fetchEndDate` thing parameters
- **Thing action** `importHistoricalData(LocalDate from)` — up to 2-year backfill in 30-day chunks with rate-limit delays
- **TimeSeries API** writes with API timestamps (`TimeSeries.Policy.REPLACE`), not wall-clock "now"
- **Direct persistence writes** via `ModifiablePersistenceService` (InfluxDB, JDBC, MongoDB, etc.)
- **PostgreSQL JDBC workaround** — short table alias (`me_<hash>`) when real item names collide at 63 characters

**Distribution**

Standalone JAR build (openHAB 5.2 / Java 21). Not yet included in the official `openhab-addons` reactor — see `docs/ADR/005-standalone-distribution.md`.

**Documentation & compliance**

- Root `README.md` with installation, configuration, full channel table, persistence notes, and examples
- EPL-2.0 `LICENSE`, `NOTICE` (Gson, Jetty, OSGi)
- Architecture decision records in `docs/ADR/` (001–007)
- i18n generated from OH-INF via `i18n-maven-plugin` (do not hand-edit `src/main/resources/OH-INF/i18n/`)

## Test plan

- [x] `mvn spotless:apply && mvn spotless:check`
- [x] `mvn i18n:generate-default-translations`
- [x] `mvn clean install` — 4 test classes, 22 tests, all pass
- [ ] Deploy `target/org.openhab.binding.mojelektro-5.2.4.jar` to openHAB 5.2 `addons/`
- [ ] Confirm log line: `MojElektroHandlerFactory 5.2.4 activated`
- [ ] Configure bridge with valid `accessToken`; bridge goes ONLINE
- [ ] Add metering point with GSRN; link `meteringPointChannels#aplus` item
- [ ] Trigger REFRESH or wait for daily fetch; verify channel state updates
- [ ] Run `importHistoricalData` via JS scripting; confirm persistence rows use API timestamps
- [ ] Confirm log: `Historic verify OK for '…'` after historical import

## Known limitations (documented)

| Item | Notes |
| --- | --- |
| No discovery | Manual bridge + metering point setup only |
| Not in official add-ons | Standalone distribution; upstream inclusion deferred (ADR 005) |
| No real-time data | Smart meter sync is daily / ~15-min lag |
| API limits | 35 days per call; 2 years max history |
| Persistence | Requires ModifiablePersistenceService default; `rrd4j` / `mapdb` alone insufficient for historical import |
| GSRN validation | Blank check only; 18-digit format not enforced |

## Related ADRs

- `001` — TimeSeries API timestamps
- `002` — Test toolchain (JUnit 5, Mockito, Jetty test server)
- `003` — Spotless standalone (no openhab-addons parent Checkstyle)
- `004` — Gson provided scope
- `005` — Standalone distribution strategy
- `006` — i18n generate workflow
- `007` — OSGi provided dependencies

## Upstream contribution note

When opening against `openhab/openhab-addons`, this binding will need:

- Inclusion in the add-ons reactor and official Karaf feature
- Full parent POM (Checkstyle, SAT, Crowdin i18n)
- Signed-off-by trailer on commits

```
Signed-off-by: Your Name <your.email@example.com>
```
