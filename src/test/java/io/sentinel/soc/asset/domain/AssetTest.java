package io.sentinel.soc.asset.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class AssetTest {

  private final Instant timestamp = Instant.parse("2026-12-08T17:00:00Z");

  @Test
  void normalizesNameAndOptionalDescription() {
    Asset asset =
        new Asset(
            UUID.randomUUID(),
            "  synthetic server  ",
            AssetType.SERVER,
            "  test environment  ",
            AssetStatus.ACTIVE,
            timestamp,
            timestamp);

    assertThat(asset.name()).isEqualTo("synthetic server");
    assertThat(asset.description()).isEqualTo("test environment");
  }

  @Test
  void rejectsInvalidNameAndDescription() {
    assertThatIllegalArgumentException()
        .isThrownBy(() ->
            new Asset(
                UUID.randomUUID(),
                " ",
                AssetType.SERVER,
                null,
                AssetStatus.ACTIVE,
                timestamp,
                timestamp));
    assertThatIllegalArgumentException()
        .isThrownBy(() ->
            new Asset(
                UUID.randomUUID(),
                "valid",
                AssetType.SERVER,
                "x".repeat(1001),
                AssetStatus.ACTIVE,
                timestamp,
                timestamp));
  }

  @Test
  void acceptsNameAndDescriptionAtTheirUnicodeCodePointLimits() {
    Asset asset =
        new Asset(
            UUID.randomUUID(),
            "😀".repeat(128),
            AssetType.SERVER,
            "🛰".repeat(1000),
            AssetStatus.ACTIVE,
            timestamp,
            timestamp);

    assertThat(asset.name().codePointCount(0, asset.name().length())).isEqualTo(128);
    assertThat(asset.description().codePointCount(0, asset.description().length())).isEqualTo(1000);
  }

  @Test
  void rejectsNameAndDescriptionAboveTheirUnicodeCodePointLimits() {
    assertThatIllegalArgumentException()
        .isThrownBy(() ->
            new Asset(
                UUID.randomUUID(),
                "😀".repeat(129),
                AssetType.SERVER,
                null,
                AssetStatus.ACTIVE,
                timestamp,
                timestamp));
    assertThatIllegalArgumentException()
        .isThrownBy(() ->
            new Asset(
                UUID.randomUUID(),
                "valid",
                AssetType.SERVER,
                "🛰".repeat(1001),
                AssetStatus.ACTIVE,
                timestamp,
                timestamp));
  }
}
