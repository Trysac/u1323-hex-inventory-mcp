package io.github.trysac.hex_inventory_mcp.application.view;

import io.github.trysac.hex_inventory_mcp.domain.model.Reservation;

/**
 * Read-only projection of one reservation.
 *
 * @param id the reservation identifier
 * @param sku the reserved item
 * @param quantity the reserved units
 */
public record ReservationView(String id, String sku, int quantity) {

  /**
   * Projects a reservation.
   *
   * @param reservation the reservation to project
   * @return the reservation view
   */
  public static ReservationView from(Reservation reservation) {
    return new ReservationView(
        reservation.id(), reservation.sku().value(), reservation.quantity().value());
  }
}
