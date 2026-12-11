package io.sentinel.soc.asset.domain;

import java.time.Instant;

public record AssetAuditEntry(AssetAuditAction action, Instant occurredAt) {}
