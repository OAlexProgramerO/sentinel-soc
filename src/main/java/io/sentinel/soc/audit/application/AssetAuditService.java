package io.sentinel.soc.audit.application;

import io.sentinel.soc.audit.application.port.AssetAuditRepository;
import java.time.Instant;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AssetAuditService implements AssetAuditOperations {

  private final AssetAuditRepository assetAuditRepository;

  public AssetAuditService(AssetAuditRepository assetAuditRepository) {
    this.assetAuditRepository = assetAuditRepository;
  }

  @Override
  @Transactional(propagation = Propagation.MANDATORY)
  public void appendAssetEvent(
      UUID actorId, AssetAuditAction action, UUID assetId, Instant occurredAt) {
    assetAuditRepository.append(actorId, action, assetId, occurredAt);
  }

  @Override
  @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
  public AssetAuditPage getAssetHistory(
      UUID assetId, int page, int size, AssetAuditHistoryFilter filter) {
    long offset = (long) page * size;
    var items = assetAuditRepository.findPageByAssetId(assetId, size, offset, filter);
    long totalElements = assetAuditRepository.countByAssetId(assetId, filter);
    boolean hasNext = offset + items.size() < totalElements;
    return new AssetAuditPage(items, page, size, totalElements, hasNext);
  }

  @Override
  @Transactional(readOnly = true)
  public AssetAuditEntry getAssetEvent(UUID eventId) {
    return assetAuditRepository
        .findById(eventId)
        .orElseThrow(() -> new AuditEventNotFoundException(eventId));
  }
}
