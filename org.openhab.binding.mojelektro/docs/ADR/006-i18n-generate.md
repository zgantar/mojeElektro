# ADR 006: Generate default i18n from XML

## Status

Accepted

## Context

openHAB rules forbid hand-editing `OH-INF/i18n/`. Default English translations must be generated from `thing-types.xml` / `addon.xml` via `mvn i18n:generate-default-translations`. Gap 7 Option A was approved after channel label changes risked i18n drift.

## Decision

We will:

- Add `org.openhab.core.tools:i18n-maven-plugin` (`${ohc.version}`) to the POM
- Regenerate `src/main/resources/OH-INF/i18n/mojelektro.properties` from XML only
- Keep English-only defaults in-repo; Crowdin translations only after upstream (if ever)

## Consequences

### Positive

- Labels/descriptions stay in sync with XML
- Matches checklist #9 and openhab-claude i18n rule

### Negative

- Requires running the generate goal after XML string changes
- Plugin version tracks openHAB Core SNAPSHOT until release artifacts are used
- openHAB Artifactory 403 can break plugin dependency resolution; use local Core SNAPSHOTs (`mvn -o …`) when remotes are blocked
- `OH-INF/config/` must contain only config XML (a stray `favicon.ico` broke generation)
