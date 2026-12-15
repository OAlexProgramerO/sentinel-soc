package io.sentinel.soc.asset.api;

import io.sentinel.soc.asset.domain.AssetType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;

public final class AssetRequests {

  private AssetRequests() {}

  public record Register(
      @NotBlank @CodePointLength(max = 128) @Pattern(regexp = "^[^\\p{Cc}]*$") String name,
      @NotNull AssetType assetType,
      @CodePointLength(max = 1000) @Pattern(regexp = "^[^\\p{Cc}]*$") String description) {}

  public record Update(
      @NotBlank @CodePointLength(max = 128) @Pattern(regexp = "^[^\\p{Cc}]*$") String name,
      @NotNull AssetType assetType,
      @CodePointLength(max = 1000) @Pattern(regexp = "^[^\\p{Cc}]*$") String description) {}
}
