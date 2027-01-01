package io.sentinel.soc.asset.api;

import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import io.sentinel.soc.api.web.GlobalExceptionHandler;
import io.sentinel.soc.asset.application.AssetInventoryFilter;
import io.sentinel.soc.asset.application.AssetService;
import io.sentinel.soc.asset.domain.Asset;
import io.sentinel.soc.asset.domain.AssetNotFoundException;
import io.sentinel.soc.asset.domain.AssetStateConflictException;
import io.sentinel.soc.asset.domain.AssetStatus;
import io.sentinel.soc.asset.domain.AssetType;
import io.sentinel.soc.audit.application.AssetAuditAction;
import io.sentinel.soc.audit.application.AssetAuditEntry;
import io.sentinel.soc.audit.application.AssetAuditHistoryFilter;
import io.sentinel.soc.audit.application.AuditEventNotFoundException;
import io.sentinel.soc.identity.application.ExternalSubject;
import io.sentinel.soc.identity.application.SentinelRole;
import io.sentinel.soc.shared.configuration.SentinelProperties;
import io.sentinel.soc.shared.security.AuthenticatedActorResolver;
import io.sentinel.soc.shared.security.ProblemAccessDeniedHandler;
import io.sentinel.soc.shared.security.ProblemAuthenticationEntryPoint;
import io.sentinel.soc.shared.security.SecurityConfiguration;
import io.sentinel.soc.shared.security.SentinelPrincipal;
import io.sentinel.soc.shared.web.RequestIdFilter;
import java.net.URI;
import java.time.Instant;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

@WebMvcTest(AssetController.class)
@Import({
  AssetController.class,
  AuthenticatedActorResolver.class,
  SecurityConfiguration.class,
  ProblemAuthenticationEntryPoint.class,
  ProblemAccessDeniedHandler.class,
  GlobalExceptionHandler.class,
  RequestIdFilter.class,
  AssetControllerWebMvcTest.PropertiesConfiguration.class
})
class AssetControllerWebMvcTest {

  @Autowired private MockMvc mockMvc;

  @MockitoBean private AssetService assetService;

  private final UUID actorId = UUID.randomUUID();

  @Test
  void rejectsAnonymousAssetRead() throws Exception {
    mockMvc.perform(get("/api/v1/assets")).andExpect(status().isUnauthorized());
  }

  @Test
  void rejectsAnonymousAssetAuditHistoryReadBeforeCallingTheService() throws Exception {
    mockMvc
        .perform(get("/api/v1/assets/{assetId}/audit-history", UUID.randomUUID()))
        .andExpect(status().isUnauthorized())
        .andExpect(jsonPath("$.code").value("UNAUTHENTICATED"));

    verifyNoInteractions(assetService);
  }

  @Test
  void rejectsUnprivilegedAssetAuditHistoryReadBeforeCallingTheService() throws Exception {
    mockMvc
        .perform(
            get("/api/v1/assets/{assetId}/audit-history", UUID.randomUUID())
                .with(authentication("ROLE_UNKNOWN")))
        .andExpect(status().isForbidden())
        .andExpect(jsonPath("$.code").value("ACCESS_DENIED"));

    verifyNoInteractions(assetService);
  }

  @Test
  void rejectsAnonymousFilteredAssetReadBeforeCallingTheService() throws Exception {
    mockMvc
        .perform(
            get("/api/v1/assets")
                .queryParam("assetType", "SERVER")
                .queryParam("status", "INACTIVE")
                .queryParam("search", "synthetic"))
        .andExpect(status().isUnauthorized());

    verifyNoInteractions(assetService);
  }

  @Test
  void analystCanReadPage() throws Exception {
    given(assetService.list(0, 25, AssetInventoryFilter.empty()))
        .willReturn(new AssetService.AssetPage(List.of(), 0, 25, 0, false));

    mockMvc
        .perform(get("/api/v1/assets").with(authentication(SentinelRole.ASSET_READ)))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.items").isArray())
        .andExpect(jsonPath("$.totalElements").value(0))
        .andExpect(jsonPath("$.hasNext").value(false));
  }

