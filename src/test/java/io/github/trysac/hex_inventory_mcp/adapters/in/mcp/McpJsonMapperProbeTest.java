package io.github.trysac.hex_inventory_mcp.adapters.in.mcp;

import static org.junit.jupiter.api.Assertions.assertTrue;

import io.modelcontextprotocol.json.McpJsonMapper;
import org.junit.jupiter.api.Test;

/** Checks that the SDK JSON SPI has an implementation on the classpath. */
class McpJsonMapperSpiTest {

  @Test
  void theFactoryProvidesAJsonMapper() {
    assertTrue(McpJsonMapper.class.isInstance(McpInventoryServerFactory.jsonMapper()));
  }
}
