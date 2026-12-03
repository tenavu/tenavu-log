# Tasks

## 1. Contract

- [ ] 1.1 `tenavu-contract` names `tenavu.environment.name` and `tenavu.service.version` and says when `trace_id`/`span_id` are written (its own pull request, merged first). Verify: its `scripts/check.py`.

## 2. Extension

- [ ] 2.1 Packaging `mule-extension`, the `@Extension` class, MUnit in the build. Verify: `mvn clean verify` runs the existing JUnit tests and one MUnit suite, and fails with the suite folder removed.
- [ ] 2.2 Event building in plain Java: "Minimal call", "All set", "Rejected values", "Semantic convention attributes", "Rejected entries", "Masked everywhere", "Stack trace at ERROR", "Large content", "Large message", "Unreadable content": `LogEventTest` (unit), each event checked against the pinned schema.
- [ ] 2.3 Content forms: "JSON and Java values", "XML content", "No content", "Enabled at DEBUG", "INFO or not enabled": `log-content-test-suite.xml` (MUnit).
- [ ] 2.4 Operations: "Sub-flow", "Identity from the application", "Message untouched", "Target", "Level disabled", "Application log configuration", "Line breaks": `log-operation-test-suite.xml` (MUnit).

## 3. Policy

- [ ] 3.1 Loading and cache: "Company policy from a jar", "Several operations": `log-policy-test-suite.xml` (MUnit).
- [ ] 3.2 "No environment", "Misspelt property", "Invalid policy": `StartupTest` (unit) on the loading code, and one manual MUnit run per case failing at suite build, recorded in the pull request.

## 4. Verification and documentation

- [ ] 4.1 With the approver's yes, a throwaway application on CloudHub 2.0: the event in the runtime log, the company policy, the failed deployment. Verify: evidence note in the brain vault.
- [ ] 4.2 README (installing, operations, properties, limits), architecture, ADR 1 and a new ADR for the two operations. Verify: names match the extension's generated XSD.
- [ ] 4.3 `mvn clean verify`, `openspec validate --all --strict`, `scripts/contract-files.sh check` pass.