  @Test
  void returnsAssetFieldsForAnAuthorizedRead() throws Exception {
    UUID assetId = UUID.randomUUID();
    given(assetService.get(assetId)).willReturn(asset(assetId));

    mockMvc
        .perform(
            get("/api/v1/assets/{assetId}", assetId).with(authentication(SentinelRole.ASSET_READ)))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.id").value(assetId.toString()))
        .andExpect(jsonPath("$.name").value("Test server"))
        .andExpect(jsonPath("$.assetType").value("SERVER"))
        .andExpect(jsonPath("$.status").value("ACTIVE"));
  }

  @Test
  void returnsSafeAuditEventDetailsToAnAuthorizedAssetReader() throws Exception {
    UUID eventId = UUID.randomUUID();
    UUID assetId = UUID.randomUUID();
    Instant occurredAt = Instant.parse("2026-12-11T12:00:00Z");
    given(assetService.getAuditEvent(eventId))
        .willReturn(
            new AssetAuditEntry(eventId, assetId, AssetAuditAction.ASSET_UPDATED, occurredAt));

    mockMvc
        .perform(
            get("/api/v1/assets/audit-events/{eventId}", eventId)
                .with(authentication(SentinelRole.ASSET_READ)))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.id").value(eventId.toString()))
        .andExpect(jsonPath("$.assetId").value(assetId.toString()))
        .andExpect(jsonPath("$.action").value("ASSET_UPDATED"))
        .andExpect(jsonPath("$.occurredAt").value("2026-12-11T12:00:00Z"))
        .andExpect(jsonPath("$.actorId").doesNotExist())
        .andExpect(jsonPath("$.outcome").doesNotExist());
  }

  @Test
  void returnsNotFoundWhenAnAssetAuditEventIdDoesNotExist() throws Exception {
    UUID eventId = UUID.randomUUID();
    given(assetService.getAuditEvent(eventId)).willThrow(new AuditEventNotFoundException(eventId));

    mockMvc
        .perform(
            get("/api/v1/assets/audit-events/{eventId}", eventId)
                .with(authentication(SentinelRole.ASSET_READ)))
        .andExpect(status().isNotFound())
        .andExpect(jsonPath("$.code").value("AUDIT_EVENT_NOT_FOUND"))
        .andExpect(jsonPath("$.detail").value("The requested asset audit event does not exist."));
  }

  @Test
  void deniesAssetAuditEventDetailsToAnUnprivilegedCaller() throws Exception {
    mockMvc
        .perform(
            get("/api/v1/assets/audit-events/{eventId}", UUID.randomUUID())
                .with(authentication("ROLE_UNKNOWN")))
        .andExpect(status().isForbidden())
        .andExpect(jsonPath("$.code").value("ACCESS_DENIED"));

    verifyNoInteractions(assetService);
  }

  @Test
  void requiresAuthenticationBeforeLookingUpAssetAuditEventDetails() throws Exception {
    mockMvc
        .perform(get("/api/v1/assets/audit-events/{eventId}", UUID.randomUUID()))
        .andExpect(status().isUnauthorized())
        .andExpect(jsonPath("$.code").value("UNAUTHENTICATED"));

    verifyNoInteractions(assetService);
  }

  @Test
  void returnsSafePagedAuditHistoryForAnAuthorizedAssetReader() throws Exception {
    UUID assetId = UUID.randomUUID();
    Instant occurredAt = Instant.parse("2026-12-11T12:00:00Z");
    given(assetService.getAuditHistory(assetId, 0, 25, AssetAuditHistoryFilter.empty()))
        .willReturn(
            new AssetService.AssetAuditPage(
                List.of(
                    new AssetAuditEntry(
                        UUID.randomUUID(), assetId, AssetAuditAction.ASSET_UPDATED, occurredAt)),
                0,
                25,
                3,
                true));

    mockMvc
        .perform(
            get("/api/v1/assets/{assetId}/audit-history", assetId)
                .with(authentication(SentinelRole.ASSET_READ)))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.items[0].action").value("ASSET_UPDATED"))
        .andExpect(jsonPath("$.items[0].occurredAt").value("2026-12-11T12:00:00Z"))
        .andExpect(jsonPath("$.items[0].actorId").doesNotExist())
        .andExpect(jsonPath("$.items[0].id").doesNotExist())
        .andExpect(jsonPath("$.items[0].outcome").doesNotExist())
        .andExpect(jsonPath("$.page").value(0))
        .andExpect(jsonPath("$.size").value(25))
        .andExpect(jsonPath("$.totalElements").value(3))
        .andExpect(jsonPath("$.hasNext").value(true));
  }

