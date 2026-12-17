package io.github.trysac.hex_inventory_mcp.application.port.out;

import io.github.trysac.hex_inventory_mcp.domain.model.Inventory;
import io.github.trysac.hex_inventory_mcp.domain.model.Sku;
import java.util.List;
import java.util.Optional;

/** Outbound port that persists the {@link Inventory} aggregates. */
public interface InventoryRepository {

  /**
   * Finds one item.
   *
   * @param sku the item to look up
   * @return the item, or empty when it does not exist
   */
  Optional<Inventory> findBySku(Sku sku);

  /**
   * Returns every stored item.
   *
   * @return all items
   */
  List<Inventory> findAll();

  /**
   * Stores an item.
   *
   * @param item the item to store
   */
  void save(Inventory item);
}
