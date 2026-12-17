package io.github.trysac.hex_inventory_mcp.adapters.in.mcp;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.modelcontextprotocol.json.TypeRef;
import io.modelcontextprotocol.spec.McpSchema;
import io.modelcontextprotocol.spec.McpSchema.CallToolRequest;
import io.modelcontextprotocol.spec.McpSchema.JSONRPCMessage;
import io.modelcontextprotocol.spec.McpSchema.JSONRPCNotification;
import io.modelcontextprotocol.spec.McpSchema.JSONRPCRequest;
import java.io.IOException;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

/** Tests of the {@link RecordJsonMapper}, the SDK JSON SPI implementation used by the server. */
class RecordJsonMapperTest {

  private final RecordJsonMapper mapper = RecordJsonMapper.create();

  @Test
  void readsARequestRecord() throws IOException {
    CallToolRequest request =
        mapper.readValue(
            "{\"name\":\"get_stock\",\"arguments\":{\"sku\":\"SKU-1\"}}", CallToolRequest.class);
    assertEquals("get_stock", request.name());
    assertEquals("SKU-1", request.arguments().get("sku"));
  }

  @Test
  void readsAParameterizedType() throws IOException {
    List<Map<String, Object>> values =
        mapper.readValue("[{\"a\":1}]", new TypeRef<List<Map<String, Object>>>() {});
    assertEquals(1, values.size());
    assertEquals(1L, values.get(0).get("a"));
  }

  @Test
  void convertsATreeToARecord() {
    CallToolRequest request =
        mapper.convertValue(
            Map.of("name", "get_reservations", "arguments", Map.of("sku", "SKU-3")),
            CallToolRequest.class);
    assertEquals("get_reservations", request.name());
  }

  @Test
  void picksTheUnionRecordThatMatchesTheMostFields() throws IOException {
    JSONRPCMessage request =
        mapper.readValue(
            "{\"jsonrpc\":\"2.0\",\"id\":3,\"method\":\"tools/call\",\"params\":{}}",
            JSONRPCMessage.class);
    assertTrue(request instanceof JSONRPCRequest, "expected a request but got: " + request);
    JSONRPCMessage notification =
        mapper.readValue(
            "{\"jsonrpc\":\"2.0\",\"method\":\"notifications/initialized\"}", JSONRPCMessage.class);
    assertTrue(
        notification instanceof JSONRPCNotification, "expected a notification but got: " + request);
  }

  @Test
  void writesRecordsMapsAndCollections() throws IOException {
    McpSchema.TextContent content = new McpSchema.TextContent("hello");
    assertEquals("{\"type\":\"text\",\"text\":\"hello\"}", mapper.writeValueAsString(content));
    assertEquals("[1,2]", mapper.writeValueAsString(List.of(1L, 2L)));
    assertEquals("{\"a\":\"b\"}", mapper.writeValueAsString(Map.of("a", "b")));
  }

  @Test
  void rejectsMalformedJson() {
    assertThrows(IOException.class, () -> mapper.readValue("{", CallToolRequest.class));
    assertThrows(IOException.class, () -> mapper.readValue("{\"name\":1}", CallToolRequest.class));
  }
}