  @Test
  void forwardsCombinedAuditHistoryFiltersToTheService() throws Exception {
    UUID assetId = UUID.randomUUID();
    AssetAuditHistoryFilter filter =
        AssetAuditHistoryFilter.fromParameters(
            "ASSET_UPDATED", "2026-12-11T12:00:00-05:00", "2026-12-11T18:00:00Z");
    given(assetService.getAuditHistory(assetId, 1, 10, filter))
        .willReturn(new AssetService.AssetAuditPage(List.of(), 1, 10, 0, false));

    mockMvc
        .perform(
            get("/api/v1/assets/{assetId}/audit-history", assetId)
                .queryParam("eventType", "ASSET_UPDATED")
                .queryParam("from", "2026-12-11T12:00:00-05:00")
                .queryParam("to", "2026-12-11T18:00:00Z")
                .queryParam("page", "1")
                .queryParam("size", "10")
                .with(authentication(SentinelRole.ASSET_READ)))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.page").value(1))
        .andExpect(jsonPath("$.size").value(10));

    verify(assetService).getAuditHistory(assetId, 1, 10, filter);
  }

  @ParameterizedTest
  @CsvSource({
    "UNKNOWN,,,eventType",
    "ASSET_REGISTERED,not-a-date,,from",
    "ASSET_UPDATED,,not-a-date,to",
    "ASSET_UPDATED,2026-12-12T18:00:00Z,2026-12-12T17:00:00Z,from"
  })
  void rejectsUnsupportedEventTypesMalformedTimesAndReversedRanges(
      String eventType, String from, String to, String invalidField) throws Exception {
    var request = get("/api/v1/assets/{assetId}/audit-history", UUID.randomUUID());
    if (eventType != null) {
      request.queryParam("eventType", eventType);
    }
    if (from != null) {
      request.queryParam("from", from);
    }
    if (to != null) {
      request.queryParam("to", to);
    }

    mockMvc
        .perform(request.with(authentication(SentinelRole.ASSET_READ)))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.code").value("INVALID_PARAMETER"))
        .andExpect(jsonPath("$.errors[0].field").value(invalidField))
        .andExpect(jsonPath("$.requestId").exists());

    verifyNoInteractions(assetService);
  }

  @Test
  void acceptsTheDocumentedAuditHistoryPageAndSizeMaximums() throws Exception {
    UUID assetId = UUID.randomUUID();
    given(assetService.getAuditHistory(assetId, 1000, 100, AssetAuditHistoryFilter.empty()))
        .willReturn(new AssetService.AssetAuditPage(List.of(), 1000, 100, 0, false));

    mockMvc
        .perform(
            get("/api/v1/assets/{assetId}/audit-history", assetId)
                .queryParam("page", "1000")
                .queryParam("size", "100")
                .with(authentication(SentinelRole.ASSET_READ)))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.page").value(1000))
        .andExpect(jsonPath("$.size").value(100));

    verify(assetService).getAuditHistory(assetId, 1000, 100, AssetAuditHistoryFilter.empty());
  }

  @Test
  void returnsAnEmptyAuditHistoryForAnExistingAssetWithoutRecords() throws Exception {
    UUID assetId = UUID.randomUUID();
    given(assetService.getAuditHistory(assetId, 0, 25, AssetAuditHistoryFilter.empty()))
        .willReturn(new AssetService.AssetAuditPage(List.of(), 0, 25, 0, false));

    mockMvc
        .perform(
            get("/api/v1/assets/{assetId}/audit-history", assetId)
                .with(authentication(SentinelRole.ASSET_READ)))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.items").isEmpty())
        .andExpect(jsonPath("$.totalElements").value(0))
        .andExpect(jsonPath("$.hasNext").value(false));
  }

  @Test
  void returnsSafeNotFoundForAuditHistoryOfMissingAsset() throws Exception {
    UUID assetId = UUID.randomUUID();
    given(assetService.getAuditHistory(assetId, 0, 25, AssetAuditHistoryFilter.empty()))
        .willThrow(new AssetNotFoundException(assetId));

    mockMvc
        .perform(
            get("/api/v1/assets/{assetId}/audit-history", assetId)
                .with(authentication(SentinelRole.ASSET_READ)))
        .andExpect(status().isNotFound())
        .andExpect(jsonPath("$.code").value("ASSET_NOT_FOUND"))
        .andExpect(jsonPath("$.detail").value("The requested asset does not exist."));
  }

