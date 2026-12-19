package io.sentinel.soc.asset.application;

import io.sentinel.soc.asset.domain.AssetAuditAction;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.format.DateTimeParseException;

public record AssetAuditHistoryFilter(AssetAuditAction eventType, Instant from, Instant to) {

  private static final AssetAuditHistoryFilter EMPTY =
      new AssetAuditHistoryFilter(null, null, null);

  public AssetAuditHistoryFilter {
    if (from != null && to != null && from.isAfter(to)) {
      throw new AssetAuditHistoryFilterException("from", "Must not be later than 'to'.");
    }
  }

  public static AssetAuditHistoryFilter empty() {
    return EMPTY;
  }

  public static AssetAuditHistoryFilter fromParameters(String eventType, String from, String to) {
    return new AssetAuditHistoryFilter(
        parseEventType(eventType), parseInstant(from, "from"), parseInstant(to, "to"));
  }

  private static AssetAuditAction parseEventType(String eventType) {
    if (eventType == null) {
      return null;
    }
    try {
      return AssetAuditAction.valueOf(eventType);
    } catch (IllegalArgumentException exception) {
      throw new AssetAuditHistoryFilterException("eventType", "Unsupported audit action.");
    }
  }

  private static Instant parseInstant(String value, String field) {
    if (value == null) {
      return null;
    }
    try {
      return OffsetDateTime.parse(value).toInstant();
    } catch (DateTimeParseException exception) {
      throw new AssetAuditHistoryFilterException(
          field, "Must be an ISO-8601 date-time with an explicit UTC offset.");
    }
  }
}
