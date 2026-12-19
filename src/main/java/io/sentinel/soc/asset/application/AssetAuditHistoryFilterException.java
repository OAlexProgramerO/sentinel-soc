package io.sentinel.soc.asset.application;

public class AssetAuditHistoryFilterException extends RuntimeException {
  private static final long serialVersionUID = 1L;

  private final String field;

  public AssetAuditHistoryFilterException(String field, String message) {
    super(message);
    this.field = field;
  }

  public String field() {
    return field;
  }
}
