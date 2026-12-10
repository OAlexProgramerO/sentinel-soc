package io.sentinel.soc.asset.api;

import io.sentinel.soc.asset.application.AssetService;
import io.sentinel.soc.asset.domain.Asset;
import io.sentinel.soc.asset.domain.AssetStatus;
import io.sentinel.soc.asset.domain.AssetType;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

public final class AssetResponses {

  private AssetResponses() {}

  public record AssetView(
      UUID id,
      String name,
      AssetType assetType,
      String description,
      AssetStatus status,
      Instant createdAt,
      Instant updatedAt) {
    static AssetView from(Asset asset) {
      return new AssetView(
          asset.id(),
          asset.name(),
          asset.type(),
          asset.description(),
          asset.status(),
          asset.createdAt(),
          asset.updatedAt());
    }
  }

  public record AssetPageView(
      List<AssetView> items, int page, int size, long totalElements, boolean hasNext) {
    static AssetPageView from(AssetService.AssetPage page) {
      return new AssetPageView(
          page.items().stream().map(AssetView::from).toList(),
          page.page(),
          page.size(),
          page.totalElements(),
          page.hasNext());
    }
  }
}
