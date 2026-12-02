## Purpose

The log operation of a Mule application: the tenavu log event it builds, its size limit, and how it is written through standard logging.

## ADDED Requirements

### Requirement: Contract log event
Each execution of the log operation at an enabled level SHALL write one event that validates against the contract's `log-event.schema.json` (§1), with the contract version, Mule's correlation id, the chosen trace point (any of the six) and the application's message as `body`.

#### Scenario: Event with all required fields
- **WHEN** a flow logs a message at INFO with trace point `START`
- **THEN** one event is written that validates against the schema, with `severity_text` INFO, `severity_number` 9, `tenavu.trace_point` `START` and the flow's correlation id

#### Scenario: Two executions
- **WHEN** the same Mule event passes the same log operation twice
- **THEN** two events are written, each with its own `timestamp`

#### Scenario: Concurrent executions
- **WHEN** executions with different correlation ids and contents run concurrently
- **THEN** no event holds a correlation id or content of another execution

### Requirement: Context fields
The event SHALL carry `service.name`, `deployment.environment.name` (sources decided in Q4) and `tenavu.flow.name`. It SHALL carry `trace_id` and `span_id` when the execution is inside a trace, and SHALL omit both otherwise (contract §1).

#### Scenario: Inside a trace
- **WHEN** an operation runs in an execution that has a trace context
- **THEN** the event's `trace_id` and `span_id` are the lowercase hex ids of that trace

#### Scenario: Outside a trace
- **WHEN** there is no trace context
- **THEN** the event has neither `trace_id` nor `span_id`

### Requirement: Content and payload
Content chosen by the application SHALL be written, masked, as `tenavu.content`. A payload SHALL be written, masked, as `tenavu.payload` only at TRACE or DEBUG and only when `tenavu.payload.enabled` is true (default false).

#### Scenario: Payload enabled at DEBUG
- **WHEN** the property is true and a payload is passed at DEBUG
- **THEN** the event holds the masked `tenavu.payload`

#### Scenario: Payload at INFO
- **WHEN** the property is true and a payload is passed at INFO
- **THEN** the event has no `tenavu.payload` and the flow continues

#### Scenario: Property absent
- **WHEN** a payload is passed at DEBUG without the property
- **THEN** the event has no `tenavu.payload`

### Requirement: Size limit
An event SHALL be at most 7168 UTF-8 bytes. Above that, after masking, the connector SHALL drop `tenavu.payload`, then `tenavu.content`, then `exception.stacktrace`, only until it fits, and set `tenavu.truncated` to true. It SHALL NOT cut an envelope field.

#### Scenario: Exactly at the limit
- **WHEN** the masked event is 7168 bytes
- **THEN** nothing is dropped and `tenavu.truncated` is absent

#### Scenario: Dropping the payload is enough
- **WHEN** an event with content and payload is over the limit only because of the payload
- **THEN** the payload is dropped, the content stays and `tenavu.truncated` is true

#### Scenario: Content also too large
- **WHEN** the event is still over the limit without the payload
- **THEN** the content is dropped too and every envelope field is whole

### Requirement: One JSON line through standard logging
The event SHALL be the whole message of one log4j2 record on logger `tenavu.log`, as one line of JSON, at the level equal to its `severity_text`. The connector SHALL NOT put anything in the MDC and SHALL NOT require a custom `PatternLayout` or appender.

#### Scenario: Standard layout
- **WHEN** an application with the runtime's default logging configuration logs an event whose message has line breaks
- **THEN** the record's message is a single line that parses as that JSON event

#### Scenario: MDC untouched
- **WHEN** the operation or the scope runs
- **THEN** the MDC keys and values after it are those that were there before

### Requirement: Same object in target
When the application stores the operation's result in a `target`, the variable SHALL hold the same object, field for field, as the line written to the log (contract §1). Pending Q5.

#### Scenario: Target holds the masked event
- **WHEN** content with an e-mail is logged with a `target`
- **THEN** the variable equals the parsed log line and the e-mail is masked in both

#### Scenario: Truncated event in target
- **WHEN** an event over the size limit is logged with a `target`
- **THEN** the variable holds the truncated event, as written
