## Purpose

The connector's implementation of the data policy of the tenavu contract: loading its layers, masking values before they are logged, and proving conformance.

Section names in quotes are headings of `tenavu-contract` `docs/contract.md` §2 at the pinned commit. What the contract states as a default stays a default.

## ADDED Requirements

### Requirement: Floor
The engine SHALL implement contract §2 "Floor" and "Floor detectors on keys" for the values it masks.

#### Scenario: Floor cannot be lowered
- **WHEN** vector cases `floor-allow-does-not-exempt-floor`, `floor-cannot-be-lowered` and `floor-company-cannot-be-lowered` run
- **THEN** each output equals its expected value

### Requirement: Detectors and procedures
The engine SHALL implement contract §2 "Detectors", "Neutral detectors", "The `pan` procedure", "Order" and "Checksums".

#### Scenario: Match that fails its check
- **WHEN** vector cases `floor-pan-fails-luhn`, `default-iban-bad-checksum` and `uk-nhs-invalid-checksum` run
- **THEN** each output equals its expected value

#### Scenario: Pre-check changes nothing
- **WHEN** a value lacks a character a detector cannot match without
- **THEN** the output is the same as with that detector run

### Requirement: Rules, actions and modes
The engine SHALL implement contract §2 "Classes", "Names", "Which rule wins", "`allow` entries", "Modes", "Strict mode", "`last4` on a field" and "A name rule on an object or an array".

#### Scenario: Hash without a key warns once
- **WHEN** one loaded policy asks for `hash`, has no key and masks two values
- **THEN** both are redacted and one warning is logged

#### Scenario: Allow by path
- **WHEN** `allow` names one path and the same field name also appears elsewhere under a rule
- **THEN** only the value at that path is exempt

### Requirement: Policy layers
The engine SHALL implement contract §2 "Layers" and "How layers combine". Without an application policy, the contract's defaults SHALL apply with the environment properties still applied over them.

#### Scenario: No application policy
- **WHEN** there is no application policy and no property
- **THEN** the floor and `default` mode apply

#### Scenario: Property without a policy
- **WHEN** there is no application policy and `tenavu.policy.mode` is `strict`
- **THEN** values are masked in strict mode

#### Scenario: Diamond extends
- **WHEN** two company policies both extend a third
- **THEN** the third is applied once, at its first position

### Requirement: Country packs
The module SHALL ship the `uk` pack identical to the contract's `packs/uk.yaml`, and SHALL load another pack that a policy names from `tenavu/packs/<name>.yaml` on the given classpath (contract §2 "Country packs").

#### Scenario: Company pack
- **WHEN** `packs` names a pack present on the classpath
- **THEN** its names and detectors apply

#### Scenario: Pack not turned on
- **WHEN** vector case `uk-nino-without-pack` runs
- **THEN** the value is unchanged

### Requirement: Unloadable policy
Loading SHALL fail, naming the file, for a policy or pack that is missing, unreadable, invalid against its contract schema, or in an `extends` cycle. No partial or weaker policy SHALL be returned (contract §2 "When masking fails", "How layers combine").

#### Scenario: Missing company policy
- **WHEN** `extends` names a policy that is not on the classpath
- **THEN** loading fails naming it

#### Scenario: Invalid file
- **WHEN** a policy has an unknown key or a pack lacks `name`
- **THEN** loading fails naming the file

#### Scenario: Cycle
- **WHEN** two company policies extend each other
- **THEN** loading fails

### Requirement: Input forms
The engine SHALL accept a value as JSON text or as Java maps, lists, strings, numbers, booleans and nulls, and mask both by structure, reading numbers as contract §2 states.

#### Scenario: Same data, both forms
- **WHEN** one object with a nested `password` is given as JSON text and as maps
- **THEN** both outputs are equal and lack the password

#### Scenario: Number that cannot be read exactly
- **WHEN** a Java `double` holds more than 15 significant digits
- **THEN** it becomes `[REDACTED]` and its path is returned

### Requirement: Masked paths
The engine SHALL return, with the masked value, the paths it masked as contract §1 defines `tenavu.masked_fields`.

#### Scenario: More than 50 paths
- **WHEN** 60 fields are masked
- **THEN** all 60 values are masked and 50 paths are returned

### Requirement: Masking fails closed
The engine SHALL implement contract §2 "When masking fails" for values, keys and whole inputs, including an input it cannot read or a Java type it does not accept. It SHALL NOT throw the value back in an exception or a log message.

#### Scenario: Malformed JSON
- **WHEN** malformed JSON text holding a secret is masked
- **THEN** the result is `[REDACTED]` and no log message holds the secret

#### Scenario: Unsupported type
- **WHEN** a map holds an object of a type that is not accepted
- **THEN** that value becomes `[REDACTED]` and the rest is masked normally

### Requirement: Caller data and concurrency
The engine SHALL NOT change the objects it is given, and one loaded policy SHALL be safe for concurrent calls.

#### Scenario: Input after masking
- **WHEN** a map with a secret is masked
- **THEN** the caller's map is unchanged

#### Scenario: Concurrent calls
- **WHEN** different inputs are masked concurrently with one policy
- **THEN** each result holds only its own data and paths

### Requirement: Contract conformance in the build
The build SHALL run every masking vector of a pinned `tenavu-contract` commit. A mismatch, or a masking vector file or case that is not run, SHALL fail the build.

#### Scenario: All vectors pass
- **WHEN** the tests run
- **THEN** every case of every `vectors/masking/` file is executed and matches

#### Scenario: A case does not match
- **WHEN** an expected value differs from the output
- **THEN** the build fails naming the case id
