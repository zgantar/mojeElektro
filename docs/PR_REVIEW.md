# PR Review — MojElektro Binding 5.2.4

Review date: 2026-08-05.
Target: standalone release PR (upstream `openhab-addons` deferred per ADR 005).

## Verification

| Check | Result |
| --- | --- |
| `mvn clean test` | PASS — 4 test classes, all green |
| `mvn spotless:check` | PASS |
| `mvn clean package` | PASS — `target/org.openhab.binding.mojelektro-5.2.4.jar` |
| NOTICE file | Present (Gson) |
| README sections | Overview, Things, Discovery, Config, Channels, Actions, Manual config, Developer |
| i18n | Generated from OH-INF via `i18n-maven-plugin` |
| Feature XML | Present at `src/main/feature/feature.xml` (local/standalone) |

## openHAB Review Checklist (selected)

### Pass

- Bundle name in pom.xml matches convention
- EPL-2.0 headers on all Java sources; NOTICE present
- Semantic tags on bridge (`WebService`) and thing (`ElectricMeter`)
- UoM channel types (`Number:Energy`, `Number:Power`)
- `REFRESH` handled on metering point
- `@NonNullByDefault` on handlers, API client, historic store, registry (2026-08-05)
- Async work on scheduler; cron cancelled in `dispose`
- Custom `MojElektroApiException extends Exception`
- Unit tests for API client, datetime parser, quantity mapping, JDBC alias logic

### Known gaps (acceptable for standalone PR)

- Not in `openhab-addons` reactor / official Karaf feature index (ADR 005)
- No Checkstyle/SAT report (ADR 003 — Spotless only)
- No discovery / representation property (manual setup only)
- GSRN validated for blank only, not 18-digit format
- Several operational `logger.info` lines (daily fetch schedule) — intentional for support

### Fixed in this PR prep

- README version drift (5.2.1 → pom version)
- README channel count and R+/R- item types (`Number:Energy`, `kvarh`)
- Full tariff channel IDs documented
- Action parameter type (`String`, not `LocalDate`)
- Log message reference (`Publishing` not `Sending`)
- HandlerFactory logs bundle version from OSGi, not hardcoded string
- `@NonNullByDefault` on `ReadingTypeRegistry`
- Docs consolidated at repo root (`README.md`, `docs/ADR/`)

## Suggested PR Title

```
feat(binding-mojelektro): standalone MojElektro smart meter binding for Slovenia
```

## Suggested PR Body

```
## Summary

- Integrates Slovenian Moj Elektro API (SODO smart meters) into openHAB 5.2
- Bridge + metering point things; 21 channels (15-min intervals + daily tariffs)
- Historical data via TimeSeries + direct ModifiablePersistenceService writes (API timestamps)
- Thing action `importHistoricalData` for up to 2-year backfill in 30-day chunks
- PostgreSQL JDBC long-name collision workaround (`me_<hash>` table alias)

## Test plan

- [ ] `mvn clean test` and `mvn spotless:check`
- [ ] Deploy JAR to openHAB 5.2 addons/; confirm HandlerFactory activation log
- [ ] Configure bridge with valid API token; bridge ONLINE
- [ ] Add metering point with GSRN; link `aplus` item; daily fetch or REFRESH updates state
- [ ] Run `importHistoricalData`; verify InfluxDB/JDBC rows use API timestamps (not wall-clock now)
- [ ] Confirm historic verify log: `Historic verify OK for '…'`

## Notes

Standalone distribution only (see docs/ADR/005-standalone-distribution.md).
Requires ModifiablePersistenceService default (not rrd4j/mapdb alone).
```

## Sign-off (for upstream contribution)

When opening against `openhab/openhab-addons`, add:

```
Signed-off-by: Your Name <your.email@example.com>
```
