package io.sentinel.soc.asset.api;

import io.sentinel.soc.asset.application.AssetService;
import io.sentinel.soc.asset.domain.Asset;
import io.sentinel.soc.asset.domain.AssetStatus;
import io.sentinel.soc.asset.domain.AssetType;
import io.sentinel.soc.audit.application.AssetAuditAction;
import io.sentinel.soc.audit.application.AssetAuditEntry;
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

  public record AuditEntryView(AssetAuditAction action, Instant occurredAt) {
    static AuditEntryView from(AssetAuditEntry entry) {
      return new AuditEntryView(entry.action(), entry.occurredAt());
    }
  }

  public record AuditEventDetailsView(
      UUID id, UUID assetId, AssetAuditAction action, Instant occurredAt) {
    static AuditEventDetailsView from(AssetAuditEntry entry) {
      return new AuditEventDetailsView(
          entry.id(), entry.assetId(), entry.action(), entry.occurredAt());
    }
  }

  public record AssetAuditHistoryPageView(
      List<AuditEntryView> items, int page, int size, long totalElements, boolean hasNext) {
    static AssetAuditHistoryPageView from(AssetService.AssetAuditPage page) {
      return new AssetAuditHistoryPageView(
          page.items().stream().map(AuditEntryView::from).toList(),
          page.page(),
          page.size(),
          page.totalElements(),
          page.hasNext());
    }
  }
}
