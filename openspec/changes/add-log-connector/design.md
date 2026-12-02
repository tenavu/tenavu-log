## Context

The first code of the repository. Behaviour is owned by the contract (`f98850b`); this design covers how a Mule extension delivers it. Names in this document are proposals until Q2 is answered.

**Measured** (spike of 2026-12-02; Java 17, Apple M5, one thread, simplified PAN scanner, detection only, no replacement): detection costs 0.76 to 0.79 ms of CPU for 7168 bytes (about 9 MB/s), linear, 7 to 8 ms for 64 KB, with no pathological case for the core detectors. At 1000 events of 7 KB per second this is about 80% of a core. Anypoint Monitoring documents no indexing of JSON fields in the message. On CloudHub 2.0, logging variables are appended after the message.

**Documented SDK facts** this design relies on:

- A scope has exactly one `Chain`, is `void` with a `CompletionCallback`, and ["is not allowed to depend on or receive a particular Configuration or Connection"](https://docs.mulesoft.com/mule-sdk/latest/scopes).
- `ComponentLocation` and `CorrelationInfo` [can be injected](https://docs.mulesoft.com/mule-sdk/latest/context-information-injection); `mule-sdk-api` 1.3.0 declares `CorrelationInfo.getCorrelationId()`.
- `DistributedTraceContextManager` offers [`getRemoteTraceContextMap()`](https://docs.mulesoft.com/mule-sdk/latest/tracing).
- `target` is documented for [non-void operations](https://docs.mulesoft.com/mule-runtime/4.9/target-variables).
- Java 17 is declared with [`@JavaVersionSupport`](https://docs.mulesoft.com/mule-sdk/latest/java-version-support); parent `mule-java-extension-parent` 1.11.0 or later [decouples the minimum Mule version](https://docs.mulesoft.com/mule-sdk/latest/forward-compatibility-setup).
- Operations are blocking or non-blocking, and `@Execution` [sets the execution type](https://docs.mulesoft.com/mule-sdk/latest/non-blocking-operations).
- Mule [logs asynchronously by default](https://docs.mulesoft.com/mule-runtime/latest/logging-in-mule) and falls back to synchronous when the ring buffer is full.

**To verify in a spike task** (not confirmed by documentation):

- S1: `min.mule.version` 4.9.0 builds and deploys on 4.9 LTS with the chosen parent (1.13.2 is the newest in MuleSoft's repository; the archetype defaults to 4.11.0).
- S2: from the extension, reading `tenavu/*.yaml` from the application's classpath (company jar included) and application properties, including a secure `tenavu.policy.hash_key`.
- S3: failing the deployment on a bad policy, also in an application that uses only the scope.
- S4: whether the trace context map gives the current `trace_id` and `span_id` on 4.9.
- S5: `ComponentLocation.getRootContainerName()` as the flow name, in flows, sub-flows and nested scopes.
- S6: whether an operation can return the event for `target` and leave the payload alone without it.
- S7: a repeatable payload stream is still readable by the flow after the operation read it.
- S8: running MUnit against the extension and asserting on the written log line.

## Goals / Non-Goals

**Goals:** the contract's event and data policy in a small extension. **Non-goals:** see the proposal.

## Decisions

**D1. One module, two layers.** A plain Java core (policy, masking, event) with no Mule types, and a thin SDK layer (operation, scope). The vectors and most scenarios run as JUnit tests on the core. Rejected: two Maven modules (a second published artifact nobody asked for); masking in the operation classes (vectors would need a runtime). Parsing is streaming, one pass, with a parser that keeps number text. YAML is loaded as plain data only, never into arbitrary classes. Every dependency must be on Maven Central.

**D2. Contract files are copied, with the commit recorded.** `uk.yaml` and the schemas into main resources, the masking vectors into test resources, plus a file naming the commit and a check script that compares them with it. Rejected: git submodule (clone friction, same pin); download at build time (network-dependent build).

**D3. Policy configuration (Q3).**

| Option | Fit | Cost |
|---|---|---|
| A. `tenavu/policy.yaml` on the classpath plus the contract's properties | Serves operation and scope alike; same format as company policies | Fixed location; fail-fast needs S2 and S3 |
| B. Global config element holding the policy | Familiar in Mule; natural fail-fast | The scope cannot receive it (documented) |
| C. Global element for the operation, a file for the scope | None extra | Two sources; one application can mask two ways |

Recommend A. An invalid value in an environment property (`tenavu.policy.mode: strictt`) would also stop the deployment.

**D4. Where masking runs (Q6).**

| Option | Latency | Risk |
|---|---|---|
| A. In the flow's thread, `CPU_INTENSIVE` or `CPU_LITE` chosen by measurement | Pays about 0.8 ms per full event | Simple; `target` and errors are immediate |
| B. On an executor or at appender time | Lower in the flow | Same CPU; queue, loss and ordering to design; values held unmasked in memory; `target` needs the result anyway |

Recommend A, skipping a detector only when a character it cannot match without is absent (`@`, `+`, `eyJ`, digits...). The vectors and one test per skip condition prove the output is the same. Measure again with replacement and layers.

**D5. The operation's result (Q5).** Contract §1 says the same object goes to `target`, without MUST. A returned value replaces the payload when no `target` is set, so forgetting it destroys the payload. Options: (a) S6 finds a way to keep the payload: use it; (b) return the event and accept the replacement; (c) void operation, `target` deferred and the contract sentence made optional. Recommend (a), else (c). The "Same object in target" requirement is removed under (c).

**D6. Duration field (Q1).** (a) Contract 1.1 adds `tenavu.duration_ms`: one name for the family, needs a contract PR and a new pin, events say `1.1`. (b) `com.tenavu.duration_ms`: valid today under §1's reverse-domain rule, but private to this connector. (c) `http.client.request.duration`: an OpenTelemetry metric name, in seconds, wrong for non-HTTP calls. Recommend (a).

**D7. Public names (Q2).** Recommend prefix `tenavu-log`, operation `log`, scope `log-request`, package `com.tenavu.log`, artifact `com.tenavu:tenavu-log`; parameters `message`, `level`, `tracePoint` (default `FLOW`), `eventName`, `content`, `payload`, `attributes`. Alternatives: prefix `tenavu` (taken from the siblings), operation `event`, scope `request` (reads like `http:request`).

**D8. Context fields (Q4).** `service.name` from the application name. For the environment and version: (a) new properties named in the contract, shared by the family; (b) parameters on each operation (repetitive, can disagree); (c) guessing from `mule.env` or `env` (not a standard). Recommend (a), required environment name, optional version.

**D9. Failure in the scope (Q7).** (a) `AFTER_REQUEST` at ERROR with duration and `error.type`, error rethrown unchanged; (b) an `EXCEPTION` event, which §3 gives to the error connector; (c) nothing, losing the duration of timeouts. Recommend (a), without `exception.message`.

**D10. Levels and inputs (Q8, Q9, Q10).**

- Levels are the contract's five, same names in log4j2. Default INFO, scope included (alternative: DEBUG for `BEFORE_REQUEST`). A disabled level does nothing at all (alternative: always build, for `target`, at full CPU cost).
- `attributes` is a flat map for the optional fields of §1 and company keys; `tenavu.*` and `otel.*` rejected. Alternative: no map in this change, so no `http.*` or `error.type` from the application. Nothing is read from the Mule error automatically.
- Content: JSON, Java structures and plain text. XML, CSV and binary are converted by the application, otherwise `[REDACTED]` (alternative: parse XML too).
- Scope: fixed default messages (`request started`, `request finished`), optional message and event name, no content or payload.
- Invalid parameter or internal failure: omit the field or event and warn without values. Alternative: a typed Mule error, which lets logging break a business flow.

**D11. Limits (Q11).** If the envelope alone exceeds 7168 bytes (a very long `body`), the contract both caps the event and forbids cutting the envelope. Options: write it uncut with `tenavu.truncated` (Anypoint cuts at 8 KB and the JSON breaks); drop the event; change the contract so `body` can be cut after masking. Recommend the first now and the change in the contract. For input size (ADR-001 asks for a limit, with no number): above 256 KB (about 30 ms of detection) drop the part and set `tenavu.truncated`; never mask a prefix. Alternative: no input limit.

**D12. Attributes outside content (Q12).** §2 and contract#3 leave open which attributes are masked and what `strict` does to them; no vector covers `body`, `exception.message`, `user.id` or attributes. Recommend: floor and detectors on all strings, `strict` and path rules only on content and payload, `user.id` redacted. Alternative: `strict` redacts them too, which blanks every message.

## Risks / Trade-offs

- A scope without configuration may not allow fail-fast (S3) → if it does not, return to Q3 before writing the scope.
- Detection CPU on high-volume applications → pre-check, disabled levels cost nothing, README states the measured cost.
- The floor is best effort: secrets held as text, glued PAN digits, personal data as keys (§2, contract#3) → README lists them; nothing here claims to solve them.
- Pack patterns have no linear-time guarantee (contract#3); a company pack can slow flows → documented.
- Vectors do not cover most layer merging, attributes or numbers held as doubles → own unit tests for what the specs name.
- The runtime's layout puts date and thread before the message, and CloudHub 2.0 appends the application's logging variables → the guarantee is that the message is JSON, not the whole log line.
- No OTLP log export on 4.9 → README says so.

## Migration Plan

New artifact: no migration. Rollback before publication is a revert; after publication, a new version.

## Open Questions

Q1 to Q13 in `proposal.md`; the alternatives are D3 to D12 (Q13: release is its own change, so the first publication gets its own review).
