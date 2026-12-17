package io.github.trysac.hex_inventory_mcp.bootstrap;

import io.github.trysac.hex_inventory_mcp.adapters.in.mcp.McpInventoryServerFactory;
import io.modelcontextprotocol.server.McpSyncServer;
import java.util.concurrent.CountDownLatch;

/** Entry point that serves the read-only inventory over MCP on standard input and output. */
public final class InventoryMcpServer {

  private InventoryMcpServer() {}

  /**
   * Starts the server on stdio and blocks until the process is asked to shut down.
   *
   * @param args ignored command-line arguments
   * @throws InterruptedException when the shutdown latch is interrupted
   */
  public static void main(String[] args) throws InterruptedException {
    CountDownLatch shutdown = new CountDownLatch(1);
    Runtime.getRuntime().addShutdownHook(new Thread(shutdown::countDown));
    McpSyncServer server =
        InventoryBootstrap.buildServer(McpInventoryServerFactory.stdioTransport());
    shutdown.await();
    server.close();
  }
}
