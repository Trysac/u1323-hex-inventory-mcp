package io.github.trysac.hex_inventory_mcp.adapters.in.mcp;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;

import io.github.trysac.hex_inventory_mcp.bootstrap.InventoryBootstrap;
import io.modelcontextprotocol.server.McpSyncServer;
import java.io.BufferedReader;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.io.PipedInputStream;
import java.io.PipedOutputStream;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.Test;

/**
 * Replays a recorded stdio session (initialize, tools/list, tools/call and the error cases) against
 * the real MCP server built with the official SDK, over piped stdio streams, and checks the
 * responses against the recorded fixture. Runs fully offline and deterministically.
 */
class McpStdioReplayTest {

  @Test
  void replaysRecordedSessionWithSameResponses() throws Exception {
    List<String> requests = readFixtureLines("stdio-requests.jsonl");
    List<Object> expectedResponses = parseAll(readFixture("stdio-session.json"));

    PipedInputStream serverInput = new PipedInputStream();
    PipedOutputStream clientWriter = new PipedOutputStream(serverInput);
    LineSink serverWriter = new LineSink();

    McpSyncServer server =
        InventoryBootstrap.buildServer(
            McpInventoryServerFactory.stdioTransport(serverInput, serverWriter));
    ExecutorService reader = Executors.newSingleThreadExecutor();
    try {
      long expectedResponseCount =
          requests.stream().filter(line -> line.contains("\"id\"")).count();
      Future<List<Object>> responses =
          reader.submit(() -> readResponses(serverWriter, (int) expectedResponseCount));
      for (String request : requests) {
        clientWriter.write((request + "\n").getBytes(StandardCharsets.UTF_8));
      }
      clientWriter.flush();
      List<Object> actual = responses.get(60, TimeUnit.SECONDS);
      assertEquals(expectedResponses.size(), actual.size(), "responses received: " + actual);
      actual.sort(Comparator.comparingDouble(McpStdioReplayTest::idOf));
      for (int i = 0; i < actual.size(); i++) {
        assertSubset(expectedResponses.get(i), actual.get(i));
      }
    } finally {
      try {
        clientWriter.close();
      } catch (IOException expectedWhenTheServerAlreadyClosedThePipe) {
        // the pipe may already be closed by the server; nothing to clean up
      }
      server.close();
      reader.shutdownNow();
    }
  }

  /** Reads {@code count} response lines; the server answers concurrently, so order is by id. */
  private static List<Object> readResponses(LineSink sink, int count) throws InterruptedException {
    List<Object> responses = new ArrayList<>();
    while (responses.size() < count) {
      String line = sink.lines.poll(30, TimeUnit.SECONDS);
      if (line == null) {
        break;
      }
      if (!line.isBlank()) {
        responses.add(Json.parse(line));
      }
    }
    return responses;
  }

  private static double idOf(Object response) {
    Object id = ((Map<?, ?>) response).get("id");
    return id instanceof Number number ? number.doubleValue() : Double.MAX_VALUE;
  }

  /**
   * Collects what the server writes, one line at a time. A piped stream would fail with "Pipe
   * broken" as soon as the short-lived thread that wrote last has ended.
   */
  private static final class LineSink extends OutputStream {

    private final BlockingQueue<String> lines = new LinkedBlockingQueue<>();
    private final ByteArrayOutputStream current = new ByteArrayOutputStream();

    @Override
    public synchronized void write(int b) {
      if (b == '\n') {
        lines.add(current.toString(StandardCharsets.UTF_8));
        current.reset();
      } else {
        current.write(b);
      }
    }

    /** Takes the whole buffer under one lock so concurrent responses never interleave. */
    @Override
    public synchronized void write(byte[] bytes, int offset, int length) {
      for (int i = offset; i < offset + length; i++) {
        write(bytes[i]);
      }
    }
  }

  private static List<String> readFixtureLines(String name) throws IOException {
    try (BufferedReader lines =
        new BufferedReader(new InputStreamReader(fixture(name), StandardCharsets.UTF_8))) {
      return lines.lines().filter(line -> !line.isBlank()).toList();
    }
  }

  private static String readFixture(String name) throws IOException {
    StringBuilder out = new StringBuilder();
    try (Reader in = new InputStreamReader(fixture(name), StandardCharsets.UTF_8)) {
      for (int c; (c = in.read()) != -1; ) {
        out.append((char) c);
      }
    }
    return out.toString();
  }

  private static List<Object> parseAll(String json) {
    Object parsed = Json.parse(json);
    assertTrue(parsed instanceof List<?>);
    @SuppressWarnings("unchecked")
    List<Object> list = (List<Object>) parsed;
    return list;
  }

  private static InputStream fixture(String name) {
    InputStream in = McpStdioReplayTest.class.getResourceAsStream("/fixtures/" + name);
    return Objects.requireNonNull(in, "missing fixture: " + name);
  }

