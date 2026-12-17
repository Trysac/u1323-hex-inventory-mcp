package io.github.trysac.hex_inventory_mcp.application.view;

import io.github.trysac.hex_inventory_mcp.domain.model.Inventory;

/**
 * Read-only projection of the stock of one item.
 *
 * @param sku the item identifier
 * @param stock the current stock
 * @param reserved the reserved units
 * @param available the units still available
 */
public record StockView(String sku, int stock, int reserved, int available) {

  /**
   * Projects an aggregate.
   *
   * @param item the aggregate to project
   * @return the stock view of the item
   */
  public static StockView from(Inventory item) {
    return new StockView(
        item.sku().value(),
        item.stock().value(),
        item.reserved().value(),
        item.available().value());
  }
}
