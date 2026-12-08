package io.sentinel.soc.asset.infrastructure;

import io.sentinel.soc.asset.domain.AssetAuditAction;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.UUID;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
public class AuditEntryRepository {

  private final JdbcTemplate jdbcTemplate;

  public AuditEntryRepository(JdbcTemplate jdbcTemplate) {
    this.jdbcTemplate = jdbcTemplate;
  }

  public void append(UUID actorId, AssetAuditAction action, UUID assetId, Instant occurredAt) {
    jdbcTemplate.update(
        """
        INSERT INTO sentinel.audit_entries
            (id, actor_id, action, target_type, target_id, outcome, occurred_at)
        VALUES (?, ?, ?, 'ASSET', ?, 'SUCCESS', ?)
        """,
        UUID.randomUUID(),
        actorId,
        action.name(),
        assetId,
        occurredAt.atOffset(ZoneOffset.UTC));
  }
}
