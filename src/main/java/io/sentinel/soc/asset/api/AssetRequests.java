package io.sentinel.soc.asset.api;

import io.sentinel.soc.asset.domain.AssetType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public final class AssetRequests {

  private AssetRequests() {}

  public record Register(
      @NotBlank @Size(max = 128) @Pattern(regexp = "^[^\\p{Cc}]*$") String name,
      @NotNull AssetType assetType,
      @Size(max = 1000) @Pattern(regexp = "^[^\\p{Cc}]*$") String description) {}

  public record Update(
      @NotBlank @Size(max = 128) @Pattern(regexp = "^[^\\p{Cc}]*$") String name,
      @NotNull AssetType assetType,
      @Size(max = 1000) @Pattern(regexp = "^[^\\p{Cc}]*$") String description) {}
}
