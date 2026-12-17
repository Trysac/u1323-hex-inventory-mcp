package io.github.trysac.hex_inventory_mcp.application;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import io.github.trysac.hex_inventory_mcp.application.service.StockQueryService;
import io.github.trysac.hex_inventory_mcp.application.view.StockView;
import io.github.trysac.hex_inventory_mcp.domain.model.Inventory;
import io.github.trysac.hex_inventory_mcp.domain.model.Quantity;
import io.github.trysac.hex_inventory_mcp.domain.model.Sku;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** Tests of the stock query use case with a hand-written fake of the repository port. */
class StockQueryServiceTest {

  private FakeInventoryRepository repository;
  private StockQueryService service;

  @BeforeEach
  void setUp() {
    repository = new FakeInventoryRepository();
    Inventory sku1 = new Inventory(new Sku("SKU-1"), Quantity.of(25));
    sku1.reserve("RES-1", Quantity.of(5));
    Inventory sku2 = new Inventory(new Sku("SKU-2"), Quantity.of(8));
    Inventory sku3 = new Inventory(new Sku("SKU-3"), Quantity.of(3));
    sku3.reserve("RES-2", Quantity.of(3));
    repository.save(sku1);
    repository.save(sku2);
    repository.save(sku3);
    service = new StockQueryService(repository);
  }

  @Test
  void getStockProjectsTheAggregate() {
    StockView view = service.getStock(new Sku("SKU-1"));
    assertEquals(new StockView("SKU-1", 25, 5, 20), view);
  }

  @Test
  void getStockRejectsUnknownSku() {
    IllegalArgumentException error =
        assertThrows(IllegalArgumentException.class, () -> service.getStock(new Sku("SKU-9")));
    assertEquals("unknown sku: SKU-9", error.getMessage());
  }

  @Test
  void listLowStockWithThreshold10ReturnsOnlyItemsUnder10() {
    List<StockView> low = service.listLowStock(Quantity.of(10));
    assertEquals(List.of(new StockView("SKU-2", 8, 0, 8), new StockView("SKU-3", 3, 3, 0)), low);
  }

  @Test
  void listLowStockWithHighThresholdReturnsEverythingSorted() {
    List<StockView> all = service.listLowStock(Quantity.of(1000));
    assertEquals(List.of("SKU-1", "SKU-2", "SKU-3"), all.stream().map(StockView::sku).toList());
  }

  @Test
  void rejectsNullArguments() {
    assertThrows(NullPointerException.class, () -> service.getStock(null));
    assertThrows(NullPointerException.class, () -> service.listLowStock(null));
    assertThrows(NullPointerException.class, () -> new StockQueryService(null));
  }
}
