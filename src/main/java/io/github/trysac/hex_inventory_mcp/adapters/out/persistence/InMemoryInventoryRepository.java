package io.github.trysac.hex_inventory_mcp.adapters.out.persistence;

import io.github.trysac.hex_inventory_mcp.application.port.out.InventoryRepository;
import io.github.trysac.hex_inventory_mcp.domain.model.Inventory;
import io.github.trysac.hex_inventory_mcp.domain.model.Sku;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Thread-safe in-memory implementation of the {@link InventoryRepository} port. Bounded to {@link
 * #MAX_ENTRIES} items; when the bound is exceeded the least recently used item is evicted.
 */
public final class InMemoryInventoryRepository implements InventoryRepository {

  /** Maximum number of stored items before the eldest is evicted. */
  public static final int MAX_ENTRIES = 10_000;

  private final Map<Sku, Inventory> items = new LinkedHashMap<>(16, 0.75f, true);
  private final Object lock = new Object();

  /** Creates an empty repository. */
  public InMemoryInventoryRepository() {}

  @Override
  public Optional<Inventory> findBySku(Sku sku) {
    synchronized (lock) {
      return Optional.ofNullable(items.get(sku));
    }
  }

  @Override
  public List<Inventory> findAll() {
    synchronized (lock) {
      return List.copyOf(items.values());
    }
  }

  @Override
  public void save(Inventory item) {
    synchronized (lock) {
      items.put(item.sku(), item);
      while (items.size() > MAX_ENTRIES) {
        Iterator<Sku> eldest = items.keySet().iterator();
        eldest.next();
        eldest.remove();
      }
    }
  }
}
