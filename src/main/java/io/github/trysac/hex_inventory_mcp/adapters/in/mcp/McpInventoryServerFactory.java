package io.github.trysac.hex_inventory_mcp.adapters.in.mcp;

import io.github.trysac.hex_inventory_mcp.application.port.in.ReservationQuery;
import io.github.trysac.hex_inventory_mcp.application.port.in.StockQuery;
import io.github.trysac.hex_inventory_mcp.domain.model.Quantity;
import io.github.trysac.hex_inventory_mcp.domain.model.Sku;
import io.modelcontextprotocol.json.McpJsonMapper;
import io.modelcontextprotocol.server.McpServer;
import io.modelcontextprotocol.server.McpServerFeatures;
import io.modelcontextprotocol.server.McpSyncServer;
import io.modelcontextprotocol.server.transport.StdioServerTransportProvider;
import io.modelcontextprotocol.spec.McpError;
import io.modelcontextprotocol.spec.McpSchema;
import io.modelcontextprotocol.spec.McpSchema.CallToolRequest;
import io.modelcontextprotocol.spec.McpSchema.CallToolResult;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.List;
import java.util.Map;
import java.util.function.BiFunction;

/**
 * Inbound MCP adapter. Registers exactly the three read-only tools {@code get_stock}, {@code
 * list_low_stock} and {@code get_reservations}, each mapped to one query port; no write tool
 * exists, so every write intent reaches the server as an unknown tool and fails with JSON-RPC error
 * -32602 (the SDK's answer), as does a missing or invalid {@code sku}.
 */
public final class McpInventoryServerFactory {

  /** Name advertised by the MCP server. */
  public static final String SERVER_NAME = "hex-inventory-mcp";

  /** Version advertised by the MCP server. */
  public static final String SERVER_VERSION = "0.1.0";

  /** Upper bound on the number of arguments accepted in a single tool call. */
  public static final int MAX_TOOL_ARGUMENTS = 16;

  /** JSON-RPC error code for invalid parameters. */
  public static final int INVALID_PARAMS = -32602;

  private static final Map<String, Object> SKU_SCHEMA =
      Map.of(
          "type", "object",
          "properties", Map.of("sku", Map.of("type", "string")),
          "required", List.of("sku"));
  private static final Map<String, Object> THRESHOLD_SCHEMA =
      Map.of("type", "object", "properties", Map.of("threshold", Map.of("type", "integer")));

  private McpInventoryServerFactory() {}

  /**
   * Builds the read-only MCP server on the given stdio transport.
   *
   * @param transport the stdio transport the server listens on
   * @param stockQuery the stock query port
   * @param reservationQuery the reservation query port
   * @return the started server; closing it stops the transport
   */
  public static McpSyncServer create(
      StdioServerTransportProvider transport,
      StockQuery stockQuery,
      ReservationQuery reservationQuery) {
    return McpServer.sync(transport)
        .jsonMapper(jsonMapper())
        .serverInfo(SERVER_NAME, SERVER_VERSION)
        // Handlers run on the transport thread: concurrent handlers race on the SDK's single
        // outbound sink and a response can be dropped.
        .immediateExecution(true)
        .tools(
            toolSpec(
                "get_stock",
                "Returns the stock, reserved and available units for one SKU.",
                SKU_SCHEMA,
                getStockHandler(stockQuery)),
            toolSpec(
                "list_low_stock",
                "Returns every SKU whose current stock is under the given threshold (default 10).",
                THRESHOLD_SCHEMA,
                listLowStockHandler(stockQuery)),
            toolSpec(
                "get_reservations",
                "Returns the active reservations of one SKU.",
                SKU_SCHEMA,
                getReservationsHandler(reservationQuery)))
        .build();
  }

  /**
   * Creates a stdio transport on the process standard input and output.
   *
   * @return the stdio transport
   */
  public static StdioServerTransportProvider stdioTransport() {
    return stdioTransport(System.in, System.out);
  }

  /**
   * Creates a stdio transport on the given streams.
   *
   * @param in the stream the server reads requests from
   * @param out the stream the server writes responses to
   * @return the stdio transport
   */
  public static StdioServerTransportProvider stdioTransport(InputStream in, OutputStream out) {
    return new StdioServerTransportProvider(jsonMapper(), in, out);
  }

