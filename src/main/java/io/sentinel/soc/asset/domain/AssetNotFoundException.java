package io.sentinel.soc.asset.domain;

import java.util.UUID;

public final class AssetNotFoundException extends RuntimeException {

  public AssetNotFoundException(UUID assetId) {
    super("Asset was not found.");
  }
}
