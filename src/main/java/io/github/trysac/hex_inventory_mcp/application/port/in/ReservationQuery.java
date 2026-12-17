package io.github.trysac.hex_inventory_mcp.application.port.in;

import io.github.trysac.hex_inventory_mcp.application.view.ReservationView;
import io.github.trysac.hex_inventory_mcp.domain.model.Sku;
import java.util.List;

/** Inbound query port for reservations. */
public interface ReservationQuery {

  /**
   * Returns the active reservations of one item.
   *
   * @param sku the item to look up
   * @return the reservations, in creation order
   * @throws IllegalArgumentException when the SKU is unknown
   */
  List<ReservationView> getReservations(Sku sku);
}