  /** Asserts that {@code actual} contains at least the fields of {@code expected}, recursively. */
  private static void assertSubset(Object expected, Object actual) {
    if (expected instanceof Map<?, ?> expectedFields) {
      assertTrue(actual instanceof Map<?, ?>, "expected an object but got: " + actual);
      Map<?, ?> actualFields = (Map<?, ?>) actual;
      for (Map.Entry<?, ?> field : expectedFields.entrySet()) {
        assertTrue(actualFields.containsKey(field.getKey()), "missing field " + field.getKey());
        assertSubset(field.getValue(), actualFields.get(field.getKey()));
      }
    } else if (expected instanceof List<?> expectedItems) {
      assertTrue(actual instanceof List<?>, "expected an array but got: " + actual);
      List<?> actualItems = (List<?>) actual;
      assertEquals(expectedItems.size(), actualItems.size());
      for (int i = 0; i < expectedItems.size(); i++) {
        assertSubset(expectedItems.get(i), actualItems.get(i));
      }
    } else if (expected instanceof Number expectedNumber) {
      assertTrue(actual instanceof Number, "expected a number but got: " + actual);
      assertEquals(
          expectedNumber.doubleValue(), ((Number) actual).doubleValue(), "at " + expectedNumber);
    } else if (!Objects.equals(expected, actual)) {
      fail("expected " + expected + " but got " + actual);
    }
  }

  /** Minimal JSON reader for the recorded fixtures and the server responses. */
  static final class Json {

    private final String text;
    private int position;

    private Json(String text) {
      this.text = text;
    }

    static Object parse(String json) {
      Json parser = new Json(json);
      parser.skipWhitespace();
      Object value = parser.value();
      parser.skipWhitespace();
      if (parser.position != parser.text.length()) {
        throw new IllegalArgumentException("trailing content at " + parser.position);
      }
      return value;
    }

    private Object value() {
      char c = peek();
      return switch (c) {
        case '{' -> object();
        case '[' -> array();
        case '"' -> string();
        case 't' -> literal("true", Boolean.TRUE);
        case 'f' -> literal("false", Boolean.FALSE);
        case 'n' -> literal("null", null);
        default -> number();
      };
    }

    private Map<String, Object> object() {
      expect('{');
      Map<String, Object> fields = new LinkedHashMap<>();
      skipWhitespace();
      if (peek() == '}') {
        position++;
        return fields;
      }
      while (true) {
        skipWhitespace();
        String key = string();
        skipWhitespace();
        expect(':');
        skipWhitespace();
        fields.put(key, value());
        skipWhitespace();
        if (peek() == ',') {
          position++;
        } else {
          expect('}');
          return fields;
        }
      }
    }

    private List<Object> array() {
      expect('[');
      List<Object> items = new ArrayList<>();
      skipWhitespace();
      if (peek() == ']') {
        position++;
        return items;
      }
      while (true) {
        skipWhitespace();
        items.add(value());
        skipWhitespace();
        if (peek() == ',') {
          position++;
        } else {
          expect(']');
          return items;
        }
      }
    }

    private String string() {
      expect('"');
      StringBuilder out = new StringBuilder();
      while (position < text.length()) {
        char c = text.charAt(position++);
        if (c == '"') {
          return out.toString();
        }
        if (c != '\\') {
          out.append(c);
          continue;
        }
        char escaped = text.charAt(position++);
        out.append(
            switch (escaped) {
              case '"' -> '"';
              case '\\' -> '\\';
              case '/' -> '/';
              case 'b' -> '\b';
              case 'f' -> '\f';
              case 'n' -> '\n';
              case 'r' -> '\r';
              case 't' -> '\t';
              case 'u' -> (char) Integer.parseInt(text.substring(position, position + 4), 16);
              default -> throw new IllegalArgumentException("bad escape \\" + escaped);
            });
        if (escaped == 'u') {
          position += 4;
        }
      }
      throw new IllegalArgumentException("unterminated string");
    }

    private Object literal(String word, Object value) {
      if (!text.startsWith(word, position)) {
        throw new IllegalArgumentException("bad literal at " + position);
      }
      position += word.length();
      return value;
    }

    private Number number() {
      int start = position;
      while (position < text.length() && "+-0123456789.eE".indexOf(text.charAt(position)) >= 0) {
        position++;
      }
      String digits = text.substring(start, position);
      if (digits.contains(".") || digits.contains("e") || digits.contains("E")) {
        return Double.parseDouble(digits);
      }
      return Long.parseLong(digits);
    }

    private void expect(char c) {
      if (peek() != c) {
        throw new IllegalArgumentException("expected " + c + " at " + position);
      }
      position++;
    }

    private char peek() {
      if (position >= text.length()) {
        throw new IllegalArgumentException("unexpected end of input");
      }
      return text.charAt(position);
    }

    private void skipWhitespace() {
      while (position < text.length() && Character.isWhitespace(text.charAt(position))) {
        position++;
      }
    }
  }
}
