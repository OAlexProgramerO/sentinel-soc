package io.sentinel.soc.asset.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import io.sentinel.soc.asset.domain.AssetType;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.NullSource;

class AssetInventoryFilterTest {

  @ParameterizedTest
  @EnumSource(AssetType.class)
  void acceptsEverySupportedAssetType(AssetType assetType) {
    assertThat(AssetInventoryFilter.fromParameters(assetType.name()).assetType())
        .isEqualTo(assetType);
  }

  @ParameterizedTest
  @NullSource
  void omittingTheTypeFilterPreservesTheUnfilteredInventory(String assetType) {
    assertThat(AssetInventoryFilter.fromParameters(assetType))
        .isEqualTo(AssetInventoryFilter.empty());
  }

  @ParameterizedTest
  @org.junit.jupiter.params.provider.ValueSource(strings = {"", "server", "OTHER"})
  void rejectsEmptyUnsupportedAndCaseVariantValues(String assetType) {
    assertThatThrownBy(() -> AssetInventoryFilter.fromParameters(assetType))
        .isInstanceOf(AssetInventoryFilterException.class);
  }
}
