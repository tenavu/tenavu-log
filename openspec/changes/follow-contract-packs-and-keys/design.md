## Decision: the repetition check moves to the tests

With company detectors rejected, the only patterns loaded are the shipped pack's, from the module's own jar. Checking them at every deployment can only fail for a defect that a build test catches first.

- Chosen: move `Repetitions` to the test sources and run it over every shipped pack.
- Rejected: keep it in the loader. It would be code no application can reach.

The premise holds because Mule isolates the extension's class loader, so no application or dependency can put its own `com/tenavu/log/packs/uk.yaml` ahead of the module's (ADR 1).

## Decision: the detector reader trusts the shipped pack

The loader reads detectors only for a shipped pack and rejects the key in any other before reading it. Its remaining checks of a detector (keys, id pattern, class, empty or uncompilable regex, checksum algorithm and weights) can no longer be reached by an application either.

- Chosen: remove them; the reader keeps only what building a detector needs. The build proves the shipped pack: it equals the contract's copy (`scripts/contract-files.sh check`, checksums), which the contract validates against its schema, and `ShippedPackTest` loads it.
- Rejected: keep the checks. They would stay in the runtime with no test able to reach them.

The rule that the loader and the schema reject the same files stays for every file an application can supply. `PolicyLoadingTest` still gives a company pack with detectors to the contract's schema, so both reject it.

Nothing else is a decision: the exact keys replace the two prefixes, and the last segment is checked after the floor detectors have run on the whole key.
