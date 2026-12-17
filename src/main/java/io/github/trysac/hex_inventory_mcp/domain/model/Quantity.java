package io.github.trysac.hex_inventory_mcp.domain.model;

import java.util.Objects;

/**
 * Immutable quantity of units, zero or more.
 *
 * @param value the number of units
 */
public record Quantity(int value) {

  /** Maximum quantity the domain accepts. */
  public static final int MAX_VALUE = 1_000_000;

  /**
   * Validates the quantity.
   *
   * @throws IllegalArgumentException when the value is negative or above {@link #MAX_VALUE}
   */
  public Quantity {
    if (value < 0 || value > MAX_VALUE) {
      throw new IllegalArgumentException("quantity must be between 0 and " + MAX_VALUE);
    }
  }

  /**
   * Creates a quantity.
   *
   * @param value the number of units
   * @return the validated quantity
   */
  public static Quantity of(int value) {
    return new Quantity(value);
  }

  /**
   * Adds two quantities.
   *
   * @param other the quantity to add
   * @return the sum
   * @throws NullPointerException when {@code other} is null
   * @throws IllegalArgumentException when the sum leaves the valid range
   */
  public Quantity plus(Quantity other) {
    Objects.requireNonNull(other, "other must not be null");
    return new Quantity(value + other.value);
  }

  /**
   * Subtracts a quantity.
   *
   * @param other the quantity to subtract
   * @return the difference
   * @throws NullPointerException when {@code other} is null
   * @throws IllegalArgumentException when the difference would be negative
   */
  public Quantity minus(Quantity other) {
    Objects.requireNonNull(other, "other must not be null");
    if (other.value > value) {
      throw new IllegalArgumentException("quantity cannot go below zero");
    }
    return new Quantity(value - other.value);
  }

  /**
   * Compares quantities.
   *
   * @param other the quantity to compare with
   * @return true when this quantity is strictly smaller
   */
  public boolean isLessThan(Quantity other) {
    Objects.requireNonNull(other, "other must not be null");
    return value < other.value;
  }
}
