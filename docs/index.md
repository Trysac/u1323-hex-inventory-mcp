# hex-inventory-mcp

Inventory with DDD exposed as a read-only MCP server in Java, built with the official MCP Java
SDK.

MCP servers often expose raw tables. This one exposes only the application's read queries, so
the contract stays narrow and checked: exactly three tools — `get_stock`, `list_low_stock` and
`get_reservations` — each mapped to one query port (`StockQuery`, `ReservationQuery`). No write
tool exists; a write intent is an unknown tool and fails with JSON-RPC `-32602`, a missing `sku`
fails with `-32602`.

The domain is a pure-Java hexagonal core: the `Inventory` aggregate keeps stock at `0` or more
and reservations at most equal to stock, raising sealed domain events on every change; the
application layer defines the ports and read-only use cases; adapters provide the MCP transport
and an in-memory store; the bootstrap wires everything over stdio.

See the repository for the architecture record (`docs/ARCHITECTURE.md`), the domain glossary
(`docs/dominio.md`) and how to verify everything offline (`README.md`, section *How to verify*).

MIT licensed.
