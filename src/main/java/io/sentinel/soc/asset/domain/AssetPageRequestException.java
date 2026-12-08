package io.sentinel.soc.asset.domain;

public final class AssetPageRequestException extends RuntimeException {

  public AssetPageRequestException() {
    super("Page or page size is outside the supported range.");
  }
}