  @ParameterizedTest
  @CsvSource({"-1,25", "1001,25", "0,0", "0,101"})
  void rejectsAuditHistoryPaginationOutsideSupportedBounds(String page, String size)
      throws Exception {
    mockMvc
        .perform(
            get("/api/v1/assets/{assetId}/audit-history", UUID.randomUUID())
                .queryParam("page", page)
                .queryParam("size", size)
                .with(authentication(SentinelRole.ASSET_READ)))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.code").value("VALIDATION_FAILED"));

    verifyNoInteractions(assetService);
  }

  @Test
  void returnsAnEmptyPageWithoutInventingResults() throws Exception {
    given(assetService.list(0, 25, AssetInventoryFilter.empty()))
        .willReturn(new AssetService.AssetPage(List.of(), 0, 25, 0, false));

    mockMvc
        .perform(get("/api/v1/assets").with(authentication(SentinelRole.ASSET_READ)))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.items").isEmpty())
        .andExpect(jsonPath("$.page").value(0))
        .andExpect(jsonPath("$.size").value(25))
        .andExpect(jsonPath("$.totalElements").value(0))
        .andExpect(jsonPath("$.hasNext").value(false));
  }

  @Test
  void acceptsDocumentedMaximumPageAndSize() throws Exception {
    UUID assetId = UUID.randomUUID();
    given(assetService.list(1000, 100, AssetInventoryFilter.empty()))
        .willReturn(new AssetService.AssetPage(List.of(asset(assetId)), 1000, 100, 1, false));

    mockMvc
        .perform(
            get("/api/v1/assets")
                .queryParam("page", "1000")
                .queryParam("size", "100")
                .with(authentication(SentinelRole.ASSET_READ)))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.page").value(1000))
        .andExpect(jsonPath("$.size").value(100))
        .andExpect(jsonPath("$.items.length()").value(1));
  }

  @Test
  void appliesAnExactAssetTypeFilterForAnAuthorizedReader() throws Exception {
    AssetInventoryFilter filter = AssetInventoryFilter.fromParameters("SERVER");
    given(assetService.list(0, 25, filter))
        .willReturn(new AssetService.AssetPage(List.of(asset(UUID.randomUUID())), 0, 25, 1, false));

    mockMvc
        .perform(
            get("/api/v1/assets")
                .queryParam("assetType", "SERVER")
                .with(authentication(SentinelRole.ASSET_READ)))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.totalElements").value(1));

    verify(assetService).list(0, 25, filter);
  }

  @Test
  void combinesFiltersWithExistingPaginationAtTheHttpBoundary() throws Exception {
    AssetInventoryFilter filter =
        AssetInventoryFilter.fromParameters("SERVER", "ACTIVE", "critical host");
    Asset matching = asset(UUID.randomUUID());
    given(assetService.list(1, 1, filter))
        .willReturn(new AssetService.AssetPage(List.of(matching), 1, 1, 2, false));

    mockMvc
        .perform(
            get("/api/v1/assets")
                .queryParam("assetType", "SERVER")
                .queryParam("status", "ACTIVE")
                .queryParam("search", " critical host ")
                .queryParam("page", "1")
                .queryParam("size", "1")
                .with(authentication(SentinelRole.ASSET_READ)))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.page").value(1))
        .andExpect(jsonPath("$.size").value(1))
        .andExpect(jsonPath("$.totalElements").value(2))
        .andExpect(jsonPath("$.items[0].id").value(matching.id().toString()));

    verify(assetService).list(1, 1, filter);
  }

  @ParameterizedTest
  @ValueSource(strings = {"", "server", "UNKNOWN"})
  void rejectsEmptyUnsupportedAndCaseVariantAssetTypes(String assetType) throws Exception {
    mockMvc
        .perform(
            get("/api/v1/assets")
                .queryParam("assetType", assetType)
                .with(authentication(SentinelRole.ASSET_READ)))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.code").value("INVALID_PARAMETER"))
        .andExpect(jsonPath("$.errors[0].field").value("assetType"))
        .andExpect(jsonPath("$.errors[0].message").value("Unsupported asset type."))
        .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
        .andExpect(jsonPath("$.requestId").exists());

    verifyNoInteractions(assetService);
  }

