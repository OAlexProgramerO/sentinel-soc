package io.sentinel.soc.audit.application.port;

import io.sentinel.soc.audit.application.AssetAuditAction;
import io.sentinel.soc.audit.application.AssetAuditEntry;
import io.sentinel.soc.audit.application.AssetAuditHistoryFilter;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface AssetAuditRepository {

  Optional<AssetAuditEntry> findById(UUID eventId);

  void append(UUID actorId, AssetAuditAction action, UUID assetId, Instant occurredAt);

  List<AssetAuditEntry> findPageByAssetId(
      UUID assetId, int limit, long offset, AssetAuditHistoryFilter filter);

  long countByAssetId(UUID assetId, AssetAuditHistoryFilter filter);
}
