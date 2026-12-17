package io.github.trysac.hex_inventory_mcp.adapters.in.mcp;

import io.modelcontextprotocol.json.McpJsonMapper;
import io.modelcontextprotocol.json.TypeRef;
import java.io.IOException;
import java.lang.reflect.Constructor;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.lang.reflect.ParameterizedType;
import java.lang.reflect.RecordComponent;
import java.lang.reflect.Type;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Minimal JSON mapper implementing the SDK's {@link McpJsonMapper} SPI, so the server needs no
 * third-party JSON library. It serializes records, maps, collections and scalars, and binds parsed
 * JSON trees back onto the SDK's record types, choosing among the records permitted by a sealed
 * interface the one that matches the most fields.
 */
final class RecordJsonMapper implements McpJsonMapper {

  private RecordJsonMapper() {}

  /** Creates the mapper. */
  static RecordJsonMapper create() {
    return new RecordJsonMapper();
  }

  /** Serializes any supported value to JSON text without a checked exception. */
  static String toJsonText(Object value) {
    StringBuilder out = new StringBuilder();
    write(value, out);
    return out.toString();
  }

  @Override
  public <T> T readValue(String json, Class<T> type) throws IOException {
    return readValue(json, (Type) type);
  }

  @Override
  public <T> T readValue(byte[] json, Class<T> type) throws IOException {
    return readValue(new String(json, StandardCharsets.UTF_8), (Type) type);
  }

  @Override
  public <T> T readValue(String json, TypeRef<T> type) throws IOException {
    return readValue(json, typeOf(type));
  }

  @Override
  public <T> T readValue(byte[] json, TypeRef<T> type) throws IOException {
    return readValue(new String(json, StandardCharsets.UTF_8), typeOf(type));
  }

  @Override
  public <T> T convertValue(Object value, Class<T> type) {
    return convert(value, (Type) type);
  }

  @Override
  public <T> T convertValue(Object value, TypeRef<T> type) {
    return convert(value, typeOf(type));
  }

  @Override
  public String writeValueAsString(Object value) throws IOException {
    return toJsonText(value);
  }

  @Override
  public byte[] writeValueAsBytes(Object value) throws IOException {
    return toJsonText(value).getBytes(StandardCharsets.UTF_8);
  }

  @SuppressWarnings("TypeParameterUnusedInFormals")
  private static <T> T convert(Object value, Type type) {
    try {
      return readValue(toJsonText(value), type);
    } catch (IOException e) {
      throw new IllegalArgumentException("cannot convert value to " + type, e);
    }
  }

  @SuppressWarnings({"unchecked", "TypeParameterUnusedInFormals"})
  private static <T> T readValue(String json, Type type) throws IOException {
    try {
      return (T) bind(new Parser(json).parseDocument(), type);
    } catch (RuntimeException e) {
      throw new IOException("cannot read JSON as " + type, e);
    }
  }

  /** The reflected {@code java.lang.reflect.Type} carried by a {@link TypeRef}. */
  private static Type typeOf(TypeRef<?> ref) {
    for (java.lang.reflect.Method method : ref.getClass().getMethods()) {
      if ("getType".equals(method.getName())
          && method.getParameterCount() == 0
          && Type.class.equals(method.getReturnType())) {
        try {
          return (Type) method.invoke(ref);
        } catch (ReflectiveOperationException e) {
          throw new IllegalArgumentException("cannot read the type of " + ref, e);
        }
      }
    }
    throw new IllegalArgumentException("no getType method on " + ref.getClass());
  }

  /** Binds a parsed JSON value onto the target type. */
  private static Object bind(Object value, Type type) {
    if (type instanceof ParameterizedType parameterized) {
      Class<?> raw = (Class<?>) parameterized.getRawType();
      Type[] arguments = parameterized.getActualTypeArguments();
      if (value instanceof List<?> items
          && (raw == List.class || List.class.isAssignableFrom(raw))) {
        List<Object> out = new ArrayList<>(items.size());
        for (Object item : items) {
          out.add(bind(item, arguments.length > 0 ? arguments[0] : Object.class));
        }
        return out;
      }
      if (value instanceof Map<?, ?> fields && Map.class.isAssignableFrom(raw)) {
        Map<String, Object> out = new LinkedHashMap<>();
        for (Map.Entry<?, ?> field : fields.entrySet()) {
          out.put(
              String.valueOf(field.getKey()),
              bind(field.getValue(), arguments.length > 1 ? arguments[1] : Object.class));
        }
        return out;
      }
      type = raw;
    }
    if (type instanceof Class<?> clazz) {
      return bindClass(value, clazz);
    }
    throw new IllegalArgumentException("unsupported target type: " + type);
  }

