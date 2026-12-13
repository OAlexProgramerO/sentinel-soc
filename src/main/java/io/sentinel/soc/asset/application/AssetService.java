package io.sentinel.soc.asset.application;

import io.sentinel.soc.asset.domain.Asset;
import io.sentinel.soc.asset.domain.AssetAuditAction;
import io.sentinel.soc.asset.domain.AssetAuditEntry;
import io.sentinel.soc.asset.domain.AuditEventNotFoundException;
import io.sentinel.soc.asset.domain.AssetNotFoundException;
import io.sentinel.soc.asset.domain.AssetPageRequestException;
import io.sentinel.soc.asset.domain.AssetStateConflictException;
import io.sentinel.soc.asset.domain.AssetStatus;
import io.sentinel.soc.asset.domain.AssetType;
import io.sentinel.soc.asset.infrastructure.AssetRepository;
import io.sentinel.soc.asset.infrastructure.AuditEntryRepository;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AssetService {

  private static final int MAX_PAGE_SIZE = 100;
  private static final int MAX_PAGE_NUMBER = 1000;

  private final AssetRepository assetRepository;
  private final AuditEntryRepository auditEntryRepository;

  public AssetService(AssetRepository assetRepository, AuditEntryRepository auditEntryRepository) {
    this.assetRepository = assetRepository;
    this.auditEntryRepository = auditEntryRepository;
  }

  @Transactional
  public Asset register(String name, AssetType type, String description, UUID actorId) {
    Instant now = Instant.now();
    Asset asset =
        new Asset(UUID.randomUUID(), name, type, description, AssetStatus.ACTIVE, now, now);
    assetRepository.insert(asset);
    auditEntryRepository.append(actorId, AssetAuditAction.ASSET_REGISTERED, asset.id(), now);
    return asset;
  }

  @Transactional(readOnly = true)
  public Asset get(UUID assetId) {
    return assetRepository.findById(assetId).orElseThrow(() -> new AssetNotFoundException(assetId));
  }

  @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
  public AssetPage list(int page, int size) {
    return list(page, size, AssetInventoryFilter.empty());
  }

  @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
  public AssetPage list(int page, int size, AssetInventoryFilter filter) {
    validatePage(page, size);
    long offset = (long) page * size;
    List<Asset> items = assetRepository.findPage(size, offset, filter);
    long totalElements = assetRepository.count(filter);
    boolean hasNext = offset + items.size() < totalElements;
    return new AssetPage(items, page, size, totalElements, hasNext);
  }

  @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
  public AssetAuditPage getAuditHistory(UUID assetId, int page, int size) {
    return getAuditHistory(assetId, page, size, AssetAuditHistoryFilter.empty());
  }

  @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
  public AssetAuditPage getAuditHistory(
      UUID assetId, int page, int size, AssetAuditHistoryFilter filter) {
    validatePage(page, size);
    get(assetId);
    long offset = (long) page * size;
    List<AssetAuditEntry> items =
        auditEntryRepository.findPageByAssetId(assetId, size, offset, filter);
    long totalElements = auditEntryRepository.countByAssetId(assetId, filter);
    boolean hasNext = offset + items.size() < totalElements;
    return new AssetAuditPage(items, page, size, totalElements, hasNext);
  }

  @Transactional(readOnly = true)
  public AssetAuditEntry getAuditEvent(UUID eventId) {
    return auditEntryRepository
        .findById(eventId)
        .orElseThrow(() -> new AuditEventNotFoundException(eventId));
  }

  @Transactional
  public Asset update(UUID assetId, String name, AssetType type, String description, UUID actorId) {
    Asset current = get(assetId);
    requireActive(current);
    Instant now = Instant.now();
    int updated = assetRepository.updateActive(assetId, name, type, description, now);
    if (updated == 0) {
      throw new AssetStateConflictException();
    }
    auditEntryRepository.append(actorId, AssetAuditAction.ASSET_UPDATED, assetId, now);
    return assetRepository.findById(assetId).orElseThrow(() -> new AssetNotFoundException(assetId));
  }

  @Transactional
  public Asset deactivate(UUID assetId, UUID actorId) {
    Asset current = get(assetId);
    requireActive(current);
    Instant now = Instant.now();
    int updated = assetRepository.deactivateActive(assetId, now);
    if (updated == 0) {
      throw new AssetStateConflictException();
    }
    auditEntryRepository.append(actorId, AssetAuditAction.ASSET_DEACTIVATED, assetId, now);
    return assetRepository.findById(assetId).orElseThrow(() -> new AssetNotFoundException(assetId));
  }

  private static void validatePage(int page, int size) {
    if (page < 0 || page > MAX_PAGE_NUMBER) {
      throw new AssetPageRequestException();
    }
    if (size < 1 || size > MAX_PAGE_SIZE) {
      throw new AssetPageRequestException();
    }
  }

  private static void requireActive(Asset asset) {
    if (asset.status() != AssetStatus.ACTIVE) {
      throw new AssetStateConflictException();
    }
  }

  public record AssetPage(
      List<Asset> items, int page, int size, long totalElements, boolean hasNext) {
    public AssetPage {
      items = List.copyOf(items);
    }
  }

  public record AssetAuditPage(
      List<AssetAuditEntry> items, int page, int size, long totalElements, boolean hasNext) {
    public AssetAuditPage {
      items = List.copyOf(items);
    }
  }
}
