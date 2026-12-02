## Purpose

A scope around an outbound call that logs the request's start and end as tenavu log events, with the time it took.

## ADDED Requirements

### Requirement: Events around the call
The scope SHALL write a `BEFORE_REQUEST` event before its first inner processor runs and, when the inner processors succeed, an `AFTER_REQUEST` event after the last one. Both SHALL meet the `log-events` and `data-policy` requirements.

#### Scenario: Successful call
- **WHEN** the inner processors succeed
- **THEN** `BEFORE_REQUEST` and then `AFTER_REQUEST` are written with the same correlation id

#### Scenario: Inner processor fails
- **WHEN** an inner processor raises an error
- **THEN** the `BEFORE_REQUEST` event has already been written (the rest is Q7)

### Requirement: Duration
The `AFTER_REQUEST` event SHALL carry the elapsed time of that execution of the inner processors, in the field decided in Q1.

#### Scenario: Delayed call
- **WHEN** the inner processors take at least 200 ms
- **THEN** the recorded duration is at least 200 ms and the `BEFORE_REQUEST` event has none

#### Scenario: Concurrent executions
- **WHEN** a slow and a fast execution of the same scope overlap
- **THEN** each `AFTER_REQUEST` carries its own duration

### Requirement: The scope is transparent on success
On success, the message and variables after the scope SHALL be those the inner processors produced.

#### Scenario: Result passes through
- **WHEN** the inner processor returns a payload and attributes
- **THEN** the flow after the scope sees the same payload, media type and attributes

#### Scenario: Empty chain result
- **WHEN** the inner processor returns a null payload
- **THEN** the payload after the scope is null