  private static Object bindClass(Object value, Class<?> target) {
    if (value == null) {
      return target.isPrimitive() ? defaultFor(target) : null;
    }
    if (target == Object.class) {
      return value;
    }
    if (target == String.class) {
      require(value instanceof String, "expected a string but got: " + value);
      return value;
    }
    if (target == boolean.class || target == Boolean.class) {
      require(value instanceof Boolean, "expected a boolean but got: " + value);
      return value;
    }
    if (target.isPrimitive() || Number.class.isAssignableFrom(target)) {
      require(value instanceof Number, "expected a number but got: " + value);
      Number number = (Number) value;
      if (target == int.class || target == Integer.class) {
        return number.intValue();
      }
      if (target == long.class || target == Long.class) {
        return number.longValue();
      }
      if (target == double.class || target == Double.class) {
        return number.doubleValue();
      }
      if (target == float.class || target == Float.class) {
        return number.floatValue();
      }
      if (target == short.class || target == Short.class) {
        return number.shortValue();
      }
      if (target == byte.class || target == Byte.class) {
        return number.byteValue();
      }
      return number;
    }
    if (target.isEnum() && value instanceof String name) {
      for (Object constant : target.getEnumConstants()) {
        if (constant.toString().equals(name)) {
          return constant;
        }
      }
      throw new IllegalArgumentException("unknown enum value " + name + " of " + target);
    }
    if (target == Instant.class) {
      require(value instanceof String text, "expected an instant but got: " + value);
      return Instant.parse((String) value);
    }
    if (target == List.class) {
      require(value instanceof List, "expected an array but got: " + value);
      return value;
    }
    if (target == Map.class) {
      require(value instanceof Map, "expected an object but got: " + value);
      return new LinkedHashMap<>((Map<?, ?>) value);
    }
    if (target.isRecord()) {
      return bindRecord(value, target);
    }
    if (target.isInterface() || Modifier.isAbstract(target.getModifiers())) {
      return bindUnion(value, target);
    }
    if (target.isInstance(value)) {
      return value;
    }
    throw new IllegalArgumentException("cannot bind " + value + " to " + target);
  }

  /** Binds a JSON object onto a record type, component by component. */
  private static Object bindRecord(Object value, Class<?> record) {
    Map<String, Object> fields = objectFields(value, record);
    RecordComponent[] components = record.getRecordComponents();
    Object[] arguments = new Object[components.length];
    for (int i = 0; i < components.length; i++) {
      Object field = fields.get(components[i].getName());
      if (field == null) {
        arguments[i] = defaultFor(components[i].getType());
      } else {
        arguments[i] = bind(field, components[i].getGenericType());
      }
    }
    try {
      Constructor<?> canonical =
          record.getDeclaredConstructor(
              Arrays.stream(components).map(RecordComponent::getType).toArray(Class<?>[]::new));
      canonical.setAccessible(true);
      return canonical.newInstance(arguments);
    } catch (ReflectiveOperationException e) {
      throw new IllegalArgumentException("cannot build a " + record.getSimpleName(), e);
    }
  }

  /**
   * Binds a JSON object onto a sealed interface or abstract type by choosing the permitted record
   * that matches the most fields; ties go to the record with fewer components.
   */
  private static Object bindUnion(Object value, Class<?> target) {
    Map<String, Object> fields = objectFields(value, target);
    Object best = null;
    int bestScore = -1;
    int bestSize = Integer.MAX_VALUE;
    RuntimeException failure =
        new IllegalArgumentException("no implementation of " + target.getSimpleName() + " fits");
    for (Class<?> candidate : permittedRecords(target)) {
      int score = 0;
      for (RecordComponent component : candidate.getRecordComponents()) {
        if (fields.get(component.getName()) != null) {
          score++;
        }
      }
      int size = candidate.getRecordComponents().length;
      if (score <= 0 || score < bestScore || (score == bestScore && size >= bestSize)) {
        continue;
      }
      try {
        best = bindRecord(value, candidate);
        bestScore = score;
        bestSize = size;
      } catch (RuntimeException e) {
        failure = e;
      }
    }
    if (best == null) {
      throw failure;
    }
    return best;
  }

