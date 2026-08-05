# ADR 007: OSGi provided dependencies for standalone compile

## Status

Accepted

## Context

`MojElektroHandlerFactory` logs bundle version at activation using `ComponentContext` and `org.osgi.framework.Bundle`.
Standalone `pom.xml` only declared `org.osgi.service.component.annotations`, which is insufficient for compile-time access to `ComponentContext` and `Bundle`.
`mvn clean install` failed with missing `org.osgi.framework` and `org.osgi.service.component` packages.

## Decision

Add provided-scope compile dependencies:

- `org.osgi:org.osgi.framework:1.10.0`
- `org.osgi:org.osgi.service.component:1.5.0`

Runtime supplies these from the openHAB/OSGi container; they are not bundled.

## Consequences

### Positive

- Clean standalone build without vendoring openHAB parent POM
- Version logging at activation works as intended

### Negative

- Two additional provided dependencies to maintain in NOTICE when auditing licenses
