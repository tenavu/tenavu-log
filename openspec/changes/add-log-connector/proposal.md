## Why

Mule applications need structured, masked log events that follow the tenavu contract, instead of per-application DataWeave masking and logger conventions. This is the first change of tenavu-log 1.0, and the public names it settles cannot be removed once on Maven Central.

"Contract" below means `tenavu/tenavu-contract` `docs/contract.md` at commit `f98850b`, with its `schemas/`, `vectors/` and `packs/`.

## What Changes

- New Mule 4 extension: Apache-2.0, group `com.tenavu`, minimum runtime 4.9 LTS, Java 17.
- One log operation that writes the contract's log event (§1) at a chosen trace point.
- A scope that wraps an outbound call and emits `BEFORE_REQUEST` and `AFTER_REQUEST` with the duration.
- The contract's data policy (§2): floor, detectors, layers, the `uk` pack.
- Output is one JSON line through the standard log4j2 logging: nothing put in the MDC, no custom `PatternLayout` needed.
- The contract's masking vectors run in this repository's tests, from a pinned commit.

## Out of scope

- `tenavu-errors`, including the RFC 9457 error body, the error table and the error vectors (§3).
- `tenavu-audit` and the audit event (§4), including the `tenavu.audit` logger.
- Automatic `START`/`END` interception.
- OTLP export. Mule 4.9 does not export logs (§1).
- Field search in Anypoint Monitoring: no documented JSON field indexing, so none is promised.
- Release pipeline and publication to Maven Central (see Q13).
- A configurable event size limit.
- Closing the gaps listed in contract §2 "What the floor does not cover" and in [tenavu-contract#3](https://github.com/tenavu/tenavu-contract/issues/3). They stay open and are documented as limits.

## Capabilities

### New Capabilities

- `log-events`: the log operation, the event it builds and how it is written.
- `data-policy`: floor, detectors, layers, packs and contract conformance.
- `outbound-request-logging`: the scope around an outbound call.

### Modified Capabilities

None.

## Impact

- This repository gets its first Maven module and its public XML and Java names.
- Q1, Q4, Q5, Q11 and Q12 may need a pull request to `tenavu-contract` first (AGENTS.md: a gap in the contract is changed there).
- Consumers: Mule applications adding the dependency. There are none yet, so nothing breaks.

## Open questions for Bruno

Alternatives and reasons are in `design.md`. The specs do not decide any of these. Q1 to Q12 are answered, and the specs updated, before code.

| # | Question | Recommendation |
|---|---|---|
| Q1 | Which field carries the duration? The 1.0 schema has none and rejects a new `tenavu.*` key. | Contract 1.1 adds optional `tenavu.duration_ms` (integer) |
| Q2 | Public names: XML prefix, operation, scope, parameters, Java package, artifactId | `tenavu-log`, `log`, `log-request`, `com.tenavu.log`, `tenavu-log` |
| Q3 | How does an application configure the policy? | A fixed classpath file `tenavu/policy.yaml` plus the contract's environment properties |
| Q4 | Where do `deployment.environment.name` (required) and `service.version` come from? | Properties defined in the contract; no environment name stops the deployment |
| Q5 | What happens to the payload and `target` when the operation returns the event? | Spike; if the SDK cannot keep the payload without `target`, ship a void operation and defer `target` |
| Q6 | Masking synchronous or asynchronous? | Synchronous, with a trigger-character pre-check |
| Q7 | What does the scope do when the wrapped call fails? | `AFTER_REQUEST` at ERROR with duration and `error.type`; the error propagates unchanged |
| Q8 | Levels: mapping, defaults, disabled level | Same names in log4j2; default INFO; a disabled level builds and masks nothing |
| Q9 | What can the application pass in (content types, other attributes, scope message)? | Message, trace point, level, content, payload, event name, flat attribute map; nothing filled from the Mule error |
| Q10 | Invalid parameter or internal logging failure: fail the flow? | No: omit what is invalid and warn without values |
| Q11 | Limits: envelope alone over 7168 bytes; very large `content` | Write the envelope uncut with `tenavu.truncated`; drop input over 256 KB without reading it all |
| Q12 | How are `body`, `exception.message`, `user.id` and attributes masked, notably in `strict`? | Floor and detectors, never `strict`; `user.id` always masked; written into the contract |
| Q13 | Does this change include the release workflow and first publication? | No, a separate change |

## Implicit requirements

- **Errors and invalid input:** unreadable policy or pack stops the deployment, masking failures fail closed (`data-policy`). Invalid parameters and internal failures: Q10. Failed outbound call: Q7.
- **Limits:** event size and `masked_fields` maximum (`log-events`). Envelope over the limit and input size: Q11. No time budget for pack patterns (contract#3).
- **Repetition and idempotency:** each execution writes its own events, with no deduplication (`log-events`); a value is masked once (`data-policy`).
- **Concurrency:** concurrent executions do not share event data or durations (`log-events`, `outbound-request-logging`).
- **Security:** `data-policy`. It is best effort, as the contract says; the limits are documented in the README.
- **Logs and observability:** this is the product (`log-events`). The extension's own warnings never carry values (`data-policy`). Metrics and traces of the extension itself: out of scope.

## Documentation

- Repository: `README.md` (install, usage, configuration, limits), `docs/architecture.md`, `docs/adr/` (the answers to Q2, Q3, Q5, Q6), `AGENTS.md` (Build, Test and Run lines), `NOTICE`.
- Vault `10-personal/projects/mulesoft/tenavu/`: `_index.md` (status); ADR-003 gets a line if the contract changes.
- `tenavu-contract`: its own pull request for any answer that changes it.