  @ParameterizedTest
  @ValueSource(strings = {"ACTIVE", "INACTIVE"})
  void acceptsEachSupportedLifecycleStatus(String statusValue) throws Exception {
    AssetInventoryFilter filter = AssetInventoryFilter.fromParameters(null, statusValue);
    given(assetService.list(0, 25, filter))
        .willReturn(new AssetService.AssetPage(List.of(), 0, 25, 0, false));

    mockMvc
        .perform(
            get("/api/v1/assets")
                .queryParam("status", statusValue)
                .with(authentication(SentinelRole.ASSET_READ)))
        .andExpect(status().isOk());

    verify(assetService).list(0, 25, filter);
  }

  @ParameterizedTest
  @ValueSource(strings = {"", "active", "DELETED"})
  void rejectsEmptyUnsupportedAndCaseVariantStatuses(String statusValue) throws Exception {
    mockMvc
        .perform(
            get("/api/v1/assets")
                .queryParam("status", statusValue)
                .with(authentication(SentinelRole.ASSET_READ)))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.code").value("INVALID_PARAMETER"))
        .andExpect(jsonPath("$.errors[0].field").value("status"))
        .andExpect(jsonPath("$.requestId").exists());

    verifyNoInteractions(assetService);
  }

  @Test
  void trimsSearchBeforeCallingTheInventoryService() throws Exception {
    AssetInventoryFilter filter = AssetInventoryFilter.fromParameters(null, null, "Lab Server");
    given(assetService.list(0, 25, filter))
        .willReturn(new AssetService.AssetPage(List.of(), 0, 25, 0, false));

    mockMvc
        .perform(
            get("/api/v1/assets")
                .queryParam("search", "  Lab Server  ")
                .with(authentication(SentinelRole.ASSET_READ)))
        .andExpect(status().isOk());

    verify(assetService).list(0, 25, filter);
  }

  @Test
  void treatsBlankSearchAsOmitted() throws Exception {
    given(assetService.list(0, 25, AssetInventoryFilter.empty()))
        .willReturn(new AssetService.AssetPage(List.of(), 0, 25, 0, false));

    mockMvc
        .perform(
            get("/api/v1/assets")
                .queryParam("search", "   ")
                .with(authentication(SentinelRole.ASSET_READ)))
        .andExpect(status().isOk());

    verify(assetService).list(0, 25, AssetInventoryFilter.empty());
  }

  @Test
  void rejectsOversizedSearchWithoutEchoingSubmittedText() throws Exception {
    String search =
        "TEST_ONLY_REQUEST_VALUE_MARKER_" + "x".repeat(AssetInventoryFilter.MAX_SEARCH_LENGTH + 1);
    String requestId = "cc8358d4-3f48-46a2-bce0-a8a3cf607a6a";

    mockMvc
        .perform(
            get("/api/v1/assets")
                .queryParam("search", search)
                .header(RequestIdFilter.HEADER_NAME, requestId)
                .with(authentication(SentinelRole.ASSET_READ)))
        .andExpect(status().isBadRequest())
        .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
        .andExpect(header().string(RequestIdFilter.HEADER_NAME, requestId))
        .andExpect(
            content()
                .json(
                    "{\"instance\":\"/api/v1/assets\",\"title\":\"Invalid asset filter\","
                        + "\"status\":400,\"detail\":\"One or more asset filter values are "
                        + "invalid.\",\"code\":\"INVALID_PARAMETER\",\"requestId\":\""
                        + requestId
                        + "\",\"errors\":[{\"field\":\"search\",\"message\":\"Must not exceed "
                        + "128 Unicode code points.\"}]}",
                    true))
        .andExpect(
            content()
                .string(
                    org.hamcrest.Matchers.not(
                        org.hamcrest.Matchers.containsString("TEST_ONLY_REQUEST_VALUE_MARKER"))));

    verifyNoInteractions(assetService);
  }

