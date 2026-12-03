# Spec Delta

## Purpose
The Mule operations of tenavu-log: building the contract's log event from a flow, masking it with the application's data policy and writing it to the application's log.

## ADDED Requirements

### Requirement: The event
Each operation SHALL build one event that is valid against the contract's log event schema: `timestamp`, the severity pair of `level` (default `INFO`), `body` from `message`, `tenavu.contract.version` `1.0`, `tenavu.correlation_id` from the Mule event and `tenavu.flow.name`. Optional parameters left empty SHALL add no field.

#### Scenario: Minimal call
- **WHEN** a flow logs with only a message
- **THEN** the event is valid, has the eight required fields and the flow name, and has no `content`, `payload` or `trace_id`

#### Scenario: Sub-flow
- **WHEN** the operation runs in a sub-flow
- **THEN** `tenavu.flow.name` is the sub-flow's name

### Requirement: Application identity
`service.name` SHALL be the application name, `deployment.environment.name` the property `tenavu.environment.name` and `service.version` the property `tenavu.service.version` when set. A missing or empty `tenavu.environment.name` SHALL fail the deployment, naming the property.

#### Scenario: Identity from the application
- **WHEN** the application sets both properties
- **THEN** the event holds its name, environment and version

#### Scenario: No environment
- **WHEN** `tenavu.environment.name` is not set
- **THEN** the deployment fails naming the property

### Requirement: Optional event fields
`eventName` SHALL set `otel.event.name`, `tracePoint` `tenavu.trace_point`, `processStage` `tenavu.process.stage` and `outcome` `tenavu.outcome`. A value the schema rejects, and the event name `tenavu.audit`, SHALL be left out with a warning naming the field.

#### Scenario: All set
- **WHEN** all four hold accepted values
- **THEN** the event holds the four fields

#### Scenario: Rejected values
- **WHEN** `eventName` is `tenavu.audit` and `outcome` is `Not Ok`
- **THEN** neither field is written, two warnings are logged and the event is valid

### Requirement: Content
`content` SHALL become `tenavu.content`, masked by structure when it is JSON or a Java value; plain text SHALL be masked as a string; any other media type, or content that cannot be read, SHALL become `[REDACTED]`. Without `content` nothing SHALL be taken from the Mule message.

#### Scenario: JSON and Java values
- **WHEN** one flow passes a DataWeave JSON object with a `password`, another the same object as a Java value
- **THEN** both events hold the object without the password

#### Scenario: XML content
- **WHEN** `content` is XML
- **THEN** `tenavu.content` is `[REDACTED]`

#### Scenario: No content
- **WHEN** the payload holds data and `content` is not given
- **THEN** the event has no `tenavu.content` and no `tenavu.payload`

### Requirement: Payload
`payload` SHALL become `tenavu.payload`, masked as `content`, only when `level` is `TRACE` or `DEBUG` and `tenavu.payload.enabled` is `true`; the default is `false`. A value of that property other than `true` or `false` SHALL fail the deployment.

#### Scenario: Enabled at DEBUG
- **WHEN** the property is `true` and a payload is logged at `DEBUG`
- **THEN** the event holds the masked payload

#### Scenario: INFO or not enabled
- **WHEN** the level is `INFO`, or the property is absent
- **THEN** the event has no `tenavu.payload`

#### Scenario: Misspelt property
- **WHEN** `tenavu.payload.enabled` is `yes`
- **THEN** the deployment fails naming the property

### Requirement: The Mule message is not changed
`log` SHALL leave the payload, attributes and variables as they were. Logging a streamed payload SHALL leave it readable by the next processor.

#### Scenario: Message untouched
- **WHEN** a flow logs `#[payload]` with `log`
- **THEN** the next processor reads the same payload

### Requirement: Returning the event
`log-to-target` SHALL build the same event and return it as `application/json`, also when the level is not enabled in the log.

#### Scenario: Target
- **WHEN** a flow uses `log-to-target` with `target`
- **THEN** the variable holds the event written to the log and the payload is unchanged

#### Scenario: Level disabled
- **WHEN** the logger is at `INFO` and `log-to-target` runs at `DEBUG`
- **THEN** nothing is written and the event is returned

### Requirement: Attributes
Each entry of `attributes` SHALL be a top-level field of the event. An entry SHALL be left out, with a warning naming its key, when the schema rejects its key or value, when its key starts with `tenavu.` or `otel.`, or when the operation fills that key itself. Entries with a null value SHALL be left out silently.

#### Scenario: Semantic convention attributes
- **WHEN** `http.request.method` and `com.acme.order_id` are passed
- **THEN** both are in the event

#### Scenario: Rejected entries
- **WHEN** `service.name`, `tenavu.outcome`, `orderId` and `http.response.status_code` `"abc"` are passed
- **THEN** none changes the event, which is valid, and each key is warned

### Requirement: Masking the event
`message`, attributes, `content` and `payload` SHALL be masked once by the data policy, as the contract states for each place. `tenavu.masked_fields` SHALL hold the distinct paths, at most 50, and be absent when nothing was masked. `exception.stacktrace` SHALL be left out above `DEBUG`.

#### Scenario: Masked everywhere
- **WHEN** the message, an attribute and the content each hold an e-mail address
- **THEN** none is in the line and `tenavu.masked_fields` names the three paths

#### Scenario: Stack trace at ERROR
- **WHEN** `exception.stacktrace` is passed at `ERROR`
- **THEN** the event has no stack trace

### Requirement: Event size
An event over 7168 bytes in UTF-8 SHALL lose, in this order and only while still over, `tenavu.payload`, `tenavu.content` and `exception.stacktrace`, and set `tenavu.truncated` to `true`. No other field SHALL be cut; an event still over SHALL be written.

#### Scenario: Large content
- **WHEN** `content` makes the event larger than the limit
- **THEN** the event has no `tenavu.content` and `tenavu.truncated` is `true`

#### Scenario: Large message
- **WHEN** the message alone is over the limit
- **THEN** the event is written whole with `tenavu.truncated` `true`

### Requirement: Writing the event
Both operations SHALL write the event as one line of JSON, the whole log message, to the logger `tenavu.log` at `level`, so the application's log configuration decides level and destination. When the level is not enabled, `log` SHALL do no masking work and write nothing.

#### Scenario: Application log configuration
- **WHEN** the application routes `tenavu.log` to a file at `INFO`
- **THEN** an `INFO` event is a line of that file and a `DEBUG` event is not

#### Scenario: Line breaks
- **WHEN** the message holds line breaks
- **THEN** the event is still one line

### Requirement: Logging never fails the flow
A failure while masking or building an event SHALL NOT raise an error in the flow: what failed SHALL become `[REDACTED]`, and the warning SHALL carry the field and the error class, never the value.

#### Scenario: Unreadable content
- **WHEN** reading `content` throws
- **THEN** the flow continues, `tenavu.content` is `[REDACTED]` and no log line holds the value

### Requirement: Policy loading
The policy SHALL be loaded at deployment, once per application, from the application's resources and those of its jars, with no configuration element and no `sharedLibraries`. `tenavu.policy.hash_key` SHALL be read as a secure property first. A policy or pack that cannot load SHALL fail the deployment.

#### Scenario: Company policy from a jar
- **WHEN** the application's policy extends a policy that a dependency jar holds
- **THEN** the application deploys and the jar's rules mask

#### Scenario: Invalid policy
- **WHEN** the application's policy is invalid
- **THEN** the deployment fails naming the file

#### Scenario: Several operations
- **WHEN** an application with many operations that ask for `hash` without a key masks values
- **THEN** one warning about the key is logged
