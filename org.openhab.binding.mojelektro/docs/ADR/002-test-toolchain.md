# ADR 002: Test toolchain (JUnit Jupiter params/engine + Surefire)

## Status

Accepted

## Context

Standalone binding `pom.xml` only declared `junit-jupiter-api` and `mockito-core`. That is enough for compiling tests, but weak for running them: no Jupiter engine on the test classpath, no `@ParameterizedTest` support, and no pinned Surefire version for JUnit Platform discovery. Architect proposals A+B+C were approved on 2026-07-21 after license review (EPL-2.0 for Jupiter artifacts; Apache-2.0 for Surefire).

## Decision

We will use:

- `org.junit.jupiter:junit-jupiter-params:5.10.2` (test) for parameterized mapping tests
- `org.junit.jupiter:junit-jupiter-engine:5.10.2` (test) so `mvn test` runs Jupiter tests
- `org.apache.maven.plugins:maven-surefire-plugin:3.2.5` with `**/*Test.java` includes

We will **not** add `license-maven-plugin` to the POM (LGPL-3.0 build plugin; invoke ad-hoc when dependencies change).

## Consequences

### Positive

- Parameterized tests match openHAB testing rules
- CI/`mvn test` discovers and runs Jupiter tests reliably
- Surefire version is explicit and reproducible

### Negative

- Slightly larger test classpath
- Still no Spotless/SCA parent tooling (separate future decision)