  /** Handler of the {@code get_stock} tool. */
  static BiFunction<Object, CallToolRequest, CallToolResult> getStockHandler(
      StockQuery stockQuery) {
    return (exchange, request) -> {
      try {
        return text(json(stockQuery.getStock(parseSku(request))));
      } catch (IllegalArgumentException e) {
        throw invalidParams(e.getMessage());
      }
    };
  }

  /** Handler of the {@code list_low_stock} tool. */
  static BiFunction<Object, CallToolRequest, CallToolResult> listLowStockHandler(
      StockQuery stockQuery) {
    return (exchange, request) -> {
      try {
        return text(json(stockQuery.listLowStock(Quantity.of(parseThreshold(request)))));
      } catch (IllegalArgumentException e) {
        throw invalidParams(e.getMessage());
      }
    };
  }

  /** Handler of the {@code get_reservations} tool. */
  static BiFunction<Object, CallToolRequest, CallToolResult> getReservationsHandler(
      ReservationQuery reservationQuery) {
    return (exchange, request) -> {
      try {
        return text(json(reservationQuery.getReservations(parseSku(request))));
      } catch (IllegalArgumentException e) {
        throw invalidParams(e.getMessage());
      }
    };
  }

  /** Extracts and validates the required {@code sku} argument. */
  static Sku parseSku(CallToolRequest request) {
    Map<String, Object> arguments = request.arguments();
    if (arguments != null && arguments.size() > MAX_TOOL_ARGUMENTS) {
      throw invalidParams("too many tool arguments");
    }
    Object value = arguments == null ? null : arguments.get("sku");
    if (!(value instanceof String text) || text.isBlank()) {
      throw invalidParams("missing required argument: sku");
    }
    try {
      return new Sku(text);
    } catch (IllegalArgumentException e) {
      throw invalidParams(e.getMessage());
    }
  }

  /** Extracts the optional {@code threshold} argument, defaulting to 10. */
  static int parseThreshold(CallToolRequest request) {
    Map<String, Object> arguments = request.arguments();
    if (arguments == null || !arguments.containsKey("threshold")) {
      return 10;
    }
    Object value = arguments.get("threshold");
    if (!(value instanceof Integer) && !(value instanceof Long)) {
      throw invalidParams("threshold must be an integer");
    }
    int threshold = ((Number) value).intValue();
    if (threshold < 0 || threshold > Quantity.MAX_VALUE) {
      throw invalidParams("threshold must be between 0 and " + Quantity.MAX_VALUE);
    }
    return threshold;
  }

  private static CallToolResult text(String json) {
    return new McpSchema.CallToolResult(
        List.of(new McpSchema.TextContent(json)), false, null, null);
  }

  private static RuntimeException invalidParams(String message) {
    return new McpError(new McpSchema.JSONRPCResponse.JSONRPCError(INVALID_PARAMS, message, null));
  }

  private static McpServerFeatures.SyncToolSpecification toolSpec(
      String name,
      String description,
      Map<String, Object> schema,
      BiFunction<Object, CallToolRequest, CallToolResult> handler) {
    McpSchema.JsonSchema inputSchema =
        new McpSchema.JsonSchema(
            (String) schema.get("type"),
            castMap(schema.get("properties")),
            castList(schema.get("required")),
            null,
            null,
            null);
    McpSchema.Tool tool =
        new McpSchema.Tool(name, null, description, inputSchema, null, null, null);
    return new McpServerFeatures.SyncToolSpecification(
        tool, (exchange, request) -> handler.apply(exchange, request));
  }

  @SuppressWarnings("unchecked")
  private static Map<String, Object> castMap(Object value) {
    return (Map<String, Object>) value;
  }

  @SuppressWarnings("unchecked")
  private static List<String> castList(Object value) {
    return (List<String>) value;
  }

  /** The JSON mapper of the SDK, implemented over the SDK's own record types. */
  static McpJsonMapper jsonMapper() {
    return RecordJsonMapper.create();
  }

  /** Serializes the read-only views as JSON text. */
  private static String json(Object value) {
    return RecordJsonMapper.toJsonText(value);
  }
}
