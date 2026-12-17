package io.github.trysac.hex_inventory_mcp.adapters.out.persistence;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.trysac.hex_inventory_mcp.domain.model.Inventory;
import io.github.trysac.hex_inventory_mcp.domain.model.Quantity;
import io.github.trysac.hex_inventory_mcp.domain.model.Sku;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;

class InMemoryInventoryRepositoryTest {

  @Test
  void savesAndFindsItems() {
    InMemoryInventoryRepository repository = new InMemoryInventoryRepository();
    Inventory item = new Inventory(new Sku("SKU-1"), Quantity.of(7));
    repository.save(item);
    assertEquals(Optional.of(item), repository.findBySku(new Sku("sku-1")));
    assertEquals(List.of(item), repository.findAll());
    assertEquals(Optional.empty(), repository.findBySku(new Sku("SKU-2")));
  }

  @Test
  void evictsTheEldestItemBeyondMaxEntries() {
    InMemoryInventoryRepository repository = new InMemoryInventoryRepository();
    for (int i = 0; i < InMemoryInventoryRepository.MAX_ENTRIES + 5; i++) {
      repository.save(new Inventory(new Sku("SKU-" + i), Quantity.of(1)));
    }
    assertEquals(InMemoryInventoryRepository.MAX_ENTRIES, repository.findAll().size());
    assertFalse(repository.findBySku(new Sku("SKU-0")).isPresent());
    assertFalse(repository.findBySku(new Sku("SKU-4")).isPresent());
    assertTrue(repository.findBySku(new Sku("SKU-5")).isPresent());
    assertTrue(
        repository
            .findBySku(new Sku("SKU-" + (InMemoryInventoryRepository.MAX_ENTRIES + 4)))
            .isPresent());
  }

  @Test
  void updatingAnExistingItemDoesNotGrowTheStore() {
    InMemoryInventoryRepository repository = new InMemoryInventoryRepository();
    Sku sku = new Sku("SKU-1");
    repository.save(new Inventory(sku, Quantity.of(1)));
    repository.save(new Inventory(sku, Quantity.of(2)));
    assertEquals(1, repository.findAll().size());
    assertEquals(2, repository.findBySku(sku).orElseThrow().stock().value());
  }
}
