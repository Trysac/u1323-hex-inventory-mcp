package io.github.trysac.hex_inventory_mcp.domain.model;

import java.util.Objects;

/**
 * Raised when a reservation of an SKU is released.
 *
 * @param sku the item whose stock was released
 * @param quantity the number of released units
 */
public record StockReleased(Sku sku, Quantity quantity) implements InventoryEvent {

  /**
   * Validates the event.
   *
   * @throws NullPointerException when an argument is null
   */
  public StockReleased {
    Objects.requireNonNull(sku, "sku must not be null");
    Objects.requireNonNull(quantity, "quantity must not be null");
  }
}