  @Test
  void rejectsNonNumericPageWithTheStableParameterError() throws Exception {
    mockMvc
        .perform(
            get("/api/v1/assets")
                .queryParam("page", "first")
                .with(authentication(SentinelRole.ASSET_READ)))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.code").value("INVALID_PARAMETER"))
        .andExpect(jsonPath("$.errors[0].field").value("page"))
        .andExpect(jsonPath("$.requestId").exists());

    verifyNoInteractions(assetService);
  }

  @ParameterizedTest
  @CsvSource({"-1, 10, page", "1001, 10, page", "0, 0, size", "0, 101, size"})
  void rejectsPaginationOutsideDocumentedBounds(int page, int size, String invalidField)
      throws Exception {
    mockMvc
        .perform(
            get("/api/v1/assets")
                .queryParam("page", Integer.toString(page))
                .queryParam("size", Integer.toString(size))
                .with(authentication(SentinelRole.ASSET_READ)))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.code").value("VALIDATION_FAILED"))
        .andExpect(jsonPath("$.errors[0].field").value(invalidField))
        .andExpect(jsonPath("$.errors[0].message").exists())
        .andExpect(jsonPath("$.requestId").exists());

    verifyNoInteractions(assetService);
  }

  @Test
  void rejectsMalformedAssetUuidWithTheStableParameterError() throws Exception {
    mockMvc
        .perform(get("/api/v1/assets/not-a-uuid").with(authentication(SentinelRole.ASSET_READ)))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.code").value("INVALID_PARAMETER"))
        .andExpect(jsonPath("$.errors[0].field").value("assetId"))
        .andExpect(jsonPath("$.requestId").exists());

    verifyNoInteractions(assetService);
  }

  @Test
  void administratorCanRegisterAssetWithResolvedActor() throws Exception {
    Instant now = Instant.parse("2026-12-08T17:00:00Z");
    Asset asset =
        new Asset(
            UUID.randomUUID(), "Test server", AssetType.SERVER, null, AssetStatus.ACTIVE, now, now);
    given(assetService.register("Test server", AssetType.SERVER, null, actorId)).willReturn(asset);

    mockMvc
        .perform(
            post("/api/v1/assets")
                .with(authentication(SentinelRole.ASSET_MANAGE))
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"name\":\"Test server\",\"assetType\":\"SERVER\"}"))
        .andExpect(status().isCreated())
        .andExpect(jsonPath("$.id").value(asset.id().toString()))
        .andExpect(jsonPath("$.status").value("ACTIVE"));

