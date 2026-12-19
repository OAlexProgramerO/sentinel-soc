package io.sentinel.soc.asset.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

import io.sentinel.soc.asset.domain.Asset;
import io.sentinel.soc.asset.domain.AssetAuditAction;
import io.sentinel.soc.asset.domain.AssetAuditEntry;
import io.sentinel.soc.asset.domain.AssetNotFoundException;
import io.sentinel.soc.asset.domain.AssetPageRequestException;
import io.sentinel.soc.asset.domain.AssetStateConflictException;
import io.sentinel.soc.asset.domain.AssetStatus;
import io.sentinel.soc.asset.domain.AssetType;
import io.sentinel.soc.asset.domain.AuditEventNotFoundException;
import io.sentinel.soc.asset.infrastructure.AssetRepository;
import io.sentinel.soc.asset.infrastructure.AuditEntryRepository;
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
class AssetServiceTest {

  @Mock private AssetRepository assetRepository;

  @Mock private AuditEntryRepository auditEntryRepository;

  @InjectMocks private AssetService assetService;

  @Test
  void registersAnActiveAssetAndWritesAnAuditAction() {
    UUID actorId = UUID.randomUUID();

    Asset asset = assetService.register("Synthetic server", AssetType.SERVER, null, actorId);

    assertThat(asset.status()).isEqualTo(AssetStatus.ACTIVE);
    verify(assetRepository).insert(asset);
    verify(auditEntryRepository)
        .append(
            eq(actorId), eq(AssetAuditAction.ASSET_REGISTERED), eq(asset.id()), any(Instant.class));
  }

  @Test
  void returnsBoundedPageAndIndicatesMoreResults() {
    List<Asset> results = List.of(asset(AssetStatus.ACTIVE), asset(AssetStatus.ACTIVE));
    given(assetRepository.findPage(2, 4, AssetInventoryFilter.empty())).willReturn(results);
    given(assetRepository.count(AssetInventoryFilter.empty())).willReturn(7L);

    AssetService.AssetPage page = assetService.list(2, 2);

    assertThat(page.items()).hasSize(2);
    assertThat(page.hasNext()).isTrue();
    assertThat(page.page()).isEqualTo(2);
    assertThat(page.size()).isEqualTo(2);
    assertThat(page.totalElements()).isEqualTo(7);
  }

  @Test
  void appliesTheSameFiltersToThePageAndItsExactTotal() {
    AssetInventoryFilter filter = AssetInventoryFilter.fromParameters("SERVER", "ACTIVE", "lab");
    List<Asset> matching = List.of(asset(AssetStatus.ACTIVE));
    given(assetRepository.findPage(2, 0, filter)).willReturn(matching);
    given(assetRepository.count(filter)).willReturn(1L);

    AssetService.AssetPage page = assetService.list(0, 2, filter);

    assertThat(page.items()).isEqualTo(matching);
    assertThat(page.totalElements()).isEqualTo(1);
    assertThat(page.hasNext()).isFalse();
    verify(assetRepository).findPage(2, 0, filter);
    verify(assetRepository).count(filter);
  }

  @Test
  void returnsBoundedAssetAuditHistoryAndExactTotal() {
    UUID assetId = UUID.randomUUID();
    Asset existingAsset = asset(AssetStatus.ACTIVE);
    Instant occurredAt = Instant.parse("2026-12-11T12:00:00Z");
    List<AssetAuditEntry> entries =
        List.of(
            new AssetAuditEntry(
                UUID.randomUUID(), assetId, AssetAuditAction.ASSET_REGISTERED, occurredAt));
    given(assetRepository.findById(assetId)).willReturn(Optional.of(existingAsset));
    given(auditEntryRepository.findPageByAssetId(assetId, 2, 4, AssetAuditHistoryFilter.empty()))
        .willReturn(entries);
    given(auditEntryRepository.countByAssetId(assetId, AssetAuditHistoryFilter.empty()))
        .willReturn(7L);

    AssetService.AssetAuditPage page = assetService.getAuditHistory(assetId, 2, 2);

    assertThat(page.items()).containsExactlyElementsOf(entries);
    assertThat(page.page()).isEqualTo(2);
    assertThat(page.size()).isEqualTo(2);
    assertThat(page.totalElements()).isEqualTo(7);
    assertThat(page.hasNext()).isTrue();
    verify(assetRepository).findById(assetId);
    verify(auditEntryRepository).findPageByAssetId(assetId, 2, 4, AssetAuditHistoryFilter.empty());
    verify(auditEntryRepository).countByAssetId(assetId, AssetAuditHistoryFilter.empty());
  }

