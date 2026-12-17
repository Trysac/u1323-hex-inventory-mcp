package io.github.trysac.hex_inventory_mcp.domain.model;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.jqwik.api.ForAll;
import net.jqwik.api.Property;
import net.jqwik.api.constraints.IntRange;

/**
 * Properties of the {@link Inventory} aggregate: reservations never exceed stock, whatever the
 * order and size of the reserve attempts.
 */
class InventoryPropertiesTest {

  @Property
  void reservedNeverExceedsStock(
      @ForAll @IntRange(min = 0, max = 1000) int stock,
      @ForAll @IntRange(min = 0, max = 1000) int first,
      @ForAll @IntRange(min = 0, max = 1000) int second) {
    Inventory item = new Inventory(new Sku("SKU-P"), Quantity.of(stock));
    int total = 0;
    int attempt = 0;
    for (int quantity : new int[] {first, second}) {
      try {
        item.reserve("RES-" + attempt, Quantity.of(quantity));
        total += quantity;
      } catch (InsufficientStockException expectedWhenItDoesNotFit) {
        // the invariant must hold, the attempt is simply rejected
      }
      attempt++;
    }
    assertTrue(item.reserved().value() <= item.stock().value());
    assertTrue(item.available().value() >= 0);
    assertEquals(total, item.reserved().value());
    assertEquals(total, item.reservations().stream().mapToInt(r -> r.quantity().value()).sum());
  }

  @Property
  void releasedUnitsReturnToAvailable(
      @ForAll @IntRange(min = 1, max = 1000) int stock,
      @ForAll @IntRange(min = 1, max = 1000) int reservedUnits) {
    Inventory item = new Inventory(new Sku("SKU-P"), Quantity.of(stock));
    int wanted = Math.min(reservedUnits, stock);
    item.reserve("RES-P", Quantity.of(wanted));
    item.release("RES-P");
    assertEquals(stock, item.available().value());
    assertEquals(0, item.reserved().value());
  }
}
