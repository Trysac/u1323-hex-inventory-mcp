package io.github.trysac.hex_inventory_mcp.application.service;

import io.github.trysac.hex_inventory_mcp.application.port.in.ReservationQuery;
import io.github.trysac.hex_inventory_mcp.application.port.out.InventoryRepository;
import io.github.trysac.hex_inventory_mcp.application.view.ReservationView;
import io.github.trysac.hex_inventory_mcp.domain.model.Sku;
import java.util.List;
import java.util.Objects;

/** Use case serving the {@link ReservationQuery} inbound port from the repository. */
public final class ReservationQueryService implements ReservationQuery {

  private final InventoryRepository repository;

  /**
   * Creates the use case.
   *
   * @param repository the outbound repository port
   */
  public ReservationQueryService(InventoryRepository repository) {
    this.repository = Objects.requireNonNull(repository, "repository must not be null");
  }

  @Override
  public List<ReservationView> getReservations(Sku sku) {
    Objects.requireNonNull(sku, "sku must not be null");
    return repository
        .findBySku(sku)
        .orElseThrow(() -> new IllegalArgumentException("unknown sku: " + sku.value()))
        .reservations()
        .stream()
        .map(ReservationView::from)
        .toList();
  }
}
