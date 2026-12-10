package io.sentinel.soc.asset.application;

import io.sentinel.soc.asset.domain.AssetType;

public record AssetInventoryFilter(AssetType assetType) {

  private static final AssetInventoryFilter EMPTY = new AssetInventoryFilter(null);

  public static AssetInventoryFilter empty() {
    return EMPTY;
  }

  public static AssetInventoryFilter fromParameters(String assetType) {
    if (assetType == null) {
      return empty();
    }
    try {
      return new AssetInventoryFilter(AssetType.valueOf(assetType));
    } catch (IllegalArgumentException exception) {
      throw new AssetInventoryFilterException();
    }
  }
}