  /** Every record permitted, directly or indirectly, by the given sealed type. */
  private static List<Class<?>> permittedRecords(Class<?> target) {
    List<Class<?>> found = new ArrayList<>();
    List<Class<?>> pending = new ArrayList<>();
    pending.add(target);
    while (!pending.isEmpty()) {
      Class<?> type = pending.remove(pending.size() - 1);
      Class<?>[] permitted = type.getPermittedSubclasses();
      if (permitted == null) {
        continue;
      }
      for (Class<?> subtype : permitted) {
        if (subtype.isRecord()) {
          found.add(subtype);
        } else {
          pending.add(subtype);
        }
      }
    }
    return found;
  }

  private static Map<String, Object> objectFields(Object value, Class<?> target) {
    require(
        value instanceof Map,
        "expected an object for " + target.getSimpleName() + " but got: " + value);
    Map<String, Object> fields = new HashMap<>();
    for (Map.Entry<?, ?> field : ((Map<?, ?>) value).entrySet()) {
      fields.put(String.valueOf(field.getKey()), field.getValue());
    }
    return fields;
  }

  private static Object defaultFor(Class<?> type) {
    if (!type.isPrimitive()) {
      return null;
    }
    if (type == boolean.class) {
      return false;
    }
    if (type == long.class) {
      return 0L;
    }
    if (type == double.class) {
      return 0D;
    }
    if (type == float.class) {
      return 0F;
    }
    if (type == short.class) {
      return (short) 0;
    }
    if (type == byte.class) {
      return (byte) 0;
    }
    if (type == char.class) {
      return (char) 0;
    }
    return 0;
  }

  private static void require(boolean condition, String message) {
    if (!condition) {
      throw new IllegalArgumentException(message);
    }
  }

  /** Serializes records, maps, collections, scalars and nulls. */
  private static void write(Object value, StringBuilder out) {
    if (value == null) {
      out.append("null");
    } else if (value instanceof String text) {
      out.append('"').append(escape(text)).append('"');
    } else if (value instanceof Number || value instanceof Boolean) {
      out.append(value);
    } else if (value instanceof Enum<?> constant) {
      out.append('"').append(escape(constant.name())).append('"');
    } else if (value instanceof Instant instant) {
      out.append('"').append(escape(instant.toString())).append('"');
    } else if (value instanceof Map<?, ?> fields) {
      out.append('{');
      boolean first = true;
      for (Map.Entry<?, ?> field : fields.entrySet()) {
        if (!first) {
          out.append(',');
        }
        first = false;
        out.append('"').append(escape(String.valueOf(field.getKey()))).append("\":");
        write(field.getValue(), out);
      }
      out.append('}');
    } else if (value instanceof Iterable<?> items) {
      out.append('[');
      boolean first = true;
      for (Object item : items) {
        if (!first) {
          out.append(',');
        }
        first = false;
        write(item, out);
      }
      out.append(']');
    } else if (value instanceof Record) {
      out.append('{');
      boolean first = true;
      Object type = recordType(value);
      if (type != null) {
        out.append("\"type\":");
        write(type, out);
        first = false;
      }
      RecordComponent[] components = value.getClass().getRecordComponents();
      try {
        for (RecordComponent component : components) {
          Object fieldValue = component.getAccessor().invoke(value);
          if (fieldValue == null) {
            continue;
          }
          if (!first) {
            out.append(',');
          }
          first = false;
          out.append('"').append(component.getName()).append("\":");
          write(fieldValue, out);
        }
      } catch (ReflectiveOperationException e) {
        throw new IllegalStateException("cannot serialize " + value.getClass().getSimpleName(), e);
      }
      out.append('}');
    } else {
      out.append('"').append(escape(String.valueOf(value))).append('"');
    }
  }

  /**
   * The discriminator a record exposes through a public no-argument {@code type()} method that is
   * not one of its components, or null when it has none.
   */
  private static Object recordType(Object value) {
    for (RecordComponent component : value.getClass().getRecordComponents()) {
      if (component.getName().equals("type")) {
        return null;
      }
    }
    try {
      Method method = value.getClass().getMethod("type");
      return method.getReturnType() == String.class ? method.invoke(value) : null;
    } catch (ReflectiveOperationException e) {
      return null;
    }
  }

  private static String escape(String text) {
    return text.replace("\\", "\\\\").replace("\"", "\\\"");
  }

  /** Minimal JSON reader producing maps, lists, strings, numbers, booleans and nulls. */
  private static final class Parser {

    private final String text;
    private int position;

    private Parser(String text) {
      this.text = text;
    }

    Object parseDocument() {
      skipWhitespace();
      Object value = value();
      skipWhitespace();
      if (position != text.length()) {
        throw new IllegalArgumentException("trailing content at " + position);
      }
      return value;
    }

    private Object value() {
      return switch (peek()) {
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
