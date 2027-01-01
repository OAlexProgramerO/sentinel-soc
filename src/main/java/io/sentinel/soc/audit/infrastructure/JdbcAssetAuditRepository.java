package io.sentinel.soc.audit.infrastructure;

import io.sentinel.soc.audit.application.AssetAuditAction;
import io.sentinel.soc.audit.application.AssetAuditEntry;
import io.sentinel.soc.audit.application.AssetAuditHistoryFilter;
import io.sentinel.soc.audit.application.port.AssetAuditRepository;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

@Repository
public class JdbcAssetAuditRepository implements AssetAuditRepository {

  private static final RowMapper<AssetAuditEntry> ASSET_AUDIT_ENTRY_ROW_MAPPER =
      JdbcAssetAuditRepository::mapAssetAuditEntry;

  private final JdbcTemplate jdbcTemplate;

  public JdbcAssetAuditRepository(JdbcTemplate jdbcTemplate) {
    this.jdbcTemplate = jdbcTemplate;
  }

  @Override
  public Optional<AssetAuditEntry> findById(UUID eventId) {
    return jdbcTemplate
        .query(
            "SELECT id, target_id, action, occurred_at FROM sentinel.audit_entries"
                + " WHERE target_type = 'ASSET' AND id = ?",
            ASSET_AUDIT_ENTRY_ROW_MAPPER,
            eventId)
        .stream()
        .findFirst();
  }

  @Override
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
    return findPageByAssetId(assetId, limit, offset, AssetAuditHistoryFilter.empty());
  }

  @Override
  public List<AssetAuditEntry> findPageByAssetId(
      UUID assetId, int limit, long offset, AssetAuditHistoryFilter filter) {
    List<Object> parameters = new ArrayList<>();
    String whereClause = historyWhereClause(assetId, filter, parameters);
    parameters.add(limit);
    parameters.add(offset);
    return jdbcTemplate.query(
        "SELECT id, target_id, action, occurred_at FROM sentinel.audit_entries"
            + whereClause
            + " ORDER BY occurred_at ASC, id ASC LIMIT ? OFFSET ?",
        ASSET_AUDIT_ENTRY_ROW_MAPPER,
        parameters.toArray());
  }

  public long countByAssetId(UUID assetId) {
    return countByAssetId(assetId, AssetAuditHistoryFilter.empty());
  }

  @Override
  public long countByAssetId(UUID assetId, AssetAuditHistoryFilter filter) {
    List<Object> parameters = new ArrayList<>();
    String whereClause = historyWhereClause(assetId, filter, parameters);
    Long count =
        jdbcTemplate.queryForObject(
            "SELECT COUNT(*) FROM sentinel.audit_entries" + whereClause,
            Long.class,
            parameters.toArray());
    return count == null ? 0 : count;
  }

  private static AssetAuditEntry mapAssetAuditEntry(ResultSet resultSet, int rowNumber)
      throws SQLException {
    return new AssetAuditEntry(
        resultSet.getObject("id", UUID.class),
        resultSet.getObject("target_id", UUID.class),
        AssetAuditAction.valueOf(resultSet.getString("action")),
        resultSet.getTimestamp("occurred_at").toInstant());
  }

  private static String historyWhereClause(
      UUID assetId, AssetAuditHistoryFilter filter, List<Object> parameters) {
    List<String> conditions = new ArrayList<>();
    conditions.add("target_type = 'ASSET'");
    conditions.add("target_id = ?");
    parameters.add(assetId);
    if (filter.eventType() != null) {
      conditions.add("action = ?");
      parameters.add(filter.eventType().name());
    }
    if (filter.from() != null) {
      conditions.add("occurred_at >= ?");
      parameters.add(filter.from().atOffset(ZoneOffset.UTC));
    }
    if (filter.to() != null) {
      conditions.add("occurred_at <= ?");
      parameters.add(filter.to().atOffset(ZoneOffset.UTC));
    }
    return " WHERE " + String.join(" AND ", conditions);
  }
}
