# Single Maven module with layer packages instead of multi-module build

Status: accepted (generated, pending human review)

## Context

The factory pins the build to one Maven module, while the project mandates a hexagonal architecture with domain, application, adapters and bootstrap layers that must be kept independent of each other and verifiable in make ci.

## Decision

Keep one Maven module and express the four layers as top-level packages (domain, application, adapters, bootstrap) under io.github.trysac.hex_inventory_mcp, with all dependencies pointing inward. Enforce the boundaries mechanically with ArchUnit tests (domain depends only on the JDK and itself, application only on domain and itself, adapters and bootstrap are never called inward, ports are interfaces) rather than with module boundaries.

## Consequences

No multi-module build overhead and a single test run; the architecture is guarded by executable ArchUnit rules in the local gates instead of the compiler. Adding a layer violation now fails make ci with a precise rule report. The MCP SDK is reachable only from adapters and bootstrap, keeping the domain pure Java 21.