  @Test
  void appliesTheSameAuditHistoryFiltersToThePageAndExactTotal() {
    UUID assetId = UUID.randomUUID();
    AssetAuditHistoryFilter filter =
        AssetAuditHistoryFilter.fromParameters(
            "ASSET_UPDATED", "2026-12-11T00:00:00Z", "2026-12-11T23:59:59Z");
    Asset existingAsset = asset(AssetStatus.ACTIVE);
    Instant occurredAt = Instant.parse("2026-12-11T12:00:00Z");
    List<AssetAuditEntry> entries =
        List.of(
            new AssetAuditEntry(
                UUID.randomUUID(), assetId, AssetAuditAction.ASSET_UPDATED, occurredAt));
    given(assetRepository.findById(assetId)).willReturn(Optional.of(existingAsset));
    given(auditEntryRepository.findPageByAssetId(assetId, 2, 0, filter)).willReturn(entries);
    given(auditEntryRepository.countByAssetId(assetId, filter)).willReturn(1L);

    AssetService.AssetAuditPage page = assetService.getAuditHistory(assetId, 0, 2, filter);

    assertThat(page.items()).containsExactlyElementsOf(entries);
    assertThat(page.totalElements()).isEqualTo(1);
    assertThat(page.hasNext()).isFalse();
    verify(auditEntryRepository).findPageByAssetId(assetId, 2, 0, filter);
    verify(auditEntryRepository).countByAssetId(assetId, filter);
  }

  @Test
  void rejectsAuditHistoryForMissingAssetBeforeQueryingAuditEntries() {
    UUID assetId = UUID.randomUUID();
    given(assetRepository.findById(assetId)).willReturn(Optional.empty());

    assertThatThrownBy(() -> assetService.getAuditHistory(assetId, 0, 25))
        .isInstanceOf(AssetNotFoundException.class);

    verifyNoInteractions(auditEntryRepository);
  }

  @Test
  void returnsAnAssetAuditEventById() {
    UUID eventId = UUID.randomUUID();
    AssetAuditEntry entry =
        new AssetAuditEntry(
            eventId,
            UUID.randomUUID(),
            AssetAuditAction.ASSET_UPDATED,
            Instant.parse("2026-12-11T12:00:00Z"));
    given(auditEntryRepository.findById(eventId)).willReturn(Optional.of(entry));

    assertThat(assetService.getAuditEvent(eventId)).isEqualTo(entry);
    verify(auditEntryRepository).findById(eventId);
  }

  @Test
  void reportsAnUnknownAssetAuditEventId() {
    UUID eventId = UUID.randomUUID();
    given(auditEntryRepository.findById(eventId)).willReturn(Optional.empty());

    assertThatThrownBy(() -> assetService.getAuditEvent(eventId))
        .isInstanceOf(AuditEventNotFoundException.class);
    verify(auditEntryRepository).findById(eventId);
  }

