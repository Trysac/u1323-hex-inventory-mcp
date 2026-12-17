# Domain model (dominio)

This document describes the domain of `hex-inventory-mcp`: the ubiquitous language, the
aggregates with their invariants, and the context map.

## Ubiquitous language

| Term | Meaning |
|---|---|
| **SKU** | Stock-keeping unit; the identifier of one tracked item (upper-case letters, digits, dashes, at most 64 characters). |
| **Stock** | Units of an SKU physically present; never negative. |
| **Reservation** | Units of an SKU earmarked for an order; identified by an opaque id. |
| **Reserved** | Sum of the units held by the active reservations of an SKU; never above the stock. |
| **Available** | Stock minus reserved: the units that can still be reserved. |
| **Low stock** | An SKU whose stock is strictly under a threshold (default 10). |
| **Insufficient stock** | The situation where an operation would break the stock invariants; raised as `InsufficientStockException` (code `INSUFFICIENT_STOCK`). |

## Aggregates and invariants

### `Inventory` (aggregate root)

One instance per SKU. Invariants, enforced inside the aggregate's own methods:

1. Stock is `0` or more.
2. Reserved units are at most equal to stock.
3. Reservation ids are unique inside the aggregate.

Operations:

- `adjustStock(Quantity)` — sets a new stock level; rejected with `InsufficientStockException`
  when it would leave reservations uncovered.
- `reserve(String, Quantity)` — adds a reservation; rejected with `InsufficientStockException`
  when the units do not fit in the available stock, and with `IllegalArgumentException` for a
  duplicate reservation id.
- `release(String)` — removes a reservation and frees its units.

Every state change raises a domain event from the sealed hierarchy `InventoryEvent`
(`StockReserved`, `StockReleased`); events are drained with `drainEvents()`.

### Value objects

- `Sku` — normalized (trimmed, upper-cased) and validated identifier.
- `Quantity` — a unit count between `0` and `1_000_000`.
- `Reservation` — immutable reservation of `Quantity` units under an id.

## Context map

```
             MCP client (LLM host)
                     |  stdio, JSON-RPC (MCP)
        +---------- v ----------+
        |  adapters/in/mcp      |  get_stock, list_low_stock, get_reservations
        +---------- + ----------+
                   |
        +---------- v ----------+     +-----------------------------+
        |  application          | --> | application/port/out       |
        |  StockQuery,          |     | InventoryRepository (port) |
        |  ReservationQuery     |     +-------------+---------------+
        +---------- + ----------+                   |
                   |                                |
        +---------- v ----------+     +------------- v -------------+
        |  domain               | <-- |  adapters/out/persistence  |
        |  Inventory aggregate  |     |  InMemoryInventoryRepository|
        +-----------------------+     +----------------------------+
```

- **Read-only contract**: the inbound MCP adapter calls application queries only; no write tool
  exists, so a write intent arrives as an unknown tool and fails with JSON-RPC `-32602`.
- The domain imports nothing outside the JDK; the application imports only the domain; adapters
  and the bootstrap wire everything together (enforced by ArchUnit).