    verify(assetService).register("Test server", AssetType.SERVER, null, actorId);
  }

  @Test
  void acceptsMaximumUnicodeCodePointLengthsAtTheHttpBoundary() throws Exception {
    String name = "😀".repeat(128);
    String description = "🛰".repeat(1000);
    Instant now = Instant.parse("2026-12-08T17:00:00Z");
    Asset asset =
        new Asset(
            UUID.randomUUID(), name, AssetType.SERVER, description, AssetStatus.ACTIVE, now, now);
    given(assetService.register(name, AssetType.SERVER, description, actorId)).willReturn(asset);
    String requestBody =
        "{\"name\":\""
            + name
            + "\",\"assetType\":\"SERVER\",\"description\":\""
            + description
            + "\"}";

    mockMvc
        .perform(
            post("/api/v1/assets")
                .with(authentication(SentinelRole.ASSET_MANAGE))
                .contentType(MediaType.APPLICATION_JSON)
                .content(requestBody))
        .andExpect(status().isCreated())
        .andExpect(jsonPath("$.id").value(asset.id().toString()));

    verify(assetService).register(name, AssetType.SERVER, description, actorId);
  }

  @Test
  void rejectsAssetNameAboveUnicodeCodePointLimitBeforeServiceCall() throws Exception {
    mockMvc
        .perform(
            post("/api/v1/assets")
                .with(authentication(SentinelRole.ASSET_MANAGE))
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"name\":\"" + "😀".repeat(129) + "\",\"assetType\":\"SERVER\"}"))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.code").value("VALIDATION_FAILED"));

    verifyNoInteractions(assetService);
  }

  @Test
  void rejectsAssetDescriptionAboveUnicodeCodePointLimitBeforeServiceCall() throws Exception {
    mockMvc
        .perform(
            post("/api/v1/assets")
                .with(authentication(SentinelRole.ASSET_MANAGE))
                .contentType(MediaType.APPLICATION_JSON)
                .content(
                    "{\"name\":\"Server\",\"assetType\":\"SERVER\",\"description\":\""
                        + "🛰".repeat(1001)
                        + "\"}"))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.code").value("VALIDATION_FAILED"));

    verifyNoInteractions(assetService);
  }

  @Test
  void administratorCanReplaceEditableFieldsOfAnActiveAsset() throws Exception {
    UUID assetId = UUID.randomUUID();
    given(
            assetService.update(
                assetId, "Updated server", AssetType.APPLICATION, "Test app", actorId))
        .willReturn(
            asset(
                assetId, "Updated server", AssetType.APPLICATION, "Test app", AssetStatus.ACTIVE));

    mockMvc
        .perform(
            put("/api/v1/assets/{assetId}", assetId)
                .with(authentication(SentinelRole.ASSET_MANAGE))
                .contentType(MediaType.APPLICATION_JSON)
                .content(
                    "{\"name\":\"Updated server\",\"assetType\":\"APPLICATION\",\"description\":\"Test app\"}"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.name").value("Updated server"))
        .andExpect(jsonPath("$.assetType").value("APPLICATION"))
        .andExpect(jsonPath("$.description").value("Test app"));

    verify(assetService)
        .update(assetId, "Updated server", AssetType.APPLICATION, "Test app", actorId);
  }

  @Test
  void administratorCanDeactivateAssetWithResolvedActor() throws Exception {
    UUID assetId = UUID.randomUUID();
    given(assetService.deactivate(assetId, actorId))
        .willReturn(asset(assetId, "Test server", AssetType.SERVER, null, AssetStatus.INACTIVE));

    mockMvc
        .perform(
            post("/api/v1/assets/{assetId}/deactivate", assetId)
                .with(authentication(SentinelRole.ASSET_MANAGE)))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.id").value(assetId.toString()))
        .andExpect(jsonPath("$.status").value("INACTIVE"));

    verify(assetService).deactivate(assetId, actorId);
  }

  @Test
  void returnsNotFoundForAnUnknownAsset() throws Exception {
    UUID assetId = UUID.randomUUID();
    given(assetService.get(assetId)).willThrow(new AssetNotFoundException(assetId));

    mockMvc
        .perform(
            get("/api/v1/assets/{assetId}", assetId).with(authentication(SentinelRole.ASSET_READ)))
        .andExpect(status().isNotFound())
        .andExpect(jsonPath("$.code").value("ASSET_NOT_FOUND"));
  }

  @Test
  void returnsConflictForRepeatedDeactivation() throws Exception {
    UUID assetId = UUID.randomUUID();
    given(assetService.deactivate(assetId, actorId)).willThrow(new AssetStateConflictException());

    mockMvc
        .perform(
            post("/api/v1/assets/{assetId}/deactivate", assetId)
                .with(authentication(SentinelRole.ASSET_MANAGE)))
        .andExpect(status().isConflict())
        .andExpect(jsonPath("$.code").value("ASSET_STATE_CONFLICT"));
  }

  @Test
  void rejectsInvalidAssetInputBeforeServiceCall() throws Exception {
    mockMvc
        .perform(
            post("/api/v1/assets")
                .with(authentication(SentinelRole.ASSET_MANAGE))
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"name\":\" \"}"))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.code").value("VALIDATION_FAILED"));
  }

  @Test
  void acceptsNameAndDescriptionAtDocumentedMaximumLengths() throws Exception {
    String name = "n".repeat(128);
    String description = "d".repeat(1000);
    Instant now = Instant.parse("2026-12-08T17:00:00Z");
    Asset asset =
        new Asset(
            UUID.randomUUID(), name, AssetType.SERVER, description, AssetStatus.ACTIVE, now, now);
    given(assetService.register(name, AssetType.SERVER, description, actorId)).willReturn(asset);

    mockMvc
        .perform(
            post("/api/v1/assets")
                .with(authentication(SentinelRole.ASSET_MANAGE))
                .contentType(MediaType.APPLICATION_JSON)
                .content(
                    "{\"name\":\""
                        + name
                        + "\",\"assetType\":\"SERVER\",\"description\":\""
                        + description
                        + "\"}"))
        .andExpect(status().isCreated())
        .andExpect(jsonPath("$.name").value(name))
        .andExpect(jsonPath("$.description").value(description));
  }

  @Test
  void rejectsAssetFieldsAboveTheirDocumentedMaximumLengths() throws Exception {
    String name = "n".repeat(129);
    String description = "d".repeat(1001);

    mockMvc
        .perform(
            post("/api/v1/assets")
                .with(authentication(SentinelRole.ASSET_MANAGE))
                .contentType(MediaType.APPLICATION_JSON)
                .content(
                    "{\"name\":\""
                        + name
                        + "\",\"assetType\":\"SERVER\",\"description\":\""
                        + description
                        + "\"}"))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.code").value("VALIDATION_FAILED"));

    verifyNoInteractions(assetService);
  }

  @Test
  void rejectsAnUnknownAssetTypeAsMalformedInput() throws Exception {
    mockMvc
        .perform(
            post("/api/v1/assets")
                .with(authentication(SentinelRole.ASSET_MANAGE))
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"name\":\"Test server\",\"assetType\":\"UNKNOWN\"}"))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.code").value("MALFORMED_REQUEST"));

    verifyNoInteractions(assetService);
  }

  @Test
  void rejectsInvalidReplacementFieldsBeforeUpdating() throws Exception {
    UUID assetId = UUID.randomUUID();
    mockMvc
        .perform(
            put("/api/v1/assets/{assetId}", assetId)
                .with(authentication(SentinelRole.ASSET_MANAGE))
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"name\":\" \",\"assetType\":\"SERVER\"}"))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.code").value("VALIDATION_FAILED"));

    verifyNoInteractions(assetService);
  }

  @Test
  void rejectsControlCharactersInAssetNameAtTheBoundary() throws Exception {
    mockMvc
        .perform(
            post("/api/v1/assets")
                .with(authentication(SentinelRole.ASSET_MANAGE))
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"name\":\"bad\\nname\",\"assetType\":\"SERVER\"}"))
        .andExpect(status().isBadRequest());
  }

  @Test
  void rejectsUnknownRoleBeforeAssetRead() throws Exception {
    mockMvc
        .perform(get("/api/v1/assets").with(authentication("ROLE_UNKNOWN")))
        .andExpect(status().isForbidden());
  }

  @Test
  void rejectsUnknownRoleBeforeFilteredAssetRead() throws Exception {
    mockMvc
        .perform(
            get("/api/v1/assets")
                .queryParam("assetType", "SERVER")
                .queryParam("status", "INACTIVE")
                .queryParam("search", "synthetic")
                .with(authentication("ROLE_UNKNOWN")))
        .andExpect(status().isForbidden());

    verifyNoInteractions(assetService);
  }

  @Test
  void rejectsManagementAuthorityWithoutAnApplicationActor() throws Exception {
    var authentication =
        UsernamePasswordAuthenticationToken.authenticated(
            "unmapped-test-principal",
            null,
            Set.of(new SimpleGrantedAuthority(SentinelRole.ASSET_MANAGE)));

    mockMvc
        .perform(
            post("/api/v1/assets")
                .with(SecurityMockMvcRequestPostProcessors.authentication(authentication))
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"name\":\"Test server\",\"assetType\":\"SERVER\"}"))
        .andExpect(status().isForbidden())
        .andExpect(jsonPath("$.code").value("IDENTITY_NOT_MAPPED"));

    verifyNoInteractions(assetService);
  }

  private RequestPostProcessor authentication(String authority) {
    var auth =
        UsernamePasswordAuthenticationToken.authenticated(
            new SentinelPrincipal(
                actorId,
                new ExternalSubject(URI.create("https://identity.example.test"), "test-subject")),
            null,
            Set.of(new SimpleGrantedAuthority(authority)));
    return SecurityMockMvcRequestPostProcessors.authentication(auth);
  }

  private static Asset asset(UUID assetId) {
    return asset(assetId, "Test server", AssetType.SERVER, null, AssetStatus.ACTIVE);
  }

  private static Asset asset(
      UUID assetId, String name, AssetType type, String description, AssetStatus status) {
    Instant now = Instant.parse("2026-12-08T17:00:00Z");
    return new Asset(assetId, name, type, description, status, now, now);
  }

  @Configuration(proxyBeanMethods = false)
  @EnableConfigurationProperties(SentinelProperties.class)
  static class PropertiesConfiguration {}
}
