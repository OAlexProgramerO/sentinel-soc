package io.sentinel.soc.asset.infrastructure;

import io.sentinel.soc.asset.domain.AssetAuditAction;
import io.sentinel.soc.asset.domain.AssetAuditEntry;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.UUID;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

@Repository
public class AuditEntryRepository {

  private static final RowMapper<AssetAuditEntry> ASSET_AUDIT_ENTRY_ROW_MAPPER =
      AuditEntryRepository::mapAssetAuditEntry;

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

  public List<AssetAuditEntry> findPageByAssetId(UUID assetId, int limit, long offset) {
    return jdbcTemplate.query(
        """
        SELECT action, occurred_at
        FROM sentinel.audit_entries
        WHERE target_type = 'ASSET' AND target_id = ?
        ORDER BY occurred_at ASC, id ASC
        LIMIT ? OFFSET ?
        """,
        ASSET_AUDIT_ENTRY_ROW_MAPPER,
        assetId,
        limit,
        offset);
  }

  public long countByAssetId(UUID assetId) {
    Long count =
        jdbcTemplate.queryForObject(
            """
            SELECT COUNT(*)
            FROM sentinel.audit_entries
            WHERE target_type = 'ASSET' AND target_id = ?
            """,
            Long.class,
            assetId);
    return count == null ? 0 : count;
  }

  private static AssetAuditEntry mapAssetAuditEntry(ResultSet resultSet, int rowNumber)
      throws SQLException {
    return new AssetAuditEntry(
        AssetAuditAction.valueOf(resultSet.getString("action")),
        resultSet.getTimestamp("occurred_at").toInstant());
  }
}
