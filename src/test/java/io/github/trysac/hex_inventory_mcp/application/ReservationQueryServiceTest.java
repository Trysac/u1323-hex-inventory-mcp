package io.github.trysac.hex_inventory_mcp.application;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import io.github.trysac.hex_inventory_mcp.application.service.ReservationQueryService;
import io.github.trysac.hex_inventory_mcp.application.view.ReservationView;
import io.github.trysac.hex_inventory_mcp.domain.model.Inventory;
import io.github.trysac.hex_inventory_mcp.domain.model.Quantity;
import io.github.trysac.hex_inventory_mcp.domain.model.Sku;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** Tests of the reservation query use case with a hand-written fake of the repository port. */
class ReservationQueryServiceTest {

  private ReservationQueryService service;

  @BeforeEach
  void setUp() {
    FakeInventoryRepository repository = new FakeInventoryRepository();
    Inventory sku1 = new Inventory(new Sku("SKU-1"), Quantity.of(25));
    sku1.reserve("RES-1", Quantity.of(5));
    Inventory sku2 = new Inventory(new Sku("SKU-2"), Quantity.of(8));
    repository.save(sku1);
    repository.save(sku2);
    service = new ReservationQueryService(repository);
  }

  @Test
  void getReservationsProjectsTheAggregate() {
    assertEquals(
        List.of(new ReservationView("RES-1", "SKU-1", 5)),
        service.getReservations(new Sku("SKU-1")));
  }

  @Test
  void getReservationsReturnsEmptyListWhenNothingIsReserved() {
    assertEquals(List.of(), service.getReservations(new Sku("SKU-2")));
  }

  @Test
  void getReservationsRejectsUnknownSku() {
    IllegalArgumentException error =
        assertThrows(
            IllegalArgumentException.class, () -> service.getReservations(new Sku("SKU-9")));
    assertEquals("unknown sku: SKU-9", error.getMessage());
  }

  @Test
  void rejectsNullArguments() {
    assertThrows(NullPointerException.class, () -> service.getReservations(null));
    assertThrows(NullPointerException.class, () -> new ReservationQueryService(null));
  }
}
