package io.sentinel.soc.audit.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.verify;

import io.sentinel.soc.audit.application.port.AssetAuditRepository;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class AssetAuditServiceTest {

  @Mock private AssetAuditRepository assetAuditRepository;

  @InjectMocks private AssetAuditService assetAuditService;

  @Test
  void returnsHistoryAndCountFromTheSameQueryFilter() {
    UUID assetId = UUID.randomUUID();
    AssetAuditHistoryFilter filter =
        AssetAuditHistoryFilter.fromParameters(
            "ASSET_UPDATED", "2026-12-11T00:00:00Z", "2026-12-11T23:59:59Z");
    AssetAuditEntry entry =
        new AssetAuditEntry(
            UUID.randomUUID(),
            assetId,
            AssetAuditAction.ASSET_UPDATED,
            Instant.parse("2026-12-11T12:00:00Z"));
    given(assetAuditRepository.findPageByAssetId(assetId, 25, 50, filter))
        .willReturn(List.of(entry));
    given(assetAuditRepository.countByAssetId(assetId, filter)).willReturn(76L);

    AssetAuditOperations.AssetAuditPage page =
        assetAuditService.getAssetHistory(assetId, 2, 25, filter);

    assertThat(page.items()).containsExactly(entry);
    assertThat(page.page()).isEqualTo(2);
    assertThat(page.totalElements()).isEqualTo(76);
    assertThat(page.hasNext()).isTrue();
    verify(assetAuditRepository).findPageByAssetId(assetId, 25, 50, filter);
    verify(assetAuditRepository).countByAssetId(assetId, filter);
  }

  @Test
  void returnsOnlyTheRequestedAssetAuditEvent() {
    UUID eventId = UUID.randomUUID();
    AssetAuditEntry entry =
        new AssetAuditEntry(
            eventId,
            UUID.randomUUID(),
            AssetAuditAction.ASSET_REGISTERED,
            Instant.parse("2026-12-11T12:00:00Z"));
    given(assetAuditRepository.findById(eventId)).willReturn(Optional.of(entry));

    assertThat(assetAuditService.getAssetEvent(eventId)).isEqualTo(entry);
  }
}
