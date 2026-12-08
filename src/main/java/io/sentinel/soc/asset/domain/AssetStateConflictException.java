package io.sentinel.soc.asset.domain;

public final class AssetStateConflictException extends RuntimeException {

  public AssetStateConflictException() {
    super("Asset is inactive and cannot be changed.");
  }
}
