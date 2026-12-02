## Context

The first code of the repository. Behaviour is the contract's; this covers how it is built in plain Java.

**Measured** (spike of 2026-12-02: Java 17.0.21, Apple M5, one thread, simplified PAN scanner, detection only): 0.76 to 0.79 ms of CPU for 7168 bytes (about 9 MB/s), linear, 7 to 8 ms for 64 KB, no pathological case for the core detectors.

**To verify in a spike** (a throwaway extension on a 4.9 LTS runtime; they inform Q2):

- S1: from a Mule extension, reading `tenavu/*.yaml` from the application's classpath (a company jar included) and application properties, including a secure `tenavu.policy.hash_key`.
- S2: failing the deployment when loading fails, also in an application that uses only a scope. A scope [cannot depend on or receive a Configuration](https://docs.mulesoft.com/mule-sdk/latest/scopes) (documented).

## Goals / Non-Goals

**Goals:** a masking engine the later changes call. **Non-goals:** see the proposal.

## Decisions

**D1. One Maven module, packaged as a plain `jar` for now.** The log operation change turns it into a Mule extension. The build needs no MuleSoft repository. Rejected: extension packaging now (an extension with nothing to expose); a separate core artifact (a second published artifact nobody asked for). No parent POM shared with the family (AGENTS.md).

**D2. API shape.** Load once into an immutable policy, from an optional application policy, a resource lookup (classpath) and a property lookup; then mask a value or a string and get the result with its paths. Where the application policy comes from is the caller's, so Q2 does not change the engine.

**D3. Dependencies.** All on Maven Central; exact versions are pinned in the `pom.xml`.

| Dependency | Scope | Why | Rejected |
|---|---|---|---|
| `org.snakeyaml:snakeyaml-engine` | compile | Reads policy and pack files; YAML 1.2, plain data types by default | `org.yaml:snakeyaml` (YAML 1.1 reads `no` and `on` as booleans; object construction must be restricted); Jackson YAML (adds databind) |
| `com.fasterxml.jackson.core:jackson-core` | compile | Streaming JSON that keeps a number's source text, as §2 requires | `jackson-databind` (more than needed); own parser (a security risk) |
| `org.slf4j:slf4j-api` | provided | The engine's warnings; the Mule runtime supplies it | `System.Logger` (bridging to be proven) |
| JUnit 5 | test | The test framework | none needed otherwise |
| `com.networknt:json-schema-validator` | test | Checks fixtures and vector policies against the contract's draft 2020-12 schemas | validating at runtime (a heavier dependency in every application) |

Runtime validation of policy and pack files is therefore written by hand; a test feeds the same invalid fixtures to the schema validator and to the loader and requires both to reject them.

**D4. Contract files are copied, with the commit recorded.** `uk.yaml` into main resources; schemas and masking vectors into test resources; a file names the commit and a script compares the copies with it. Rejected: git submodule (clone friction); download at build time (network-dependent build).

**D5. Policy configuration (Q2).** Decided before the log operation is written; the engine does not depend on it.

| Option | Fit | Cost |
|---|---|---|
| A. `tenavu/policy.yaml` on the classpath plus properties | Operation and scope alike; same format as company policies | Fixed location; needs S1 and S2 |
| B. Global config element | Familiar; natural fail-fast | A scope cannot receive it |
| C. Element for the operation, file for the scope | None extra | One application can mask two ways |

**D6. Where masking runs (Q3).**

| Option | Cost | Risk |
|---|---|---|
| A. Synchronous in the caller's thread | The measured CPU is paid in the flow | Simple; result and errors immediate |
| B. Asynchronous (executor or appender) | Same CPU, off the flow | Queue, loss and ordering; unmasked values held in memory; a returned result needs it anyway |

Recommend A, skipping a detector only when a character it cannot match without is absent, proven by a test per condition. Measure again with replacement and layers.

**D7. Attributes outside `content` and `payload` (Q4).** §2 and contract#3 leave open which are masked and what `strict` does; no vector covers them. (a) Floor and detectors on all strings, `strict` and path rules only on content and payload, `user.id` redacted. (b) `strict` redacts them too, which blanks every message. Recommend (a), in the contract first. Until then only §2's "including inside `body`" and the floor apply to a lone string.

**D8. Invalid environment values (Q5).** (a) Fail the load for an unknown mode, treat an empty key as absent. (b) Fail for both: stricter, and an unset secret stops the application. (c) Ignore a bad mode with a warning: `strictt` would run weaker than intended. Recommend (a).

**D9. Shadowed `uk` pack (Q6).** (a) Fail the load. (b) Always use the shipped one and warn: the company's file is silently ignored. (c) Let the classpath file win: it can drop detectors. Recommend (a).

## Risks / Trade-offs

- S1 or S2 fails → Q2 is reopened before the log operation; the engine stays.
- The floor is best effort (secrets held as text, glued PAN digits, data as keys) → listed in the README.
- Pack patterns have no linear-time guarantee (contract#3) → documented.
- Vectors cover little of layer merging, `allow` by path and doubles → own tests.

## Migration Plan

Nothing published: rollback is a revert.

## Open Questions

Q1 to Q7 in `proposal.md`. Q7: release stays out until the log operation exists, since a published name cannot be removed.
