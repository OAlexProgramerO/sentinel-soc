package io.sentinel.soc.asset.application.port;

import io.sentinel.soc.asset.application.AssetInventoryFilter;
import io.sentinel.soc.asset.domain.Asset;
import io.sentinel.soc.asset.domain.AssetType;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface AssetRepository {

  void insert(Asset asset);

  Optional<Asset> findById(UUID assetId);

  List<Asset> findPage(int limit, long offset, AssetInventoryFilter filter);

  long count(AssetInventoryFilter filter);

  int updateActive(
      UUID assetId, String name, AssetType type, String description, Instant updatedAt);

  int deactivateActive(UUID assetId, Instant updatedAt);
}
