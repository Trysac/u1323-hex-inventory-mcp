package io.github.trysac.hex_inventory_mcp.domain.model;

/**
 * Raised when an operation would break the stock invariants of the {@link Inventory} aggregate:
 * stock below zero or reservations above stock.
 */
public class InsufficientStockException extends RuntimeException {

  /** Stable machine-readable code of this error. */
  public static final String CODE = "INSUFFICIENT_STOCK";

  private static final long serialVersionUID = 1L;

  /**
   * Creates the exception.
   *
   * @param message a message without secrets and without raw input
   */
  public InsufficientStockException(String message) {
    super(message);
  }

  /**
   * Returns the machine-readable code.
   *
   * @return the constant {@link #CODE}
   */
  public String getCode() {
    return CODE;
  }
}
