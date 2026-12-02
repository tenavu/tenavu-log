## Context

The first code of the repository. Behaviour is the contract's; this covers how it is built in plain Java.

**Measured** (spike of 2026-12-02: Java 17.0.21, Apple M5, one thread, simplified PAN scanner, detection only): 0.76 to 0.79 ms of CPU for 7168 bytes (about 9 MB/s), linear, 7 to 8 ms for 64 KB, no pathological case for the core detectors.

**To verify in a spike** (a throwaway extension on a 4.9 LTS runtime; they confirm the policy file decision (D5)):

- S1: from a Mule extension, reading `tenavu/*.yaml` from the application's classpath (a company jar included) and application properties, including a secure `tenavu.policy.hash_key`.
- S2: failing the deployment when loading fails, also in an application that uses only a scope. A scope [cannot depend on or receive a Configuration](https://docs.mulesoft.com/mule-sdk/latest/scopes) (documented).

## Goals / Non-Goals

**Goals:** a masking engine the later changes call. **Non-goals:** see the proposal.

## Decisions

**D1. One Maven module, packaged as a plain `jar` for now.** The log operation change turns it into a Mule extension. The build needs no MuleSoft repository. Rejected: extension packaging now (an extension with nothing to expose); a separate core artifact (a second published artifact nobody asked for). No parent POM shared with the family (AGENTS.md).

**D2. API shape.** Load once into an immutable policy, from a resource lookup (the classpath, which gives each file's location) and a property lookup; then mask a value or a string and get the result with its paths. The application policy is the resource `tenavu/policy.yaml`, so tests supply it through the lookup.

**D3. Dependencies.** All on Maven Central; exact versions are pinned in the `pom.xml`.

| Dependency | Scope | Why | Rejected |
|---|---|---|---|
| `org.snakeyaml:snakeyaml-engine` | compile | Reads policy and pack files; YAML 1.2, plain data types by default | `org.yaml:snakeyaml` (YAML 1.1 reads `no` and `on` as booleans; object construction must be restricted); Jackson YAML (adds databind) |
| `com.fasterxml.jackson.core:jackson-core` | compile | Streaming JSON that keeps a number's source text, as §2 requires | `jackson-databind` (more than needed); own parser (a security risk) |
| `org.slf4j:slf4j-api` | provided | The engine's warnings; the Mule runtime supplies it | `System.Logger` (bridging to be proven) |
| JUnit 5 | test | The test framework | none needed otherwise |
| `com.networknt:json-schema-validator` | test | Checks fixtures and vector policies against the contract's draft 2020-12 schemas | validating at runtime (a heavier dependency in every application) |

Runtime validation of policy and pack files is therefore written by hand; a test feeds the same invalid fixtures to the schema validator and to the loader and requires both to reject them.

**D4. Contract files are copied, with the commit recorded.** `uk.yaml` into main resources under `com/tenavu/log/packs/`, never `tenavu/packs/`, so that classpath order cannot decide which one loads; schemas and masking vectors into test resources; a file names the commit and a script compares the copies with it. Rejected: git submodule (clone friction); download at build time (network-dependent build).

**D5. Policy configuration (decided).** `tenavu/policy.yaml` on the classpath plus the contract's environment properties. Rejected: a global config element (a scope cannot receive it); an element for the operation and a file for the scope (one application could mask two ways). S1 and S2 confirm it works from an extension.

**D6. Where masking runs (decided).** Synchronous in the caller's thread, skipping a detector only when a character it cannot match without is absent, proven by a test per condition. Rejected: executor or appender masking (same CPU; queue, loss and ordering to design; unmasked values held in memory; a returned result needs it anyway). Measure again with replacement and layers.

**D7. Values outside `content` and `payload` (decided; contract first).** Floor and detectors, never `strict`; `user.id` redacted. Rejected: `strict` redacting them, which blanks every message. Proposed sentence for contract §2, with the matching bullet of "What the floor does not cover" updated:

> **Values outside `content` and `payload`.** On `body`, `exception.message`, `user.id` and the top-level attributes the application supplies, the floor and the detectors in effect (neutral and pack) apply, and `strict` mode never does; `user.id` is `[REDACTED]`, except where section 4 lets the audit policy release it.

The audit release is `tenavu-audit`'s and is not built here. Still open in [contract#3](https://github.com/tenavu/tenavu-contract/issues/3) and not settled by this: whether a floor name matches a dotted attribute key whole or by its last segment, and what `fields` rules, `allow` and envelope fields do. This change adds no behaviour for them.

**D8. Invalid environment values (decided).** An unknown mode fails the load; an empty hash key counts as absent. Rejected: failing on the empty key (an unset secret stops the application); ignoring a bad mode (`strictt` would run weaker than intended).

**D9. Classpath pack over a shipped one (decided).** The classpath file wins, with one warning naming its location. Rejected: failing the load; keeping the shipped pack. **Accepted risk:** any jar on the classpath holding `tenavu/packs/uk.yaml` can drop the `uk` names and detectors; only the warning shows it. The floor is unaffected. The vectors run against the shipped pack.

Contract §2 "Country packs" says `uk` ships with the logger and is exactly `packs/uk.yaml`, and that a company pack lives at `tenavu/packs/<name>.yaml`; it says nothing about the same name in both. The shipped file stays exact, so there is no contradiction, but the family needs the rule. Proposed sentence:

> A file at `tenavu/packs/<name>.yaml` on the classpath takes the place of the pack of that name that ships with a connector, and the connector warns once, naming the file's location; the conformance vectors run against the shipped pack.

## Risks / Trade-offs

- S1 or S2 fails → D5 goes back to Bruno before the log operation.
- A shadow pack can weaken `uk` masking (D9, accepted) → warning and README limit.
- The floor is best effort (secrets held as text, glued PAN digits, data as keys) → listed in the README.
- Pack patterns have no linear-time guarantee (contract#3) → documented.
- Vectors cover little of layer merging, `allow` by path and doubles → own tests.

## Migration Plan

Nothing published: rollback is a revert.

## Open Questions

None for this change.
