# Architecture

What exists today: one Maven module, `com.tenavu:tenavu-log-connector`, a plain jar holding the
data policy engine. It has no Mule types and is not yet a Mule extension.

## Context

```mermaid
flowchart LR
  app["Mule application<br/>tenavu/*.yaml, properties"]
  connector["tenavu-log<br/>data policy engine"]
  company["Company jar<br/>policies and packs"]
  contract["tenavu-contract<br/>schemas, vectors, uk pack"]
  logs["log4j2<br/>(later change)"]
  app -- "policy and properties" --> connector
  company -- "extends, packs" --> connector
  contract -. "pinned copies" .-> connector
  connector -. "masked event" .-> logs
```

Dotted lines are not run-time calls of today: the copies are made at development time, and writing
the event is the next change.

## Main flow

```mermaid
sequenceDiagram
  participant C as Caller
  participant D as DataPolicy
  participant L as PolicyLoader
  participant M as Masking
  participant T as TextMasker
  C->>D: load(classpath, properties)
  D->>L: load()
  L-->>D: Rules (or PolicyException)
  C->>D: mask(section, value)
  D->>M: one instance per call
  M->>T: each string, number and key
  T-->>M: masked text
  M-->>C: Masked(value, paths)
```

## Module map

`src/main/java/com/tenavu/log/policy/`:

| File | What it does |
|---|---|
| `DataPolicy`, `Section`, `Masked`, `PolicyException` | the public API |
| `PolicyLoader`, `PolicyFile` | reads the layers, validates each file by hand, merges them |
| `Rules` | the immutable result of loading |
| `Masking` | one call: walks the tree, applies rules, modes and paths; top-level attributes |
| `TextMasker` | detectors inside one string, overlaps, actions, `hash` |
| `CoreDetectors`, `Detector`, `PanScanner`, `Checksums` | the contract's detectors |
| `Names`, `PathPattern`, `JsonInput` | field names, policy paths, JSON reading |
| `Repetitions` | rejects a shipped pattern that repeats a group without bound |

`src/main/resources/com/tenavu/log/packs/uk.yaml` is the shipped pack.

## Sources of truth and limits

- Behaviour: the [contract](https://github.com/tenavu/tenavu-contract/blob/7ea0aac/docs/contract.md)
  section 2 and `openspec/`. The `uk` pack, the schemas and the masking and pack vectors are copied at a
  pinned commit; the vectors run in the tests.
- One loaded policy is immutable and shared; per-call state lives in `Masking`.
- Limits of the masking itself: [README](../README.md#what-the-floor-does-not-cover).
- Open: how a Mule extension reaches files of a company jar. The extension's own class loader
  does not see them ([ADR 1](adr/0001-policy-on-the-classpath.md)).

## Decisions

- [ADR 1](adr/0001-policy-on-the-classpath.md): the policy is a file on the classpath, not a Mule configuration element.
- [ADR 2](adr/0002-synchronous-masking.md): masking runs in the caller's thread, with a cheap pre-check.
- [ADR 3](adr/0003-shipped-packs-cannot-be-replaced.md): a shipped pack cannot be replaced.
