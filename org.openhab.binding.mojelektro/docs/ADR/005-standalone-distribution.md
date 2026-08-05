# ADR 005: Remain standalone (defer openhab-addons reactor)

## Status

Accepted

## Context

Checklist item for inclusion in the openhab-addons reactor and official Karaf feature is not met by this repository. Gap 6 Option A was approved: stay standalone for now.

## Decision

We will continue distributing the binding as a drop-in JAR via the openHAB `addons/` folder. Upstream contribution to `openhab/openhab-addons` is deferred until the binding is stable and an official listing is desired.

Local `src/main/feature/feature.xml` remains for documentation / future reactor use only.

## Consequences

### Positive

- Independent release cycle
- No upstream process overhead yet

### Negative

- Not installable via official UI catalog / apt feature set
- Spotless/SCA/i18n tooling stay partial compared to full reactor
