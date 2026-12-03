## Decision: the repetition check moves to the tests

With company detectors rejected, the only patterns loaded are the shipped pack's, from the module's own jar. Checking them at every deployment can only fail for a defect that a build test catches first.

- Chosen: move `Repetitions` to the test sources and run it over every shipped pack.
- Rejected: keep it in the loader. It would be code no application can reach.

For the same reason the loader keeps reading detectors only for a shipped pack and rejects the key in any other before reading it. The reader of detectors is not otherwise changed; the tests of malformed company detectors go, since the key itself is now the error. `PolicyLoadingTest` still gives a company pack with detectors to the contract's schema, so both reject it.

Nothing else is a decision: the exact keys replace the two prefixes, and the last segment is checked after the floor detectors have run on the whole key.
