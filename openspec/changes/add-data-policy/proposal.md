## Why

Every event tenavu-log writes must pass the contract's data policy first, so the policy is built and proven before anything logs. This is the first of three changes towards tenavu-log 1.0.

"Contract" means `tenavu/tenavu-contract` `docs/contract.md` at commit `f98850b`, with its `schemas/`, `vectors/` and `packs/`.

## What Changes

- The repository's first Maven module: `com.tenavu`, Apache-2.0, Java 17.
- The `data-policy` capability in plain Java (no Mule types): the contract §2 floor, detectors, rules, modes, layers and the `uk` pack.
- The contract's masking vectors run in the tests, from a pinned commit.

## Out of scope

- The log operation: the next change.
- The outbound call scope: the change after that. The original single-change text of both stays in git commit `c08058a`.
- Any Mule extension, XML name or runtime behaviour, apart from a throwaway extension for spikes S1 and S2.
- `tenavu-errors` (including the error table and error vectors, §3) and `tenavu-audit` (§4).
- OTLP export.
- Closing the gaps in contract §2 "What the floor does not cover" and [tenavu-contract#3](https://github.com/tenavu/tenavu-contract/issues/3).

## Carried to later changes

Not decided or specified here. **Log operation:** event size limit and envelope over it; input size limit; `otel.event.name` pattern and reserved `tenavu.audit`; `EXCEPTION` trace point; test that the MDC is untouched during the call, not only after; non-repeatable streams; payload at TRACE or DEBUG only and `tenavu.payload.enabled`; environment name and `service.version`; result and `target`; levels; accepted input types; invalid parameters; XML names; Mule extension packaging, minimum runtime 4.9.0 and its spikes; logging variables appended after the message (measured on CloudHub 2.0 with Mule 4.13.2 Edge, not 4.9 LTS). **Scope:** duration field (`tenavu.duration_ms`, needs a contract change) and behaviour when the wrapped call fails.

## Capabilities

### New Capabilities

- `data-policy`: loading the policy layers, masking values and proving conformance to the contract.

### Modified Capabilities

None.

## Impact

- First `pom.xml`, Java package and test suite; `AGENTS.md` Build and Test lines.
- Q4 may need a pull request to `tenavu-contract` first.
- Nothing is published and there are no consumers.

## Open questions for Bruno

Alternatives are in `design.md`.

| # | Question | Recommendation |
|---|---|---|
| Q1 | Maven artifactId and Java package | `com.tenavu:tenavu-log`, `com.tenavu.log` |
| Q2 | How does an application configure its policy? | A fixed classpath file `tenavu/policy.yaml` plus the contract's environment properties |
| Q3 | Masking synchronous or asynchronous? | Synchronous, with a trigger-character pre-check |
| Q4 | How are `body`, `exception.message`, `user.id` and top-level attributes masked, notably in `strict`? | Floor and detectors, never `strict`; `user.id` redacted; written into the contract |
| Q5 | Invalid environment property: `tenavu.policy.mode` such as `strictt`, or an empty `tenavu.policy.hash_key` | A bad mode fails the load; an empty key counts as absent (redact, warn once) |
| Q6 | A company file `tenavu/packs/uk.yaml` that shadows the shipped `uk` pack | Fail the load naming it, so the shipped pack cannot be silently weakened |
| Q7 | Does the release workflow and first publication belong to this change? | No: its own change, once the log operation exists |

## Implicit requirements

- **Errors and invalid input:** unloadable policy fails the load; masking failures fail closed. Invalid environment properties: Q5.
- **Limits:** at most 50 masked paths. Input size: carried to the log operation. No time budget for pack patterns (contract#3).
- **Repetition and idempotency:** masking applies once and does not change the caller's input.
- **Concurrency:** one loaded policy serves concurrent calls.
- **Security:** the whole capability. Best effort, with the limits the contract states.
- **Logs and observability:** the engine's own warnings carry no values. Metrics and traces: out of scope.

## Documentation

- Repository: `README.md` (what exists so far and the floor's limits), `docs/architecture.md`, `docs/adr/` (Q2, Q3), `AGENTS.md` (Build and Test lines), `NOTICE`.
- Vault `10-personal/projects/mulesoft/tenavu/`: evidence note for the spikes; `_index.md` status; ADR-003 gets a line if the contract changes.
- `tenavu-contract`: its own pull request if Q4 or another answer changes it.
