package io.github.trysac.hex_inventory_mcp.adapters.in.mcp;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import io.github.trysac.hex_inventory_mcp.application.service.ReservationQueryService;
import io.github.trysac.hex_inventory_mcp.application.service.StockQueryService;
import io.github.trysac.hex_inventory_mcp.bootstrap.InventoryBootstrap;
import io.modelcontextprotocol.spec.McpError;
import io.modelcontextprotocol.spec.McpSchema;
import io.modelcontextprotocol.spec.McpSchema.CallToolRequest;
import java.util.HashMap;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * Tests of the MCP tool handlers, without any transport: every invalid input is rejected with the
 * JSON-RPC invalid-params error, and the read queries answer with the projected JSON.
 */
class McpInventoryServerFactoryTest {

  private StockQueryService stockQuery;
  private ReservationQueryService reservationQuery;

  @BeforeEach
  void setUp() {
    stockQuery = new StockQueryService(InventoryBootstrap.seedRepository());
    reservationQuery = new ReservationQueryService(InventoryBootstrap.seedRepository());
  }

  private static CallToolRequest call(String tool, Map<String, Object> arguments) {
    return new CallToolRequest(tool, arguments, null);
  }

  @Test
  void getStockReturnsTheProjectedJson() {
    McpSchema.CallToolResult result =
        McpInventoryServerFactory.getStockHandler(stockQuery)
            .apply(null, call("get_stock", Map.of("sku", "SKU-1")));
    assertEquals(
        "{\"sku\":\"SKU-1\",\"stock\":25,\"reserved\":5,\"available\":20}",
        ((McpSchema.TextContent) result.content().get(0)).text());
    assertEquals(false, result.isError());
  }

  @Test
  void listLowStockDefaultsToThreshold10() {
    McpSchema.CallToolResult result =
        McpInventoryServerFactory.listLowStockHandler(stockQuery)
            .apply(null, call("list_low_stock", Map.of()));
    assertEquals(
        "[{\"sku\":\"SKU-2\",\"stock\":8,\"reserved\":0,\"available\":8},"
            + "{\"sku\":\"SKU-3\",\"stock\":3,\"reserved\":3,\"available\":0}]",
        ((McpSchema.TextContent) result.content().get(0)).text());
  }

  @Test
  void listLowStockAcceptsAnExplicitThreshold() {
    McpSchema.CallToolResult result =
        McpInventoryServerFactory.listLowStockHandler(stockQuery)
            .apply(null, call("list_low_stock", Map.of("threshold", 26)));
    assertEquals(
        3, ((McpSchema.TextContent) result.content().get(0)).text().split("sku").length - 1);
  }

  @Test
  void getReservationsReturnsTheProjectedJson() {
    McpSchema.CallToolResult result =
        McpInventoryServerFactory.getReservationsHandler(reservationQuery)
            .apply(null, call("get_reservations", Map.of("sku", "SKU-3")));
    assertEquals(
        "[{\"id\":\"RES-2\",\"sku\":\"SKU-3\",\"quantity\":3}]",
        ((McpSchema.TextContent) result.content().get(0)).text());
  }

  @Test
  void missingSkuFailsWithInvalidParams() {
    assertThrows(
        McpError.class,
        () ->
            McpInventoryServerFactory.getStockHandler(stockQuery)
                .apply(null, call("get_stock", Map.of())));
    assertThrows(
        McpError.class,
        () ->
            McpInventoryServerFactory.getStockHandler(stockQuery)
                .apply(null, call("get_stock", null)));
  }

  @Test
  void invalidSkuFailsWithInvalidParams() {
    assertThrows(
        McpError.class,
        () ->
            McpInventoryServerFactory.getStockHandler(stockQuery)
                .apply(null, call("get_stock", Map.of("sku", "SKU_1"))));
  }

  @Test
  void invalidThresholdFailsWithInvalidParams() {
    assertThrows(
        McpError.class,
        () ->
            McpInventoryServerFactory.listLowStockHandler(stockQuery)
                .apply(null, call("list_low_stock", Map.of("threshold", "ten"))));
    assertThrows(
        McpError.class,
        () ->
            McpInventoryServerFactory.listLowStockHandler(stockQuery)
                .apply(null, call("list_low_stock", Map.of("threshold", -1))));
  }

  @Test
  void tooManyArgumentsFailWithInvalidParams() {
    Map<String, Object> arguments = new HashMap<>();
    for (int i = 0; i < McpInventoryServerFactory.MAX_TOOL_ARGUMENTS + 1; i++) {
      arguments.put("arg" + i, i);
    }
    arguments.put("sku", "SKU-1");
    assertThrows(
        McpError.class,
        () ->
            McpInventoryServerFactory.getStockHandler(stockQuery)
                .apply(null, call("get_stock", arguments)));
  }

  @Test
  void unknownSkuFailsWithInvalidParams() {
    assertThrows(
        McpError.class,
        () ->
            McpInventoryServerFactory.getStockHandler(stockQuery)
                .apply(null, call("get_stock", Map.of("sku", "SKU-9"))));
  }
}
