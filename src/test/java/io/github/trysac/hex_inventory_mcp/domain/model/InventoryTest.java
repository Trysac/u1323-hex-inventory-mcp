package io.github.trysac.hex_inventory_mcp.domain.model;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.Test;

/** Framework-free tests of the {@link Inventory} aggregate and its invariants. */
class InventoryTest {

  private static final Sku SKU = new Sku("SKU-1");

  @Test
  void keepsStockAtZeroOrMore() {
    assertThrows(IllegalArgumentException.class, () -> new Inventory(SKU, Quantity.of(-1)));
    assertEquals(0, new Inventory(SKU, Quantity.of(0)).stock().value());
  }

  @Test
  void reserveUpdatesStateAndRaisesEvent() {
    Inventory item = new Inventory(SKU, Quantity.of(10));
    item.reserve("RES-1", Quantity.of(4));
    assertEquals(4, item.reserved().value());
    assertEquals(6, item.available().value());
    List<InventoryEvent> events = item.drainEvents();
    assertEquals(1, events.size());
    StockReserved event = (StockReserved) events.get(0);
    assertEquals(SKU, event.sku());
    assertEquals(4, event.quantity().value());
    assertTrue(item.drainEvents().isEmpty());
  }

  @Test
  void reserveBeyondStockThrowsInsufficientStock() {
    Inventory item = new Inventory(SKU, Quantity.of(10));
    item.reserve("RES-1", Quantity.of(8));
    InsufficientStockException error =
        assertThrows(InsufficientStockException.class, () -> item.reserve("RES-2", Quantity.of(3)));
    assertEquals("INSUFFICIENT_STOCK", error.getCode());
    assertEquals(8, item.reserved().value());
    assertEquals(1, item.reservations().size());
  }

  @Test
  void rejectsDuplicateReservationIds() {
    Inventory item = new Inventory(SKU, Quantity.of(10));
    item.reserve("RES-1", Quantity.of(1));
    assertThrows(IllegalArgumentException.class, () -> item.reserve("RES-1", Quantity.of(1)));
  }

  @Test
  void releaseFreesUnitsAndRaisesEvent() {
    Inventory item = new Inventory(SKU, Quantity.of(10));
    item.reserve("RES-1", Quantity.of(4));
    item.release("RES-1");
    assertEquals(0, item.reserved().value());
    assertEquals(10, item.available().value());
    List<InventoryEvent> events = item.drainEvents();
    assertEquals(2, events.size());
    StockReleased released = (StockReleased) events.get(1);
    assertEquals(4, released.quantity().value());
  }

  @Test
  void rejectsUnknownReservationOnRelease() {
    Inventory item = new Inventory(SKU, Quantity.of(10));
    assertThrows(IllegalArgumentException.class, () -> item.release("RES-404"));
    assertThrows(NullPointerException.class, () -> item.release(null));
  }

  @Test
  void adjustStockKeepsReservationsCovered() {
    Inventory item = new Inventory(SKU, Quantity.of(10));
    item.reserve("RES-1", Quantity.of(4));
    assertThrows(InsufficientStockException.class, () -> item.adjustStock(Quantity.of(3)));
    item.adjustStock(Quantity.of(4));
    assertEquals(4, item.stock().value());
    assertEquals(0, item.available().value());
  }

  @Test
  void rejectsNullArguments() {
    Inventory item = new Inventory(SKU, Quantity.of(10));
    assertThrows(NullPointerException.class, () -> new Inventory(null, Quantity.of(1)));
    assertThrows(NullPointerException.class, () -> new Inventory(SKU, null));
    assertThrows(NullPointerException.class, () -> item.reserve("RES-1", null));
    assertThrows(NullPointerException.class, () -> item.adjustStock(null));
  }
}
