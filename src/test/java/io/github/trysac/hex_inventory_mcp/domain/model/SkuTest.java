package io.github.trysac.hex_inventory_mcp.domain.model;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

/** Tests of the {@link Sku} value object. */
class SkuTest {

  @Test
  void normalizesSurroundingCaseAndWhitespace() {
    assertEquals("SKU-1", new Sku(" sku-1 ").value());
    assertEquals("ABC123", new Sku("abc123").value());
  }

  @ParameterizedTest
  @ValueSource(strings = {"", "   ", "SKU_1", "SKU 1", "-SKU", "sku\u00e9"})
  void rejectsInvalidValues(String value) {
    assertThrows(IllegalArgumentException.class, () -> new Sku(value));
  }

  @Test
  void rejectsTooLongValues() {
    assertThrows(IllegalArgumentException.class, () -> new Sku("A".repeat(65)));
    assertEquals(64, new Sku("A".repeat(64)).value().length());
  }

  @Test
  void rejectsNull() {
    assertThrows(NullPointerException.class, () -> new Sku(null));
  }
}
