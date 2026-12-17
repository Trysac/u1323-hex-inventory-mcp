package io.github.trysac.hex_inventory_mcp.domain.model;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Aggregate root of one stock-keeping unit. Enforces the invariants that stock never goes below
 * zero and that reserved units never exceed stock; every state change raises a domain event.
 */
public final class Inventory {

  private final Sku sku;
  private Quantity stock;
  private Quantity reserved;
  private final Map<String, Reservation> reservations = new LinkedHashMap<>();
  private final List<InventoryEvent> pendingEvents = new ArrayList<>();

  /**
   * Creates an item with the given stock and no reservations.
   *
   * @param sku the identifier of the item
   * @param stock the initial stock, zero or more
   * @throws NullPointerException when an argument is null
   */
  public Inventory(Sku sku, Quantity stock) {
    this.sku = Objects.requireNonNull(sku, "sku must not be null");
    this.stock = Objects.requireNonNull(stock, "stock must not be null");
    this.reserved = Quantity.of(0);
  }

  /**
   * Returns the identifier of the item.
   *
   * @return the SKU
   */
  public Sku sku() {
    return sku;
  }

  /**
   * Returns the current stock.
   *
   * @return the stock, zero or more
   */
  public Quantity stock() {
    return stock;
  }

  /**
   * Returns the currently reserved units.
   *
   * @return the reserved units, at most the stock
   */
  public Quantity reserved() {
    return reserved;
  }

  /**
   * Returns the units that can still be reserved.
   *
   * @return stock minus reserved units
   */
  public Quantity available() {
    return stock.minus(reserved);
  }

  /**
   * Returns a snapshot of the active reservations.
   *
   * @return the reservations, in creation order
   */
  public List<Reservation> reservations() {
    return List.copyOf(reservations.values());
  }

  /**
   * Sets a new stock level.
   *
   * @param newStock the new stock, never below the reserved units
   * @throws NullPointerException when {@code newStock} is null
   * @throws InsufficientStockException when the new stock would leave reservations uncovered
   */
  public void adjustStock(Quantity newStock) {
    Objects.requireNonNull(newStock, "newStock must not be null");
    if (newStock.value() < reserved.value()) {
      throw new InsufficientStockException("stock cannot drop below the reserved units");
    }
    this.stock = newStock;
  }

  /**
   * Reserves units under the given reservation identifier.
   *
   * @param reservationId the identifier of the new reservation
   * @param quantity the units to reserve
   * @throws NullPointerException when an argument is null
   * @throws IllegalArgumentException when the reservation identifier is invalid or already used
   * @throws InsufficientStockException when the reservation would exceed the available units
   */
  public void reserve(String reservationId, Quantity quantity) {
    Objects.requireNonNull(quantity, "quantity must not be null");
    Reservation reservation = new Reservation(reservationId, sku, quantity);
    if (reservations.containsKey(reservation.id())) {
      throw new IllegalArgumentException("reservation id already exists");
    }
    long newReserved = (long) reserved.value() + quantity.value();
    if (newReserved > stock.value()) {
      throw new InsufficientStockException(
          "cannot reserve "
              + quantity.value()
              + " units: only "
              + available().value()
              + " available");
    }
    reservations.put(reservation.id(), reservation);
    reserved = Quantity.of((int) newReserved);
    pendingEvents.add(new StockReserved(sku, quantity));
  }

  /**
   * Releases an existing reservation.
   *
   * @param reservationId the identifier of the reservation to release
   * @throws NullPointerException when {@code reservationId} is null
   * @throws IllegalArgumentException when the identifier is invalid or unknown
   */
  public void release(String reservationId) {
    Objects.requireNonNull(reservationId, "reservationId must not be null");
    Reservation removed = reservations.remove(reservationId.strip());
    if (removed == null) {
      throw new IllegalArgumentException("unknown reservation id");
    }
    reserved = reserved.minus(removed.quantity());
    pendingEvents.add(new StockReleased(sku, removed.quantity()));
  }

  /**
   * Returns and clears the events raised since the last call.
   *
   * @return the pending domain events
   */
  public List<InventoryEvent> drainEvents() {
    List<InventoryEvent> events = List.copyOf(pendingEvents);
    pendingEvents.clear();
    return events;
  }
}
