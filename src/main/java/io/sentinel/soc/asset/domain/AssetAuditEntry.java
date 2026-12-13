package io.sentinel.soc.asset.domain;

import java.time.Instant;
import java.util.UUID;

public record AssetAuditEntry(UUID id, UUID assetId, AssetAuditAction action, Instant occurredAt) {}
