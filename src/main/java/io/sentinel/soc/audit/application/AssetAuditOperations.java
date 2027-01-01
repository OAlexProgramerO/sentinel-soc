package io.sentinel.soc.audit.application;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public interface AssetAuditOperations {

  void appendAssetEvent(UUID actorId, AssetAuditAction action, UUID assetId, Instant occurredAt);

  AssetAuditPage getAssetHistory(UUID assetId, int page, int size, AssetAuditHistoryFilter filter);

  AssetAuditEntry getAssetEvent(UUID eventId);

  record AssetAuditPage(
      List<AssetAuditEntry> items, int page, int size, long totalElements, boolean hasNext) {
    public AssetAuditPage {
      items = List.copyOf(items);
    }
  }
}
