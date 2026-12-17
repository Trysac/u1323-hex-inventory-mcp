package io.github.trysac.hex_inventory_mcp.application.port.in;

import io.github.trysac.hex_inventory_mcp.application.view.StockView;
import io.github.trysac.hex_inventory_mcp.domain.model.Quantity;
import io.github.trysac.hex_inventory_mcp.domain.model.Sku;
import java.util.List;

/** Inbound query port for stock information. */
public interface StockQuery {

  /**
   * Returns the stock of one item.
   *
   * @param sku the item to look up
   * @return the stock view
   * @throws IllegalArgumentException when the SKU is unknown
   */
  StockView getStock(Sku sku);

  /**
   * Returns every item whose stock is strictly under the threshold, ordered by SKU.
   *
   * @param threshold the exclusive threshold
   * @return the matching items, ordered by SKU
   */
  List<StockView> listLowStock(Quantity threshold);
}
