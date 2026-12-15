package io.sentinel.soc.asset.domain;

import java.time.Instant;
import java.util.UUID;

public record Asset(
    UUID id,
    String name,
    AssetType type,
    String description,
    AssetStatus status,
    Instant createdAt,
    Instant updatedAt) {

  public Asset {
    if (id == null || type == null || status == null || createdAt == null || updatedAt == null) {
      throw new IllegalArgumentException(
          "Asset identity, type, status, and timestamps are required.");
    }
    if (name == null
        || name.isBlank()
        || name.codePointCount(0, name.length()) > 128
        || hasControlCharacters(name)) {
      throw new IllegalArgumentException("Asset name is invalid.");
    }
    name = name.strip();
    if (description != null) {
      description = description.strip();
      if (description.codePointCount(0, description.length()) > 1000
          || hasControlCharacters(description)) {
        throw new IllegalArgumentException("Asset description is invalid.");
      }
    }
  }

  private static boolean hasControlCharacters(String value) {
    return value.chars().anyMatch(Character::isISOControl);
  }
}
