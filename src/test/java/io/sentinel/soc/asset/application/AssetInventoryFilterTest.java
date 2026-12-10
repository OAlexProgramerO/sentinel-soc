package io.sentinel.soc.asset.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import io.sentinel.soc.asset.domain.AssetStatus;
import io.sentinel.soc.asset.domain.AssetType;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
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
  @EnumSource(AssetStatus.class)
  void acceptsEverySupportedLifecycleStatus(AssetStatus status) {
    assertThat(AssetInventoryFilter.fromParameters(null, status.name()).status()).isEqualTo(status);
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

  @ParameterizedTest
  @org.junit.jupiter.params.provider.ValueSource(strings = {"", "active", "DELETED"})
  void rejectsEmptyUnsupportedAndCaseVariantStatuses(String status) {
    assertThatThrownBy(() -> AssetInventoryFilter.fromParameters(null, status))
        .isInstanceOf(AssetInventoryFilterException.class);
  }

  @Test
  void trimsSearchBeforeCaseInsensitiveMatching() {
    assertThat(AssetInventoryFilter.fromParameters(null, null, "  Lab Server  ").search())
        .isEqualTo("Lab Server");
  }

  @ParameterizedTest
  @CsvSource(value = {"''", "'   '", "'\t'"})
  void treatsEmptyAndWhitespaceOnlySearchAsOmitted(String search) {
    assertThat(AssetInventoryFilter.fromParameters(null, null, search).search()).isNull();
  }

  @Test
  void acceptsTheMaximumSearchLengthAndRejectsLongerTerms() {
    String maximum = "x".repeat(AssetInventoryFilter.MAX_SEARCH_LENGTH);
    assertThat(AssetInventoryFilter.fromParameters(null, null, maximum).search())
        .isEqualTo(maximum);
    String maximumUnicode = "😀".repeat(AssetInventoryFilter.MAX_SEARCH_LENGTH);
    assertThat(AssetInventoryFilter.fromParameters(null, null, maximumUnicode).search())
        .isEqualTo(maximumUnicode);

    assertThatThrownBy(() -> AssetInventoryFilter.fromParameters(null, null, maximum + "x"))
        .isInstanceOf(AssetInventoryFilterException.class);
    assertThatThrownBy(() -> AssetInventoryFilter.fromParameters(null, null, maximumUnicode + "😀"))
        .isInstanceOf(AssetInventoryFilterException.class);
  }

  @Test
  void retainsSqlLikeSearchTextAsOrdinaryInput() {
    String search = "x%' OR 1=1 --";
    assertThat(AssetInventoryFilter.fromParameters(null, null, search).search()).isEqualTo(search);
  }
}
