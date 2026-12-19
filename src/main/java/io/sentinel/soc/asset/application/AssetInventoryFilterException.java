package io.sentinel.soc.asset.application;

public class AssetInventoryFilterException extends RuntimeException {
  private static final long serialVersionUID = 1L;

  private final String field;

  public AssetInventoryFilterException(String field, String message) {
    super(message);
    this.field = field;
  }

  public String field() {
    return field;
  }
}
