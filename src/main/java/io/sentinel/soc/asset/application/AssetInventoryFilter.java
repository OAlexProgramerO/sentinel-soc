package io.sentinel.soc.asset.application;

import io.sentinel.soc.asset.domain.AssetStatus;
import io.sentinel.soc.asset.domain.AssetType;

public record AssetInventoryFilter(AssetType assetType, AssetStatus status) {

  private static final AssetInventoryFilter EMPTY = new AssetInventoryFilter(null, null);

  public static AssetInventoryFilter empty() {
    return EMPTY;
  }

  public static AssetInventoryFilter fromParameters(String assetType) {
    return fromParameters(assetType, null);
  }

  public static AssetInventoryFilter fromParameters(String assetType, String status) {
    return new AssetInventoryFilter(parseType(assetType), parseStatus(status));
  }

  private static AssetType parseType(String assetType) {
    if (assetType == null) {
      return null;
    }
    try {
      return AssetType.valueOf(assetType);
    } catch (IllegalArgumentException exception) {
      throw new AssetInventoryFilterException();
    }
  }

  private static AssetStatus parseStatus(String status) {
    if (status == null) {
      return null;
    }
    try {
      return AssetStatus.valueOf(status);
    } catch (IllegalArgumentException exception) {
      throw new AssetInventoryFilterException();
    }
  }
}
