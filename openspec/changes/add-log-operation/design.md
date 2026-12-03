# Design

## Context

Measured in a throwaway extension on 2026-12-03 (Mule CE 4.9.0 and EE 4.9.24, MUnit embedded; brain vault, tenavu evidence): `initialise()` runs once per operation element; an operation that returns a value replaces the payload without `target` and a void one has no `target`; a Java value given to an `InputStream` parameter arrives serialised; a `Map` parameter turns decimals into `double`; `trace_id` and `span_id` are not in the MDC.

## Goals / Non-Goals

**Goals:** the operations on the existing engine, built and tested by `mvn clean verify`.
**Non-Goals:** see proposal.md "Out of scope".

## Decisions

### Company files through the application class loader

`MuleContext.getExecutionClassLoader()` (decided on 2026-12-02 after the spikes; ADR 1 gets it). It is the only way found without `sharedLibraries`, and it is internal API (`mule-core`, provided): every new runtime version needs the company-jar test.

### One policy per application

`initialise()` runs per element, so the loaded policy is cached by application class loader, with a weak key. Rejected: loading per element (the policy's one-time warnings would repeat) and a configuration element (ADR 1).

### Parameter types

`content` and `payload` are `TypedValue<Object>`, not `@Content` (an omitted content parameter would take the payload) and not `InputStream` (Java values arrive serialised). A stream is read by its media type: JSON to `maskJson`, `text/*` as a string, anything else `[REDACTED]`. `attributes` is a `Map`: a decimal with more than 15 significant digits arrives as a `double` and the engine redacts it.

### Context

Correlation id from `CorrelationInfo`, flow name from `ComponentLocation.getRootContainerName()`, application name from the property `app.name`: all public API.

### Build

No parent POM: `mule-extensions-maven-plugin` with the annotation processor, the `Target-Java-Release-Version` manifest entry and `mule.version` 4.9.0. Public repositories only. MUnit suites in `src/test/munit` run on CE 4.9.0 with MUnit 3.4.0 (3.7.1 fails there).

## Risks / Trade-offs

- A suite folder that is not copied only warns "no MUnit suites found" and the build is green: the build must be shown to fail without it.
- The company-jar test needs a jar on the MUnit classpath built from this repository; the spike used a separate installed project. If one module cannot do it, a test-only second module is the fallback.
- MUnit initialises lazily, so "fails the deployment" is shown at suite build; the eager deploy is checked on CloudHub (open question 5).
- A logger in a sub-flow reports the sub-flow, not the caller.
- The line may carry logging variables after it on CloudHub 2.0 (spike of 2026-12-02): documented, not solved.
