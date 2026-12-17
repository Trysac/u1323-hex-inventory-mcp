package io.github.trysac.hex_inventory_mcp.domain.model;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** Tests of the {@link Quantity} value object. */
class QuantityTest {

  @Test
  void acceptsZeroAndUpperBound() {
    assertEquals(0, Quantity.of(0).value());
    assertEquals(Quantity.MAX_VALUE, Quantity.of(Quantity.MAX_VALUE).value());
  }

  @Test
  void rejectsNegativeAndTooLargeValues() {
    assertThrows(IllegalArgumentException.class, () -> Quantity.of(-1));
    assertThrows(IllegalArgumentException.class, () -> Quantity.of(Quantity.MAX_VALUE + 1));
  }

  @Test
  void addsQuantities() {
    assertEquals(5, Quantity.of(2).plus(Quantity.of(3)).value());
    assertThrows(
        IllegalArgumentException.class, () -> Quantity.of(Quantity.MAX_VALUE).plus(Quantity.of(1)));
  }

  @Test
  void subtractsQuantities() {
    assertEquals(2, Quantity.of(5).minus(Quantity.of(3)).value());
    assertThrows(IllegalArgumentException.class, () -> Quantity.of(1).minus(Quantity.of(2)));
  }

  @Test
  void comparesQuantities() {
    assertTrue(Quantity.of(1).isLessThan(Quantity.of(2)));
    assertFalse(Quantity.of(2).isLessThan(Quantity.of(2)));
  }

  @Test
  void rejectsNull() {
    assertThrows(NullPointerException.class, () -> Quantity.of(1).plus(null));
    assertThrows(NullPointerException.class, () -> Quantity.of(1).minus(null));
    assertThrows(NullPointerException.class, () -> Quantity.of(1).isLessThan(null));
  }
}
