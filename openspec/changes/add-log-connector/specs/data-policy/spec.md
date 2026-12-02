## Purpose

The data policy applied to every log event before it is written or returned: the contract's floor, detectors, layers, country packs and conformance vectors.

## ADDED Requirements

### Requirement: Floor
The connector SHALL apply the floor of contract §2 to every event: floor names removed, floor detectors and the `pan` procedure applied, no payload or stack trace at INFO or above. No policy, pack, `allow` entry or property SHALL lower it.

#### Scenario: Secret and card number
- **WHEN** content holds `clientSecret` and a Luhn-valid card number
- **THEN** the secret field is removed and the card number keeps at most its last four digits

#### Scenario: Policy tries to lower the floor
- **WHEN** a policy lists `password` in `allow`
- **THEN** `password` is still removed

### Requirement: Detectors, actions and modes
Masking SHALL follow contract §2 for classes and actions, neutral detectors, name and path rules, `allow`, `default` and `strict` modes, detector and rule order, and `tenavu.masked_fields`: paths only, never values, at most 50.

#### Scenario: E-mail inside the body
- **WHEN** the message holds an e-mail address in default mode
- **THEN** only the address is replaced and `tenavu.masked_fields` lists `body`

#### Scenario: Hash without a key
- **WHEN** a policy asks for `hash` and `tenavu.policy.hash_key` is not set
- **THEN** values are redacted and one warning is logged, not one per event

#### Scenario: More than 50 masked paths
- **WHEN** 60 fields are masked
- **THEN** all 60 values are masked and `tenavu.masked_fields` has 50 entries

### Requirement: Structured content is masked by structure
When content or payload is structured data (an object or an array), name and path rules SHALL apply to its fields, and a number SHALL be read from its exact digits (contract §2). Which input types are accepted is Q9.

#### Scenario: JSON content
- **WHEN** content is a JSON object with a nested `password`
- **THEN** that field is removed and recorded by its path

#### Scenario: Number that cannot be read exactly
- **WHEN** a number is held as floating point with more than 15 significant digits
- **THEN** it becomes `[REDACTED]` and its path is recorded

### Requirement: Policy layers
The effective policy SHALL combine the layers as contract §2 defines: floor, packs, company policies by `extends` from `tenavu/policies/<name>.yaml`, application policy, then the environment properties. Without an application policy, the floor and `default` mode SHALL apply.

#### Scenario: Application overrides company
- **WHEN** the application and an extended company policy set different actions for one field
- **THEN** the application's action applies

#### Scenario: Environment overrides the files
- **WHEN** the policy says `default` and `tenavu.policy.mode` is `strict`
- **THEN** events are masked in strict mode

#### Scenario: No policy
- **WHEN** the application configures no policy
- **THEN** floor and neutral detectors apply

### Requirement: Country packs
The extension SHALL ship the `uk` pack identical to the contract's `packs/uk.yaml` and apply a pack only when `packs` names it. Any other pack named there SHALL be loaded from `tenavu/packs/<name>.yaml` on the application's classpath.

#### Scenario: NINO with the pack
- **WHEN** `packs` has `uk` and content holds a National Insurance number
- **THEN** the number is replaced

#### Scenario: Pack not turned on
- **WHEN** no pack is named
- **THEN** the same value stays

### Requirement: Unloadable policy stops the deployment
A policy or pack that cannot be loaded (missing, unreadable, invalid against its contract schema, or an `extends` cycle) SHALL stop the deployment with an error naming the file. The application SHALL NOT run with a weaker policy.

#### Scenario: Missing company policy
- **WHEN** `extends` names a policy that is not on the classpath
- **THEN** the deployment fails naming it

#### Scenario: Cycle
- **WHEN** two company policies extend each other
- **THEN** the deployment fails

### Requirement: Masking fails closed
When masking a value, a key or the event fails, what failed SHALL become `[REDACTED]`, or the whole content and payload when the part is unknown. The warning about it SHALL carry the path and the error class, never the value or a message holding it (contract §2).

#### Scenario: Unreadable content
- **WHEN** content declared as JSON is malformed and holds a secret
- **THEN** the event carries `[REDACTED]` for it, the flow continues and no log line holds the secret

### Requirement: Masked once, input untouched
The connector SHALL mask each value exactly once per event, before size truncation, and SHALL NOT change the application's payload or variables that it reads.

#### Scenario: Payload logged and then used
- **WHEN** a streamed payload with a secret is logged and the flow then reads it
- **THEN** the flow reads the original bytes

#### Scenario: Hashed value
- **WHEN** a field is hashed
- **THEN** the result is the contract's HMAC of the original value, not of a masked one

### Requirement: Contract conformance in the build
The build SHALL run every masking vector of a pinned `tenavu-contract` commit and validate produced events against that commit's schema. Any mismatch, or a vector file that is not run, SHALL fail the build.

#### Scenario: All vectors pass
- **WHEN** the tests run
- **THEN** every case of every `vectors/masking/` file is executed and matches

#### Scenario: A case does not match
- **WHEN** an expected value differs from the output
- **THEN** the build fails naming the case id
