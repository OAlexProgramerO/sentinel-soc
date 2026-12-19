package io.sentinel.soc.asset.application;

import io.sentinel.soc.asset.domain.AssetStatus;
import io.sentinel.soc.asset.domain.AssetType;

public record AssetInventoryFilter(AssetType assetType, AssetStatus status, String search) {

  public static final int MAX_SEARCH_LENGTH = 128;

  private static final AssetInventoryFilter EMPTY = new AssetInventoryFilter(null, null, null);

  public AssetInventoryFilter {
    if (search != null && search.codePointCount(0, search.length()) > MAX_SEARCH_LENGTH) {
      throw new AssetInventoryFilterException("search", "Must not exceed 128 Unicode code points.");
    }
    if (search != null) {
      search = search.strip();
      if (search.isEmpty()) {
        search = null;
      }
    }
  }

  public static AssetInventoryFilter empty() {
    return EMPTY;
  }

  public static AssetInventoryFilter fromParameters(String assetType) {
    return fromParameters(assetType, null);
  }

  public static AssetInventoryFilter fromParameters(String assetType, String status) {
    return fromParameters(assetType, status, null);
  }

  public static AssetInventoryFilter fromParameters(
      String assetType, String status, String search) {
    return new AssetInventoryFilter(parseType(assetType), parseStatus(status), search);
  }

  private static AssetType parseType(String assetType) {
    if (assetType == null) {
      return null;
    }
    try {
      return AssetType.valueOf(assetType);
    } catch (IllegalArgumentException exception) {
      throw new AssetInventoryFilterException("assetType", "Unsupported asset type.");
    }
  }

  private static AssetStatus parseStatus(String status) {
    if (status == null) {
      return null;
    }
    try {
      return AssetStatus.valueOf(status);
    } catch (IllegalArgumentException exception) {
      throw new AssetInventoryFilterException("status", "Unsupported lifecycle status.");
    }
  }
}
