All tests are JUnit unit tests under `src/test/java/` in the Q1 package. `mvn` means Maven 3.9 on Java 17.

## 1. Decisions

- [ ] 1.1 Bruno answers Q1 to Q7; update the spec, design and these tasks (Q4 to Q6 add scenarios and tests). Verify: `openspec validate add-data-policy --strict` passes.
- [ ] 1.2 If an answer changes the contract, merge that `tenavu-contract` pull request first. Verify: its `scripts/check.py` passes and design.md names the new commit.
- [ ] 1.3 Spikes S1 and S2. Verify: result, command and log in a vault evidence note; design.md updated; a failure goes back to Bruno (Q2).

## 2. Module and contract files

- [ ] 2.1 Maven module (D1, D3), `NOTICE`, AGENTS.md Build and Test lines. Verify: `mvn clean verify` succeeds and `mvn dependency:tree` lists only D3's dependencies and what they bring.
- [ ] 2.2 Copy `uk.yaml`, schemas and masking vectors with the commit and the comparison script (D4). Verify: the script exits 0, and non-zero after a one-byte edit.

## 3. Engine

- [ ] 3.1 Vector runner `ContractVectorsTest`: "All vectors pass" (compares files and case counts with what ran), "A case does not match" (altered fixture fails with its id). Verify: `mvn test`; it fails until 3.2 to 3.4 are done.
- [ ] 3.2 Floor, detectors, rules and modes. `ContractVectorsTest`: "Floor cannot be lowered", "Match that fails its check", "Pack not turned on". `MaskingTest`: "Pre-check changes nothing" (one test per condition), "Hash without a key warns once", "Allow by path". Verify: `mvn test`.
- [ ] 3.3 Loading, layers and packs. `PolicyLayersTest`: "No application policy", "Property without a policy", "Diamond extends", "Company pack". `PolicyLoadingTest`: "Missing company policy", "Invalid file" (also rejected by the schema, D3), "Cycle". Verify: `mvn test`.
- [ ] 3.4 Inputs, results and failures. `EngineInputTest`: "Same data, both forms", "Number that cannot be read exactly", "More than 50 paths", "Malformed JSON", "Unsupported type", "Input after masking", "Concurrent calls". Verify: `mvn clean verify`.

## 4. Documentation

- [ ] 4.1 `README.md`, `docs/architecture.md`, `docs/adr/`, with the floor's limits. Verify: every item of the proposal's Documentation section exists and matches the code.
- [ ] 4.2 Measure CPU per value with replacement and layers at 200 B, 2 KB and 7168 B; no threshold is specified. Verify: command and numbers recorded in the vault note.

## Workflow follow-up

- Update the vault `_index.md` and archive the change after merge.
- Next changes, in order: the log operation, then the outbound scope.
