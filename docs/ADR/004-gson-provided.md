# ADR 004: Gson as provided dependency

## Status

Accepted

## Context

Gson was declared with `compile` scope, which can embed it in the binding JAR. openHAB Core already exports Gson. Upstream addons use `provided`. Gap 5 Option A was approved.

## Decision

We will set `com.google.code.gson:gson` to `scope=provided`. The OSGi bundle continues to `Import-Package` `com.google.gson.*` from the runtime.

## Consequences

### Positive

- Thinner JAR, no duplicate Gson on the classpath
- Aligns with openHAB addons conventions

### Negative

- Bundle will not resolve Gson outside an openHAB (or equivalent) runtime
