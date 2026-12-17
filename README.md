# hex-inventory-mcp

[![CI](https://github.com/Trysac/u1323-hex-inventory-mcp/actions/workflows/ci.yml/badge.svg)](https://github.com/Trysac/u1323-hex-inventory-mcp/actions/workflows/ci.yml)

Inventory with DDD exposed as a **read-only MCP server** in Java, built with the official MCP Java
SDK. MCP servers often expose raw tables; this one exposes only the application's read queries,
so the contract stays narrow and checked.

## Public API

MCP tools (exactly three, all read-only):

| Tool | Maps to | Description |
|---|---|---|
| `get_stock` | `StockQuery#getStock` | Stock, reserved and available units of one SKU |
| `list_low_stock` | `StockQuery#listLowStock` | Every SKU whose stock is under a threshold (default `10`) |
| `get_reservations` | `ReservationQuery#getReservations` | Active reservations of one SKU |

Query ports (Java): `io.github.trysac.hex_inventory_mcp.application.port.in.StockQuery` and
`io.github.trysac.hex_inventory_mcp.application.port.in.ReservationQuery`.

An unknown tool or any write intent returns a JSON-RPC error with code `-32602`; a tool call with
a missing or invalid `sku` returns `-32602`.

## Usage

```java
InMemoryInventoryRepository repository = InventoryBootstrap.seedRepository();
StockQuery stock = new StockQueryService(repository);
ReservationQuery reservations = new ReservationQueryService(repository);

try (McpSyncServer server = McpInventoryServerFactory.create(
        new StdioServerTransportProvider(), stock, reservations)) {
    CountDownLatch shutdown = new CountDownLatch(1);
    shutdown.await(); // serves MCP over stdio until the process is stopped
}
```

To run the demo server over stdio: `mvn -q compile exec:java -Dexec.mainClass=io.github.trysac.hex_inventory_mcp.bootstrap.InventoryMcpServer`

## How to verify

```bash
mvn spotless:check   # google-java-format
mvn test             # JUnit 5 + jqwik tests, JaCoCo coverage (>= 80%)
java scripts/Check.java  # every gate: format, lint, tests, coverage, docs, secret scan
```

The recorded stdio session in `src/test/resources/fixtures/` is replayed against the real SDK
server in `McpStdioReplayTest`, so the MCP contract is checked on every test run, offline.

## Design

Hexagonal architecture in one Maven module; see `docs/ARCHITECTURE.md` for the layers and the
recorded decisions, and `docs/dominio.md` for the ubiquitous language, the aggregate invariants
and the context map. Layer rules are enforced by ArchUnit in `make ci`.

## License

MIT — see `LICENSE`.
