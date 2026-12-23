package io.sentinel.soc.asset.api;

import io.sentinel.soc.asset.application.AssetAuditHistoryFilter;
import io.sentinel.soc.asset.application.AssetInventoryFilter;
import io.sentinel.soc.asset.application.AssetService;
import io.sentinel.soc.shared.security.AuthenticatedActorResolver;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.headers.Header;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import java.net.URI;
import java.util.UUID;
import org.springframework.http.ProblemDetail;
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
  @ApiResponses({
    @ApiResponse(
        responseCode = "200",
        description = "Asset page",
        content =
            @Content(
                mediaType = "application/json",
                schema = @Schema(implementation = AssetResponses.AssetPageView.class))),
    @ApiResponse(
        responseCode = "400",
        description = "Invalid request parameters",
        content =
            @Content(
                mediaType = "application/problem+json",
                schema = @Schema(implementation = ProblemDetail.class))),
    @ApiResponse(
        responseCode = "401",
        description = "Authentication is required",
        content =
            @Content(
                mediaType = "application/problem+json",
                schema = @Schema(implementation = ProblemDetail.class))),
    @ApiResponse(
        responseCode = "403",
        description = "Permission is required",
        content =
            @Content(
                mediaType = "application/problem+json",
                schema = @Schema(implementation = ProblemDetail.class))),
    @ApiResponse(
        responseCode = "500",
        description = "Unexpected server error",
        content =
            @Content(
                mediaType = "application/problem+json",
                schema = @Schema(implementation = ProblemDetail.class)))
  })
  public AssetResponses.AssetPageView list(
      @RequestParam(defaultValue = "0") @Min(0) @Max(1000) int page,
      @RequestParam(defaultValue = "25") @Min(1) @Max(100) int size,
      @Parameter(
              schema =
                  @Schema(
                      allowableValues = {"WORKSTATION", "SERVER", "APPLICATION", "NETWORK_DEVICE"}))
          @RequestParam(required = false)
          String assetType,
      @Parameter(schema = @Schema(allowableValues = {"ACTIVE", "INACTIVE"}))
          @RequestParam(required = false)
          String status,
      @Parameter(schema = @Schema(maxLength = AssetInventoryFilter.MAX_SEARCH_LENGTH))
          @RequestParam(required = false)
          String search) {
    return AssetResponses.AssetPageView.from(
        assetService.list(
            page, size, AssetInventoryFilter.fromParameters(assetType, status, search)));
  }

  @GetMapping("/{assetId}")
  @ApiResponses({
    @ApiResponse(
        responseCode = "200",
        description = "Asset record",
        content =
            @Content(
                mediaType = "application/json",
                schema = @Schema(implementation = AssetResponses.AssetView.class))),
    @ApiResponse(
        responseCode = "400",
        description = "Invalid asset identifier",
        content =
            @Content(
                mediaType = "application/problem+json",
                schema = @Schema(implementation = ProblemDetail.class))),
    @ApiResponse(
        responseCode = "401",
        description = "Authentication is required",
        content =
            @Content(
                mediaType = "application/problem+json",
                schema = @Schema(implementation = ProblemDetail.class))),
    @ApiResponse(
        responseCode = "403",
        description = "Permission is required",
        content =
            @Content(
                mediaType = "application/problem+json",
                schema = @Schema(implementation = ProblemDetail.class))),
    @ApiResponse(
        responseCode = "404",
        description = "Asset was not found",
        content =
            @Content(
                mediaType = "application/problem+json",
                schema = @Schema(implementation = ProblemDetail.class))),
    @ApiResponse(
        responseCode = "500",
        description = "Unexpected server error",
        content =
            @Content(
                mediaType = "application/problem+json",
                schema = @Schema(implementation = ProblemDetail.class)))
  })
  public AssetResponses.AssetView get(@PathVariable UUID assetId) {
    return AssetResponses.AssetView.from(assetService.get(assetId));
  }

  @GetMapping("/{assetId}/audit-history")
  @ApiResponses({
    @ApiResponse(
        responseCode = "200",
        description = "Chronological audit history page",
        content =
            @Content(
                mediaType = "application/json",
                schema = @Schema(implementation = AssetResponses.AssetAuditHistoryPageView.class))),
    @ApiResponse(
        responseCode = "400",
        description = "Invalid history filters or asset identifier",
        content =
            @Content(
                mediaType = "application/problem+json",
                schema = @Schema(implementation = ProblemDetail.class))),
    @ApiResponse(
        responseCode = "401",
        description = "Authentication is required",
        content =
            @Content(
                mediaType = "application/problem+json",
                schema = @Schema(implementation = ProblemDetail.class))),
    @ApiResponse(
        responseCode = "403",
        description = "Permission is required",
        content =
            @Content(
                mediaType = "application/problem+json",
                schema = @Schema(implementation = ProblemDetail.class))),
    @ApiResponse(
        responseCode = "404",
        description = "Asset was not found",
        content =
            @Content(
                mediaType = "application/problem+json",
                schema = @Schema(implementation = ProblemDetail.class))),
    @ApiResponse(
        responseCode = "500",
        description = "Unexpected server error",
        content =
            @Content(
                mediaType = "application/problem+json",
                schema = @Schema(implementation = ProblemDetail.class)))
  })
  public AssetResponses.AssetAuditHistoryPageView getAuditHistory(
      @PathVariable UUID assetId,
      @RequestParam(defaultValue = "0") @Min(0) @Max(1000) int page,
      @RequestParam(defaultValue = "25") @Min(1) @Max(100) int size,
      @Parameter(
              schema =
                  @Schema(
                      allowableValues = {"ASSET_REGISTERED", "ASSET_UPDATED", "ASSET_DEACTIVATED"}))
          @RequestParam(required = false)
          String eventType,
      @Parameter(schema = @Schema(type = "string", format = "date-time"))
          @RequestParam(required = false)
          String from,
      @Parameter(schema = @Schema(type = "string", format = "date-time"))
          @RequestParam(required = false)
          String to) {
    return AssetResponses.AssetAuditHistoryPageView.from(
        assetService.getAuditHistory(
            assetId, page, size, AssetAuditHistoryFilter.fromParameters(eventType, from, to)));
  }

  @GetMapping("/audit-events/{eventId}")
  @ApiResponses({
    @ApiResponse(
        responseCode = "200",
        description = "Safe audit event details",
        content =
            @Content(
                mediaType = "application/json",
                schema = @Schema(implementation = AssetResponses.AuditEventDetailsView.class))),
    @ApiResponse(
        responseCode = "400",
        description = "Invalid event identifier",
        content =
            @Content(
                mediaType = "application/problem+json",
                schema = @Schema(implementation = ProblemDetail.class))),
    @ApiResponse(
        responseCode = "401",
        description = "Authentication is required",
        content =
            @Content(
                mediaType = "application/problem+json",
                schema = @Schema(implementation = ProblemDetail.class))),
    @ApiResponse(
        responseCode = "403",
        description = "Permission is required",
        content =
            @Content(
                mediaType = "application/problem+json",
                schema = @Schema(implementation = ProblemDetail.class))),
    @ApiResponse(
        responseCode = "404",
        description = "Audit event was not found",
        content =
            @Content(
                mediaType = "application/problem+json",
                schema = @Schema(implementation = ProblemDetail.class))),
    @ApiResponse(
        responseCode = "500",
        description = "Unexpected server error",
        content =
            @Content(
                mediaType = "application/problem+json",
                schema = @Schema(implementation = ProblemDetail.class)))
  })
  public AssetResponses.AuditEventDetailsView getAuditEvent(@PathVariable UUID eventId) {
    return AssetResponses.AuditEventDetailsView.from(assetService.getAuditEvent(eventId));
  }

  @PostMapping
  @ApiResponses({
    @ApiResponse(
        responseCode = "201",
        description = "Asset registered and audited",
        headers =
            @Header(
                name = "Location",
                description = "URI of the registered asset",
                schema = @Schema(type = "string", format = "uri-reference")),
        content =
            @Content(
                mediaType = "application/json",
                schema = @Schema(implementation = AssetResponses.AssetView.class))),
    @ApiResponse(
        responseCode = "400",
        description = "Invalid asset data",
        content =
            @Content(
                mediaType = "application/problem+json",
                schema = @Schema(implementation = ProblemDetail.class))),
    @ApiResponse(
        responseCode = "401",
        description = "Authentication is required",
        content =
            @Content(
                mediaType = "application/problem+json",
                schema = @Schema(implementation = ProblemDetail.class))),
    @ApiResponse(
        responseCode = "403",
        description = "Permission is required",
        content =
            @Content(
                mediaType = "application/problem+json",
                schema = @Schema(implementation = ProblemDetail.class))),
    @ApiResponse(
        responseCode = "500",
        description = "Unexpected server error",
        content =
            @Content(
                mediaType = "application/problem+json",
                schema = @Schema(implementation = ProblemDetail.class)))
  })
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
  @ApiResponses({
    @ApiResponse(
        responseCode = "200",
        description = "Asset updated and audited",
        content =
            @Content(
                mediaType = "application/json",
                schema = @Schema(implementation = AssetResponses.AssetView.class))),
    @ApiResponse(
        responseCode = "400",
        description = "Invalid request or asset identifier",
        content =
            @Content(
                mediaType = "application/problem+json",
                schema = @Schema(implementation = ProblemDetail.class))),
    @ApiResponse(
        responseCode = "401",
        description = "Authentication is required",
        content =
            @Content(
                mediaType = "application/problem+json",
                schema = @Schema(implementation = ProblemDetail.class))),
    @ApiResponse(
        responseCode = "403",
        description = "Permission is required",
        content =
            @Content(
                mediaType = "application/problem+json",
                schema = @Schema(implementation = ProblemDetail.class))),
    @ApiResponse(
        responseCode = "404",
        description = "Asset was not found",
        content =
            @Content(
                mediaType = "application/problem+json",
                schema = @Schema(implementation = ProblemDetail.class))),
    @ApiResponse(
        responseCode = "409",
        description = "Asset lifecycle transition conflicts with current state",
        content =
            @Content(
                mediaType = "application/problem+json",
                schema = @Schema(implementation = ProblemDetail.class))),
    @ApiResponse(
        responseCode = "500",
        description = "Unexpected server error",
        content =
            @Content(
                mediaType = "application/problem+json",
                schema = @Schema(implementation = ProblemDetail.class)))
  })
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
  @ApiResponses({
    @ApiResponse(
        responseCode = "200",
        description = "Asset deactivated and audited",
        content =
            @Content(
                mediaType = "application/json",
                schema = @Schema(implementation = AssetResponses.AssetView.class))),
    @ApiResponse(
        responseCode = "400",
        description = "Invalid asset identifier",
        content =
            @Content(
                mediaType = "application/problem+json",
                schema = @Schema(implementation = ProblemDetail.class))),
    @ApiResponse(
        responseCode = "401",
        description = "Authentication is required",
        content =
            @Content(
                mediaType = "application/problem+json",
                schema = @Schema(implementation = ProblemDetail.class))),
    @ApiResponse(
        responseCode = "403",
        description = "Permission is required",
        content =
            @Content(
                mediaType = "application/problem+json",
                schema = @Schema(implementation = ProblemDetail.class))),
    @ApiResponse(
        responseCode = "404",
        description = "Asset was not found",
        content =
            @Content(
                mediaType = "application/problem+json",
                schema = @Schema(implementation = ProblemDetail.class))),
    @ApiResponse(
        responseCode = "409",
        description = "Asset lifecycle transition conflicts with current state",
        content =
            @Content(
                mediaType = "application/problem+json",
                schema = @Schema(implementation = ProblemDetail.class))),
    @ApiResponse(
        responseCode = "500",
        description = "Unexpected server error",
        content =
            @Content(
                mediaType = "application/problem+json",
                schema = @Schema(implementation = ProblemDetail.class)))
  })
  public AssetResponses.AssetView deactivate(
      @PathVariable UUID assetId, Authentication authentication) {
    return AssetResponses.AssetView.from(
        assetService.deactivate(assetId, actorResolver.requireActorId(authentication)));
  }
}
