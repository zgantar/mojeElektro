# ADR 003: Spotless formatting for standalone build

## Status

Accepted

## Context

Checklist items for Spotless / formatting require openHAB Eclipse codestyle. This binding is not yet in the `openhab-addons` reactor (Option C deferred). Gap 4 Option A was approved: add Spotless locally.

## Decision

We will use:

- `com.diffplug.spotless:spotless-maven-plugin:2.44.3` (Apache-2.0, build plugin only)
- Vendored `codestyle/openhab_codestyle.xml` and `codestyle/openhab.importorder` from `openhab/static-code-analysis`
- Eclipse formatter `4.25` and WTP `4.21.0` (same pins as openhab-addons parent)

Commands: `mvn spotless:apply` then `mvn spotless:check`.

Static-code-analysis (SAT) remains deferred until reactor join or a separate Architect proposal.

## Consequences

### Positive

- Local format checks match upstream style
- No need to join addons yet

### Negative

- Codestyle files may drift from upstream; refresh when bumping Spotless
- Full SCA report still missing
