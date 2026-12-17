# Architecture

`hex-inventory-mcp` is a hexagonal (ports-and-adapters) system in a single Maven module. The
build is fixed to one module, so the four layers are top-level packages under
`io.github.trysac.hex_inventory_mcp` (see ADR 0002 in `docs/decisions/` for that decision).

## Layers

| Package | Role | May import |
|---|---|---|
| `domain` | `Inventory` aggregate, value objects, sealed domain events, `InsufficientStockException` | JDK only |
| `application` | Query ports (`StockQuery`, `ReservationQuery`), outbound port (`InventoryRepository`), read-only views, use-case services | domain |
| `adapters` | `adapters.in.mcp` (MCP server, official SDK), `adapters.out.persistence` (in-memory repository) | application, domain |
| `bootstrap` | Wiring (`InventoryBootstrap`) and the stdio entry point (`InventoryMcpServer`) | adapters, application, domain |

All dependencies point inward. The rules are enforced mechanically by ArchUnit tests in
`src/test/java/.../architecture/HexagonalArchitectureTest.java`, which run in `make ci` and
mirror the rule set of `u1327-archunit-hexagonal-ddd-rules`.

## Recorded design decisions

Only one ADR is emitted per change; the remaining decisions of this iteration are recorded here.

- **Single-module packages as layers** — see the ADR in `docs/decisions/`.
- **Chosen adapters** — the inbound adapter is the official MCP Java SDK over stdio, because the
  acceptance requires the recorded stdio session to replay against the official SDK. The outbound
  adapter is an in-memory repository with a `MAX_ENTRIES` (10 000) least-recently-used eviction
  policy; no database, messaging or HTTP transport is in scope, so no Docker-dependent adapter
  exists and the local gates run fully offline.
- **Event handling** — the aggregate raises events into an internal pending list and callers drain
  them with `drainEvents()`; no event bus or dispatcher is introduced, because the current use
  cases are read-only and a dispatcher would be dead code. The sealed `InventoryEvent` interface
  keeps future handlers exhaustive at compile time.
- **Error mapping** — domain and application rejections are translated to JSON-RPC at the MCP
  boundary only: a missing or invalid `sku` becomes `-32602` (`McpErrorException`), and any write
  intent is an unknown tool, which the SDK answers with `-32602`.

## MCP contract

The server registers exactly three read-only tools, each mapped to one query port:

- `get_stock` → `StockQuery#getStock`
- `list_low_stock` → `StockQuery#listLowStock` (threshold argument, default `10`)
- `get_reservations` → `ReservationQuery#getReservations`

The recorded session in `src/test/resources/fixtures/` is replayed against the real server over
piped stdio streams in `McpStdioReplayTest`, so the contract is regression-tested offline.
