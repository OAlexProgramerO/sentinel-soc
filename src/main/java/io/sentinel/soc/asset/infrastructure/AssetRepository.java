package io.sentinel.soc.asset.infrastructure;

import io.sentinel.soc.asset.application.AssetInventoryFilter;
import io.sentinel.soc.asset.domain.Asset;
import io.sentinel.soc.asset.domain.AssetStatus;
import io.sentinel.soc.asset.domain.AssetType;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

@Repository
public class AssetRepository {

  private static final RowMapper<Asset> ASSET_ROW_MAPPER = AssetRepository::mapAsset;

  private final JdbcTemplate jdbcTemplate;

  public AssetRepository(JdbcTemplate jdbcTemplate) {
    this.jdbcTemplate = jdbcTemplate;
  }

  public void insert(Asset asset) {
    jdbcTemplate.update(
        """
        INSERT INTO sentinel.assets (id, name, asset_type, description, status, created_at, updated_at)
        VALUES (?, ?, ?, ?, ?, ?, ?)
        """,
        asset.id(),
        asset.name(),
        asset.type().name(),
        asset.description(),
        asset.status().name(),
        toUtc(asset.createdAt()),
        toUtc(asset.updatedAt()));
  }

  public Optional<Asset> findById(UUID assetId) {
    return jdbcTemplate
        .query("SELECT * FROM sentinel.assets WHERE id = ?", ASSET_ROW_MAPPER, assetId)
        .stream()
        .findFirst();
  }

  public List<Asset> findPage(int limit, long offset) {
    return findPage(limit, offset, AssetInventoryFilter.empty());
  }

  public List<Asset> findPage(int limit, long offset, AssetInventoryFilter filter) {
    List<Object> parameters = new ArrayList<>();
    String whereClause = whereClause(filter, parameters);
    String sql =
        "SELECT * FROM sentinel.assets"
            + whereClause
            + " ORDER BY created_at DESC, id LIMIT ? OFFSET ?";
    parameters.add(limit);
    parameters.add(offset);
    return jdbcTemplate.query(sql, ASSET_ROW_MAPPER, parameters.toArray());
  }

  public long count(AssetInventoryFilter filter) {
    List<Object> parameters = new ArrayList<>();
    String whereClause = whereClause(filter, parameters);
    Long total =
        jdbcTemplate.queryForObject(
            "SELECT COUNT(*) FROM sentinel.assets" + whereClause, Long.class, parameters.toArray());
    return total == null ? 0 : total;
  }

  private static String whereClause(AssetInventoryFilter filter, List<Object> parameters) {
    List<String> conditions = new ArrayList<>();
    if (filter.assetType() != null) {
      conditions.add("asset_type = ?");
      parameters.add(filter.assetType().name());
    }
    if (filter.status() != null) {
      conditions.add("status = ?");
      parameters.add(filter.status().name());
    }
    if (filter.search() != null) {
      conditions.add("POSITION(LOWER(?) IN LOWER(name)) > 0");
      parameters.add(filter.search());
    }
    return conditions.isEmpty() ? "" : " WHERE " + String.join(" AND ", conditions);
  }

  public int updateActive(
      UUID assetId, String name, AssetType type, String description, Instant updatedAt) {
    return jdbcTemplate.update(
        """
        UPDATE sentinel.assets
        SET name = ?, asset_type = ?, description = ?, updated_at = ?
        WHERE id = ? AND status = 'ACTIVE'
        """,
        name,
        type.name(),
        description,
        toUtc(updatedAt),
        assetId);
  }

  public int deactivateActive(UUID assetId, Instant updatedAt) {
    return jdbcTemplate.update(
        """
        UPDATE sentinel.assets
        SET status = 'INACTIVE', updated_at = ?
        WHERE id = ? AND status = 'ACTIVE'
        """,
        toUtc(updatedAt),
        assetId);
  }

  private static Asset mapAsset(ResultSet resultSet, int rowNumber) throws SQLException {
    return new Asset(
        resultSet.getObject("id", UUID.class),
        resultSet.getString("name"),
        AssetType.valueOf(resultSet.getString("asset_type")),
        resultSet.getString("description"),
        AssetStatus.valueOf(resultSet.getString("status")),
        resultSet.getTimestamp("created_at").toInstant(),
        resultSet.getTimestamp("updated_at").toInstant());
  }

  private static OffsetDateTime toUtc(Instant instant) {
    return instant.atOffset(ZoneOffset.UTC);
  }
}
