package io.github.trysac.hex_inventory_mcp.application.service;

import io.github.trysac.hex_inventory_mcp.application.port.in.StockQuery;
import io.github.trysac.hex_inventory_mcp.application.port.out.InventoryRepository;
import io.github.trysac.hex_inventory_mcp.application.view.StockView;
import io.github.trysac.hex_inventory_mcp.domain.model.Quantity;
import io.github.trysac.hex_inventory_mcp.domain.model.Sku;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;

/** Use case serving the {@link StockQuery} inbound port from the repository. */
public final class StockQueryService implements StockQuery {

  private final InventoryRepository repository;

  /**
   * Creates the use case.
   *
   * @param repository the outbound repository port
   */
  public StockQueryService(InventoryRepository repository) {
    this.repository = Objects.requireNonNull(repository, "repository must not be null");
  }

  @Override
  public StockView getStock(Sku sku) {
    Objects.requireNonNull(sku, "sku must not be null");
    return repository
        .findBySku(sku)
        .map(StockView::from)
        .orElseThrow(() -> new IllegalArgumentException("unknown sku: " + sku.value()));
  }

  @Override
  public List<StockView> listLowStock(Quantity threshold) {
    Objects.requireNonNull(threshold, "threshold must not be null");
    return repository.findAll().stream()
        .filter(item -> item.stock().isLessThan(threshold))
        .map(StockView::from)
        .sorted(Comparator.comparing(StockView::sku))
        .toList();
  }
}
