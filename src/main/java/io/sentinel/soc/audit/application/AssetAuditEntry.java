package io.sentinel.soc.audit.application;

import java.time.Instant;
import java.util.UUID;

public record AssetAuditEntry(UUID id, UUID assetId, AssetAuditAction action, Instant occurredAt) {}
