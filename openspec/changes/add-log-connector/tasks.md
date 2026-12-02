Test files: unit = JUnit under `src/test/java/com/tenavu/log/` (package per Q2); integration = MUnit under `src/test/munit/`. `mvn` means Maven 3.9 on Java 17.

## 1. Decisions and spike

- [ ] 1.1 Bruno answers Q1 to Q13; update specs, design and these tasks (Q7, Q9 to Q12 add scenarios and their tests). Verify: `openspec validate add-log-connector --strict` passes and `grep -rE "Q[0-9]" specs/` in the change folder finds nothing.
- [ ] 1.2 Where an answer changes the contract (Q1, Q4, Q5, Q11, Q12), open the `tenavu-contract` pull request first. Verify: merged, its `scripts/check.py` passes, and the commit to pin is named in design.md.
- [ ] 1.3 Spike S1 to S8 on a throwaway extension and a 4.9 LTS runtime. Verify: each has a result and its command or log in the vault evidence note; design.md updated; a failed S2, S3 or S6 goes back to Bruno.

## 2. Module and contract files

- [ ] 2.1 Maven module (`com.tenavu`, Apache-2.0, `NOTICE`, `@JavaVersionSupport(JAVA_17)`, minimum 4.9.0); fill AGENTS.md Build, Test and Run. Verify: `mvn clean verify` succeeds.
- [ ] 2.2 Copy schemas, `uk.yaml` and masking vectors with the pinned commit and the comparison script (D2). Verify: the script exits 0 against that commit and non-zero after a one-byte edit.

## 3. Data policy

- [ ] 3.1 Vector runner, then floor, detectors, actions and modes until it passes. Unit `ContractVectorsTest`: "All vectors pass" (also checks every file ran), "A case does not match" (altered fixture fails with its id).
- [ ] 3.2 Floor and masking cases. Unit `MaskingTest`: "Secret and card number", "Policy tries to lower the floor", "E-mail inside the body", "Hash without a key", "More than 50 masked paths", "JSON content", "Number that cannot be read exactly", "Unreadable content", "Hashed value"; one test per detector skip condition (D4).
- [ ] 3.3 Layers and packs. Unit `PolicyLayersTest`: "Application overrides company", "Environment overrides the files", "No policy", "NINO with the pack", "Pack not turned on".
- [ ] 3.4 Fail on unloadable policy. Unit `PolicyLoadingTest`: "Missing company policy", "Cycle"; integration check from S3 that the deployment itself fails.

## 4. Log operation

- [ ] 4.1 Event building and size limit. Unit `EventTest` (output validated against the schema): "Exactly at the limit", "Dropping the payload is enough", "Content also too large".
- [ ] 4.2 The operation. Integration `log-operation-test-suite.xml`: "Event with all required fields", "Two executions", "Concurrent executions" (log-events), "Inside a trace", "Outside a trace", "Payload enabled at DEBUG", "Payload at INFO", "Property absent", "Payload logged and then used".
- [ ] 4.3 Output. Integration `log-output-test-suite.xml`, default logging configuration: "Standard layout", "MDC untouched", "Target holds the masked event", "Truncated event in target" (per Q5).

## 5. Scope

- [ ] 5.1 The scope. Integration `log-request-test-suite.xml`: "Successful call", "Inner processor fails", "Delayed call", "Concurrent executions" (outbound-request-logging), "Result passes through", "Empty chain result"; extend "MDC untouched" to the scope.

## 6. Documentation and final checks

- [ ] 6.1 `README.md`, `docs/architecture.md` and `docs/adr/` as the proposal's Documentation section lists, with the limits and the measured cost. Verify: the README example runs as written in an application with default logging.
- [ ] 6.2 Measure CPU per event with replacement and layers at 200 B, 2 KB and 7168 B and record it in the vault and README (no threshold is specified). Verify: the command and numbers are recorded.
- [ ] 6.3 Verify: `mvn clean verify` and `openspec validate --all --strict` pass, and a consumer application on 4.9 LTS builds and deploys with the dependency.

## Workflow follow-up

- Update the vault `_index.md` and archive the change after merge.
- Release and Maven Central publication are a separate change (Q13).
