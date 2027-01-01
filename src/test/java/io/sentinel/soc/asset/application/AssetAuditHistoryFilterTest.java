package io.sentinel.soc.asset.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import io.sentinel.soc.audit.application.AssetAuditAction;
import io.sentinel.soc.audit.application.AssetAuditHistoryFilter;
import io.sentinel.soc.audit.application.AssetAuditHistoryFilterException;
import java.time.Instant;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;

class AssetAuditHistoryFilterTest {

  @ParameterizedTest
  @EnumSource(AssetAuditAction.class)
  void acceptsEverySupportedEventType(AssetAuditAction action) {
    assertThat(AssetAuditHistoryFilter.fromParameters(action.name(), null, null).eventType())
        .isEqualTo(action);
  }

  @ParameterizedTest
  @NullSource
  void omittingEveryFilterPreservesUnfilteredHistory(String eventType) {
    assertThat(AssetAuditHistoryFilter.fromParameters(eventType, null, null))
        .isEqualTo(AssetAuditHistoryFilter.empty());
  }

  @ParameterizedTest
  @ValueSource(strings = {"", "asset_registered", "ASSET_CREATED", "UNKNOWN"})
  void rejectsEmptyUnsupportedAndCaseVariantEventTypes(String eventType) {
    assertThatThrownBy(() -> AssetAuditHistoryFilter.fromParameters(eventType, null, null))
        .isInstanceOf(AssetAuditHistoryFilterException.class);
  }

  @Test
  void parsesOffsetDateTimesAsUtcInstants() {
    AssetAuditHistoryFilter filter =
        AssetAuditHistoryFilter.fromParameters(
            null, "2026-12-12T12:00:00-05:00", "2026-12-12T18:00:00Z");

    assertThat(filter.from()).isEqualTo(Instant.parse("2026-12-12T17:00:00Z"));
    assertThat(filter.to()).isEqualTo(Instant.parse("2026-12-12T18:00:00Z"));
  }

  @ParameterizedTest
  @ValueSource(strings = {"", "2026-12-12", "not-a-date", "2026-12-12T12:00:00"})
  void rejectsDateTimesWithoutAValidExplicitOffset(String value) {
    assertThatThrownBy(() -> AssetAuditHistoryFilter.fromParameters(null, value, null))
        .isInstanceOf(AssetAuditHistoryFilterException.class);
  }

  @Test
  void rejectsReversedDateRangesAndAcceptsEqualBounds() {
    assertThatThrownBy(() ->
            AssetAuditHistoryFilter.fromParameters(
                null, "2026-12-12T18:00:00Z", "2026-12-12T17:00:00Z"))
        .isInstanceOf(AssetAuditHistoryFilterException.class);

    assertThat(
            AssetAuditHistoryFilter.fromParameters(
                    null, "2026-12-12T18:00:00Z", "2026-12-12T18:00:00Z")
                .from())
        .isEqualTo(Instant.parse("2026-12-12T18:00:00Z"));
  }
}
