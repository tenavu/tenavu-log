## 1. Contract pin

- [ ] 1.1 Move the pin to `7ea0aac`, copy `vectors/packs/` in `scripts/contract-files.sh` and update the copies. Verify: `scripts/contract-files.sh check <tenavu-contract>` is ok.
- [ ] 1.2 The vector runner supports `attributes`, `company_packs` and the `packs` kind. "All vectors pass" and "A case does not match": `ContractVectorsTest` (integration); a pack case with the wrong expectation fails naming its id.

## 2. Company packs

- [ ] 2.1 Reject `detectors` in a listed company pack. "Company pack with a pattern", "Empty detectors", "Unlisted pack with a pattern": `PolicyLoadingTest` (unit).
- [ ] 2.2 "Company pack": `PolicyLayersTest` (unit), names only. "Pack not turned on": `ContractVectorsTest`.
- [ ] 2.3 Move `Repetitions` to the tests. "Unbounded repetition in a shipped pack": `ShippedPackTest` (unit), which also runs it over the shipped pack.

## 3. Attributes

- [ ] 3.1 Exact envelope keys. "Envelope fields untouched", "Other service and severity keys", "Card number as an envelope key", "Object under an envelope key": `OutsideContentTest` (unit).
- [ ] 3.2 Floor names by the last segment. "Last segment", "Floor name elsewhere in the key", "Card number and floor name in one key", "Floor name as a key": `OutsideContentTest` (unit).
- [ ] 3.3 "Strict mode and body", "Rules and allow ignored", "Hash without a key warns once", "Allow by path": the existing tests still pass (unit).

## 4. Documentation

- [ ] 4.1 README (contract link, company packs, limits) and `docs/architecture.md`. Verify: no `5a53061`, `severity_*` or `service.*` claim is left in them.
- [ ] 4.2 `mvn clean verify` and `openspec validate --all --strict` pass.
