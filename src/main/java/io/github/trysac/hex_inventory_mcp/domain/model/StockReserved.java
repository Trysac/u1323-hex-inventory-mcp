package io.github.trysac.hex_inventory_mcp.domain.model;

import java.util.Objects;

/**
 * Raised when units of an SKU are reserved.
 *
 * @param sku the item whose stock was reserved
 * @param quantity the number of reserved units
 */
public record StockReserved(Sku sku, Quantity quantity) implements InventoryEvent {

  /**
   * Validates the event.
   *
   * @throws NullPointerException when an argument is null
   */
  public StockReserved {
    Objects.requireNonNull(sku, "sku must not be null");
    Objects.requireNonNull(quantity, "quantity must not be null");
  }
}
