All tests are JUnit unit tests under `src/test/java/` under package `com.tenavu.log`. `mvn` means Maven 3.9 on Java 17.

## 1. Contract and spikes

- [ ] 1.1 Pull request in `tenavu-contract` with the sentences of D7 and D9; Bruno approves. **Blocks 3.5 and the shadow behaviour in 3.3.** Verify: merged, `scripts/check.py` passes, design.md names the new commit, the copies of 2.2 are re-pinned to it and the spec cites the new text.
- [ ] 1.2 Spikes S1 and S2. Verify: result, command and log in a vault evidence note; design.md updated; a failure goes back to Bruno (D5).

## 2. Module and contract files

- [ ] 2.1 Maven module `com.tenavu:tenavu-log-connector` (D1, D3), `NOTICE`, AGENTS.md Build and Test lines. Verify: `mvn clean verify` succeeds and `mvn dependency:tree` lists only D3's dependencies and what they bring.
- [ ] 2.2 Copy `uk.yaml`, schemas and masking vectors with the commit and the comparison script (D4). Verify: the script exits 0, and non-zero after a one-byte edit.

## 3. Engine

- [ ] 3.1 Vector runner `ContractVectorsTest`: "All vectors pass" (compares files and case counts with what ran), "A case does not match" (altered fixture fails with its id). Verify: `mvn test`; it fails until 3.2 to 3.4 are done.
- [ ] 3.2 Floor, detectors, rules and modes. `ContractVectorsTest`: "Floor cannot be lowered", "Match that fails its check", "Pack not turned on". `MaskingTest`: "Pre-check changes nothing" (one test per condition), "Hash without a key warns once", "Allow by path". Verify: `mvn test`.
- [ ] 3.3 Loading, layers and packs. `PolicyLayersTest`: "Application policy file", "No application policy", "Property without a policy", "Diamond extends", "Company pack", "Shadowed uk pack" (after 1.1), "Misspelt mode", "Empty hash key". `PolicyLoadingTest`: "Broken shadow file". `PolicyLoadingTest`: "Missing company policy", "Invalid file" (also rejected by the schema, D3), "Cycle". Verify: `mvn test`.
- [ ] 3.4 Inputs, results and failures. `EngineInputTest`: "Same data, both forms", "Number that cannot be read exactly", "More than 50 paths", "Malformed JSON", "Unsupported type", "Complete on return", "Input after masking", "Concurrent calls". Verify: `mvn clean verify`.
- [ ] 3.5 Values outside content and payload (needs 1.1). `OutsideContentTest`: "Strict mode and body", "Secret in an attribute", "User id". Verify: `mvn clean verify`.

## 4. Documentation

- [ ] 4.1 `README.md`, `docs/architecture.md`, `docs/adr/`, with the floor's limits and, in the README, that a classpath `tenavu/packs/uk.yaml` replaces the shipped pack and can weaken it. Verify: every item of the proposal's Documentation section exists and matches the code.
- [ ] 4.2 Measure CPU per value with replacement and layers at 200 B, 2 KB and 7168 B; no threshold is specified. Verify: command and numbers recorded in the vault note.

## Workflow follow-up

- Update the vault `_index.md` and archive the change after merge.
- Next changes, in order: the log operation, then the outbound scope.
