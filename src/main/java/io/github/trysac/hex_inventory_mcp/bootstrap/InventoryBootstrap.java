package io.github.trysac.hex_inventory_mcp.bootstrap;

import io.github.trysac.hex_inventory_mcp.adapters.in.mcp.McpInventoryServerFactory;
import io.github.trysac.hex_inventory_mcp.adapters.out.persistence.InMemoryInventoryRepository;
import io.github.trysac.hex_inventory_mcp.application.port.in.ReservationQuery;
import io.github.trysac.hex_inventory_mcp.application.port.in.StockQuery;
import io.github.trysac.hex_inventory_mcp.application.service.ReservationQueryService;
import io.github.trysac.hex_inventory_mcp.application.service.StockQueryService;
import io.github.trysac.hex_inventory_mcp.domain.model.Inventory;
import io.github.trysac.hex_inventory_mcp.domain.model.Quantity;
import io.github.trysac.hex_inventory_mcp.domain.model.Sku;
import io.modelcontextprotocol.server.McpSyncServer;
import io.modelcontextprotocol.server.transport.StdioServerTransportProvider;

/** Wires the layers together: repository, query use cases and the MCP inbound adapter. */
public final class InventoryBootstrap {

  private InventoryBootstrap() {}

  /**
   * Creates the seeded in-memory repository used by the demo server.
   *
   * @return the repository with three demo items
   */
  public static InMemoryInventoryRepository seedRepository() {
    InMemoryInventoryRepository repository = new InMemoryInventoryRepository();
    Inventory sku1 = new Inventory(new Sku("SKU-1"), Quantity.of(25));
    sku1.reserve("RES-1", Quantity.of(5));
    Inventory sku2 = new Inventory(new Sku("SKU-2"), Quantity.of(8));
    Inventory sku3 = new Inventory(new Sku("SKU-3"), Quantity.of(3));
    sku3.reserve("RES-2", Quantity.of(3));
    repository.save(sku1);
    repository.save(sku2);
    repository.save(sku3);
    return repository;
  }

  /**
   * Builds the fully wired read-only MCP server.
   *
   * @param transport the stdio transport the server listens on
   * @return the started server
   */
  public static McpSyncServer buildServer(StdioServerTransportProvider transport) {
    InMemoryInventoryRepository repository = seedRepository();
    StockQuery stockQuery = new StockQueryService(repository);
    ReservationQuery reservationQuery = new ReservationQueryService(repository);
    return McpInventoryServerFactory.create(transport, stockQuery, reservationQuery);
  }
}