  @Test
  void rejectsAuditHistoryPaginationOutsideTheInventoryBounds() {
    UUID assetId = UUID.randomUUID();

    assertThatThrownBy(() -> assetService.getAuditHistory(assetId, -1, 25))
        .isInstanceOf(AssetPageRequestException.class);
    assertThatThrownBy(() -> assetService.getAuditHistory(assetId, 1001, 25))
        .isInstanceOf(AssetPageRequestException.class);
    assertThatThrownBy(() -> assetService.getAuditHistory(assetId, 0, 0))
        .isInstanceOf(AssetPageRequestException.class);
    assertThatThrownBy(() -> assetService.getAuditHistory(assetId, 0, 101))
        .isInstanceOf(AssetPageRequestException.class);

    verifyNoInteractions(assetRepository, auditEntryRepository);
  }

  @Test
  void rejectsOutOfRangePagination() {
    assertThatThrownBy(() -> assetService.list(1001, 10))
        .isInstanceOf(AssetPageRequestException.class);
    assertThatThrownBy(() -> assetService.list(-1, 10))
        .isInstanceOf(AssetPageRequestException.class);
    assertThatThrownBy(() -> assetService.list(0, 0)).isInstanceOf(AssetPageRequestException.class);
    assertThatThrownBy(() -> assetService.list(0, 101))
        .isInstanceOf(AssetPageRequestException.class);
  }

  @Test
  void doesNotWriteAuditForAnInactiveAssetUpdate() {
    UUID assetId = UUID.randomUUID();
    given(assetRepository.findById(assetId)).willReturn(Optional.of(asset(AssetStatus.INACTIVE)));

    assertThatThrownBy(() ->
            assetService.update(assetId, "Updated", AssetType.SERVER, null, UUID.randomUUID()))
        .isInstanceOf(AssetStateConflictException.class);
  }

  @Test
  void reportsAnUpdateConflictWhenTheConditionalWriteLosesARace() {
    UUID assetId = UUID.randomUUID();
    Asset activeAsset = asset(AssetStatus.ACTIVE);
    given(assetRepository.findById(assetId)).willReturn(Optional.of(activeAsset));
    given(
            assetRepository.updateActive(
                eq(assetId), eq("Updated"), eq(AssetType.SERVER), eq(null), any(Instant.class)))
        .willReturn(0);

    assertThatThrownBy(() ->
            assetService.update(assetId, "Updated", AssetType.SERVER, null, UUID.randomUUID()))
        .isInstanceOf(AssetStateConflictException.class);

    verifyNoInteractions(auditEntryRepository);
  }

  @Test
  void reportsADeactivationConflictWhenTheConditionalWriteLosesARace() {
    UUID assetId = UUID.randomUUID();
    Asset activeAsset = asset(AssetStatus.ACTIVE);
    given(assetRepository.findById(assetId)).willReturn(Optional.of(activeAsset));
    given(assetRepository.deactivateActive(eq(assetId), any(Instant.class))).willReturn(0);

    assertThatThrownBy(() -> assetService.deactivate(assetId, UUID.randomUUID()))
        .isInstanceOf(AssetStateConflictException.class);

    verifyNoInteractions(auditEntryRepository);
  }

  @Test
  void doesNotWriteAuditForRepeatedDeactivation() {
    UUID assetId = UUID.randomUUID();
    UUID actorId = UUID.randomUUID();
    given(assetRepository.findById(assetId)).willReturn(Optional.of(asset(AssetStatus.INACTIVE)));

    assertThatThrownBy(() -> assetService.deactivate(assetId, actorId))
        .isInstanceOf(AssetStateConflictException.class);

    verifyNoInteractions(auditEntryRepository);
  }

  @Test
  void returnsNotFoundForMissingAsset() {
    UUID assetId = UUID.randomUUID();
    given(assetRepository.findById(assetId)).willReturn(Optional.empty());

    assertThatThrownBy(() -> assetService.get(assetId)).isInstanceOf(AssetNotFoundException.class);
  }

  private static Asset asset(AssetStatus status) {
    Instant now = Instant.parse("2026-12-08T17:00:00Z");
    return new Asset(
        UUID.randomUUID(), "Synthetic server", AssetType.SERVER, null, status, now, now);
  }
}
