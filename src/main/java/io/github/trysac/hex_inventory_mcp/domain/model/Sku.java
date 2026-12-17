package io.github.trysac.hex_inventory_mcp.domain.model;

import java.util.Locale;
import java.util.Objects;

/**
 * Immutable stock-keeping-unit identifier.
 *
 * @param value the normalized identifier, upper-case letters, digits and dashes
 */
public record Sku(String value) {

  /** Maximum length of an SKU. */
  public static final int MAX_LENGTH = 64;

  /**
   * Validates and normalizes the identifier.
   *
   * @throws NullPointerException when {@code value} is null
   * @throws IllegalArgumentException when the value is blank, longer than {@link #MAX_LENGTH}
   *     characters, or contains characters other than letters, digits and dashes
   */
  public Sku {
    Objects.requireNonNull(value, "value must not be null");
    String normalized = value.strip().toUpperCase(Locale.ROOT);
    if (normalized.isEmpty() || normalized.length() > MAX_LENGTH) {
      throw new IllegalArgumentException("sku must be 1 to " + MAX_LENGTH + " characters");
    }
    if (!normalized.matches("[A-Z0-9][A-Z0-9-]*")) {
      throw new IllegalArgumentException("sku must contain only letters, digits and dashes");
    }
    value = normalized;
  }
}
