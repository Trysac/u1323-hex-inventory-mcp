package io.github.trysac.hex_inventory_mcp.domain.model;

/** Sealed hierarchy of the domain events raised by the {@link Inventory} aggregate. */
public sealed interface InventoryEvent permits StockReserved, StockReleased {}
