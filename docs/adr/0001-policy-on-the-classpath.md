# ADR 1: The policy is a file on the classpath

## Status

Accepted (2026-12-02), with one point open before the log operation.

## Context

The log operation and the scope must mask one way. A Mule scope cannot receive a configuration
element. Companies share policies and packs as jars.

## Decision

The application policy is `tenavu/policy.yaml` on the classpath, plus the contract's environment
properties. The engine takes a `ClassLoader` and a property lookup.

## Consequences

- No Mule configuration element; one loaded policy per application.
- Measured on Mule EE 4.9.24 (MUnit embedded container): an extension reads the application's own
  files and properties at initialisation, and can fail the deployment. A secure property resolves
  only as `secure::tenavu.policy.hash_key`.
- Files of a company jar are **not** visible to the extension's class loader. They are visible
  through the runtime's internal `MuleContext.getExecutionClassLoader()`, or when the application
  declares the jar in `sharedLibraries`. **Open:** which of the two the extension uses.
