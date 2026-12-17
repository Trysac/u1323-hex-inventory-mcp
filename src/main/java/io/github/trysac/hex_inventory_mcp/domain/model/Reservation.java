package io.github.trysac.hex_inventory_mcp.domain.model;

import java.util.Objects;

/**
 * Immutable reservation of units of one SKU.
 *
 * @param id the reservation identifier
 * @param sku the reserved item
 * @param quantity the number of reserved units
 */
public record Reservation(String id, Sku sku, Quantity quantity) {

  /** Maximum length of a reservation identifier. */
  public static final int MAX_ID_LENGTH = 64;

  /**
   * Validates the reservation.
   *
   * @throws NullPointerException when an argument is null
   * @throws IllegalArgumentException when the identifier is blank or longer than {@link
   *     #MAX_ID_LENGTH} characters
   */
  public Reservation {
    Objects.requireNonNull(id, "id must not be null");
    Objects.requireNonNull(sku, "sku must not be null");
    Objects.requireNonNull(quantity, "quantity must not be null");
    String normalized = id.strip();
    if (normalized.isEmpty() || normalized.length() > MAX_ID_LENGTH) {
      throw new IllegalArgumentException(
          "reservation id must be 1 to " + MAX_ID_LENGTH + " characters");
    }
    id = normalized;
  }
}
