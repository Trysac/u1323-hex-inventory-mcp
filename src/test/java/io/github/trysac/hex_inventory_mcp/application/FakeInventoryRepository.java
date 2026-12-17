package io.github.trysac.hex_inventory_mcp.application;

import io.github.trysac.hex_inventory_mcp.application.port.out.InventoryRepository;
import io.github.trysac.hex_inventory_mcp.domain.model.Inventory;
import io.github.trysac.hex_inventory_mcp.domain.model.Sku;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/** Hand-written fake of the outbound repository port, used by the application tests. */
final class FakeInventoryRepository implements InventoryRepository {

  private final Map<Sku, Inventory> items = new HashMap<>();

  @Override
  public Optional<Inventory> findBySku(Sku sku) {
    return Optional.ofNullable(items.get(sku));
  }

  @Override
  public List<Inventory> findAll() {
    return List.copyOf(items.values());
  }

  @Override
  public void save(Inventory item) {
    items.put(item.sku(), item);
  }
}
