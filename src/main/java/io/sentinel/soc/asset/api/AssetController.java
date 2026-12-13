package io.sentinel.soc.asset.api;

import io.sentinel.soc.asset.application.AssetAuditHistoryFilter;
import io.sentinel.soc.asset.application.AssetInventoryFilter;
import io.sentinel.soc.asset.application.AssetService;
import io.sentinel.soc.shared.security.AuthenticatedActorResolver;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import java.net.URI;
import java.util.UUID;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@Validated
@RestController
@RequestMapping("/api/v1/assets")
public class AssetController {

  private final AssetService assetService;
  private final AuthenticatedActorResolver actorResolver;

  public AssetController(AssetService assetService, AuthenticatedActorResolver actorResolver) {
    this.assetService = assetService;
    this.actorResolver = actorResolver;
  }

  @GetMapping
  public AssetResponses.AssetPageView list(
      @RequestParam(defaultValue = "0") @Min(0) @Max(1000) int page,
      @RequestParam(defaultValue = "25") @Min(1) @Max(100) int size,
      @RequestParam(required = false) String assetType,
      @RequestParam(required = false) String status,
      @RequestParam(required = false) String search) {
    return AssetResponses.AssetPageView.from(
        assetService.list(
            page, size, AssetInventoryFilter.fromParameters(assetType, status, search)));
  }

  @GetMapping("/{assetId}")
  public AssetResponses.AssetView get(@PathVariable UUID assetId) {
    return AssetResponses.AssetView.from(assetService.get(assetId));
  }

  @GetMapping("/{assetId}/audit-history")
  public AssetResponses.AssetAuditHistoryPageView getAuditHistory(
      @PathVariable UUID assetId,
      @RequestParam(defaultValue = "0") @Min(0) @Max(1000) int page,
      @RequestParam(defaultValue = "25") @Min(1) @Max(100) int size,
      @RequestParam(required = false) String eventType,
      @RequestParam(required = false) String from,
      @RequestParam(required = false) String to) {
    return AssetResponses.AssetAuditHistoryPageView.from(
        assetService.getAuditHistory(
            assetId, page, size, AssetAuditHistoryFilter.fromParameters(eventType, from, to)));
  }

  @GetMapping("/audit-events/{eventId}")
  public AssetResponses.AuditEventDetailsView getAuditEvent(@PathVariable UUID eventId) {
    return AssetResponses.AuditEventDetailsView.from(assetService.getAuditEvent(eventId));
  }

  @PostMapping
  public ResponseEntity<AssetResponses.AssetView> register(
      @Valid @RequestBody AssetRequests.Register request, Authentication authentication) {
    var asset =
        assetService.register(
            request.name(),
            request.assetType(),
            request.description(),
            actorResolver.requireActorId(authentication));
    return ResponseEntity.created(URI.create("/api/v1/assets/" + asset.id()))
        .body(AssetResponses.AssetView.from(asset));
  }

  @PutMapping("/{assetId}")
  public AssetResponses.AssetView update(
      @PathVariable UUID assetId,
      @Valid @RequestBody AssetRequests.Update request,
      Authentication authentication) {
    return AssetResponses.AssetView.from(
        assetService.update(
            assetId,
            request.name(),
            request.assetType(),
            request.description(),
            actorResolver.requireActorId(authentication)));
  }

  @PostMapping("/{assetId}/deactivate")
  public AssetResponses.AssetView deactivate(
      @PathVariable UUID assetId, Authentication authentication) {
    return AssetResponses.AssetView.from(
        assetService.deactivate(assetId, actorResolver.requireActorId(authentication)));
  }
}
