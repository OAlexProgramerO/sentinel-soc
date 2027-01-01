package io.sentinel.soc;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import io.sentinel.soc.asset.application.AssetInventoryFilter;
import io.sentinel.soc.asset.application.AssetService;
import io.sentinel.soc.asset.application.port.AssetRepository;
import io.sentinel.soc.asset.domain.Asset;
import io.sentinel.soc.asset.domain.AssetStateConflictException;
import io.sentinel.soc.asset.domain.AssetStatus;
import io.sentinel.soc.asset.domain.AssetType;
import io.sentinel.soc.audit.application.AssetAuditAction;
import io.sentinel.soc.audit.application.AssetAuditEntry;
import io.sentinel.soc.audit.infrastructure.JdbcAssetAuditRepository;
import io.sentinel.soc.identity.application.ActorIdentityService;
import io.sentinel.soc.identity.application.ExternalSubject;
import io.sentinel.soc.identity.application.SentinelRole;
import io.sentinel.soc.shared.security.SentinelPrincipal;
import io.sentinel.soc.shared.security.SentinelRoleMapper;
import java.net.URI;
import java.sql.SQLException;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.UUID;
import org.assertj.core.api.ThrowableAssert.ThrowingCallable;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.dao.DataAccessException;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Testcontainers(disabledWithoutDocker = true)
class FoundationPostgresIntegrationTest {

  @Container
  static final PostgreSQLContainer<?> POSTGRES =
      new PostgreSQLContainer<>("postgres:17-alpine").withInitScript("db/test-init.sql");

  @Autowired private JdbcTemplate jdbcTemplate;

  @Autowired private Flyway flyway;

  @Autowired private MockMvc mockMvc;

  @Autowired private ActorIdentityService actorIdentityService;

  @Autowired private AssetService assetService;

  @Autowired private AssetRepository assetRepository;

  @Autowired private JdbcAssetAuditRepository auditEntryRepository;

  @DynamicPropertySource
  static void configureDatabase(DynamicPropertyRegistry registry) {
    registry.add("spring.datasource.url", POSTGRES::getJdbcUrl);
    registry.add("spring.datasource.username", () -> "sentinel_app");
    registry.add("spring.datasource.password", () -> "sentinel_app_test");
    registry.add("spring.flyway.url", POSTGRES::getJdbcUrl);
    registry.add("spring.flyway.user", () -> "sentinel_migrator");
    registry.add("spring.flyway.password", () -> "sentinel_migrator_test");
  }

  @Test
  void startsWithTheExpectedPostgresSchemaAndAppliedMigration() {
    Boolean schemaExists =
        jdbcTemplate.queryForObject(
            "SELECT EXISTS (SELECT 1 FROM pg_namespace WHERE nspname = 'sentinel')", Boolean.class);

    assertThat(schemaExists).isTrue();
    assertThat(flyway.info().current().getVersion().getVersion()).isEqualTo("3");
    assertThat(
            jdbcTemplate.queryForObject(
                "SELECT to_regclass('sentinel.assets') IS NOT NULL", Boolean.class))
        .isTrue();
    assertThat(
            jdbcTemplate.queryForObject(
                "SELECT to_regclass('sentinel.audit_entries') IS NOT NULL", Boolean.class))
        .isTrue();
  }

  @Test
  void indexesTheAssetPageSortAndReturnsStableIdTieOrdering() {
    String indexDefinition =
        jdbcTemplate.queryForObject(
            "SELECT indexdef FROM pg_indexes WHERE schemaname = 'sentinel' AND indexname = ?",
            String.class,
            "idx_assets_created_id_page");
    assertThat(indexDefinition).contains("(created_at DESC, id)");

    Instant sameFutureTimestamp = Instant.now().plusSeconds(3600);
    UUID largerId = UUID.fromString("ffffffff-ffff-ffff-ffff-ffffffffffff");
    UUID smallerId = UUID.fromString("00000000-0000-0000-0000-000000000001");
    assetRepository.insert(
        new Asset(
            largerId,
            "Sort test large ID",
            AssetType.SERVER,
            null,
            AssetStatus.ACTIVE,
            sameFutureTimestamp,
            sameFutureTimestamp));
    assetRepository.insert(
        new Asset(
            smallerId,
            "Sort test small ID",
            AssetType.SERVER,
            null,
            AssetStatus.ACTIVE,
            sameFutureTimestamp,
            sameFutureTimestamp));

    assertThat(assetRepository.findPage(2, 0, AssetInventoryFilter.empty()))
        .extracting(Asset::id)
        .containsExactly(smallerId, largerId);
  }

  @Test
  void filtersPersistedInventoryBeforePaginationAndReportsExactCounts() throws Exception {
    String marker = "v022-inventory-" + UUID.randomUUID();
    Instant start = Instant.now().plusSeconds(120);
    Asset activeServerOlder =
        inventoryAsset(marker + "-server-older", AssetType.SERVER, AssetStatus.ACTIVE, start);
    Asset inactiveServer =
        inventoryAsset(
            marker + "-server-inactive",
            AssetType.SERVER,
            AssetStatus.INACTIVE,
            start.plusSeconds(1));
    Asset activeServerNewer =
        inventoryAsset(
            marker + "-server-newer", AssetType.SERVER, AssetStatus.ACTIVE, start.plusSeconds(2));
    Asset activeWorkstation =
        inventoryAsset(
            marker + "-workstation",
            AssetType.WORKSTATION,
            AssetStatus.ACTIVE,
            start.plusSeconds(3));
    for (Asset asset :
        List.of(activeServerOlder, inactiveServer, activeServerNewer, activeWorkstation)) {
      assetRepository.insert(asset);
    }

    ExternalSubject subject =
        new ExternalSubject(
            URI.create("https://identity.example.test"), "inventory-reader-" + UUID.randomUUID());
    var authentication =
        UsernamePasswordAuthenticationToken.authenticated(
            new SentinelPrincipal(UUID.randomUUID(), subject),
            null,
            new SentinelRoleMapper()
                .map(List.of(new SimpleGrantedAuthority(SentinelRole.ANALYST.authority()))));
    var trustedReader = SecurityMockMvcRequestPostProcessors.authentication(authentication);

    mockMvc
        .perform(
            get("/api/v1/assets")
                .queryParam("assetType", "SERVER")
                .queryParam("status", "ACTIVE")
                .queryParam("search", "  " + marker.toUpperCase() + "  ")
                .queryParam("page", "0")
                .queryParam("size", "1")
                .with(trustedReader))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.totalElements").value(2))
        .andExpect(jsonPath("$.hasNext").value(true))
        .andExpect(jsonPath("$.items.length()").value(1))
        .andExpect(jsonPath("$.items[0].id").value(activeServerNewer.id().toString()));

    mockMvc
        .perform(
            get("/api/v1/assets")
                .queryParam("assetType", "SERVER")
                .queryParam("status", "ACTIVE")
                .queryParam("search", marker)
                .queryParam("page", "1")
                .queryParam("size", "1")
                .with(trustedReader))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.totalElements").value(2))
        .andExpect(jsonPath("$.hasNext").value(false))
        .andExpect(jsonPath("$.items[0].id").value(activeServerOlder.id().toString()));

    mockMvc
        .perform(
            get("/api/v1/assets")
                .queryParam("assetType", "SERVER")
                .queryParam("status", "INACTIVE")
                .queryParam("search", marker)
                .with(trustedReader))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.totalElements").value(1))
        .andExpect(jsonPath("$.items[0].id").value(inactiveServer.id().toString()));

    mockMvc
        .perform(
            get("/api/v1/assets")
                .queryParam("assetType", "WORKSTATION")
                .queryParam("status", "ACTIVE")
                .queryParam("search", "   ")
                .with(trustedReader))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.totalElements").value(1))
        .andExpect(jsonPath("$.items[0].id").value(activeWorkstation.id().toString()));

    mockMvc
        .perform(
            get("/api/v1/assets")
                .queryParam("assetType", "SERVER")
                .queryParam("status", "ACTIVE")
                .queryParam("search", marker + "%' OR 1=1 --")
                .with(trustedReader))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.totalElements").value(0))
        .andExpect(jsonPath("$.items").isEmpty());

    mockMvc
        .perform(
            get("/api/v1/assets")
                .queryParam("assetType", "SERVER")
                .queryParam("status", "ACTIVE")
                .queryParam("search", marker + "-missing")
                .queryParam("page", "1000")
                .queryParam("size", "100")
                .with(trustedReader))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.page").value(1000))
        .andExpect(jsonPath("$.size").value(100))
        .andExpect(jsonPath("$.totalElements").value(0))
        .andExpect(jsonPath("$.hasNext").value(false))
        .andExpect(jsonPath("$.items").isEmpty());
  }

  @Test
  void activeAndInactiveInventoryFiltersFollowThePersistedLifecycleTransition() throws Exception {
    UUID actorId =
        actorIdentityService.resolveActorId(
            new ExternalSubject(
                URI.create("https://identity.example.test"), "asset-status-transition"));
    Asset registered =
        assetService.register("Status transition fixture", AssetType.SERVER, null, actorId);
    var reader = authenticatedReader("asset-status-filter-reader");

    String activeBeforeDeactivation =
        mockMvc
            .perform(get("/api/v1/assets").queryParam("status", "ACTIVE").with(reader))
            .andExpect(status().isOk())
            .andReturn()
            .getResponse()
            .getContentAsString();
    assertThat(JsonPath.<List<String>>read(activeBeforeDeactivation, "$.items[*].id"))
        .contains(registered.id().toString());

    assetService.deactivate(registered.id(), actorId);

    String activeAfterDeactivation =
        mockMvc
            .perform(get("/api/v1/assets").queryParam("status", "ACTIVE").with(reader))
            .andExpect(status().isOk())
            .andReturn()
            .getResponse()
            .getContentAsString();
    String inactiveAfterDeactivation =
        mockMvc
            .perform(get("/api/v1/assets").queryParam("status", "INACTIVE").with(reader))
            .andExpect(status().isOk())
            .andReturn()
            .getResponse()
            .getContentAsString();

    assertThat(JsonPath.<List<String>>read(activeAfterDeactivation, "$.items[*].id"))
        .doesNotContain(registered.id().toString());
    assertThat(JsonPath.<List<String>>read(inactiveAfterDeactivation, "$.items[*].id"))
        .contains(registered.id().toString());
  }

  private static Asset inventoryAsset(
      String name, AssetType type, AssetStatus status, Instant createdAt) {
    return new Asset(UUID.randomUUID(), name, type, null, status, createdAt, createdAt);
  }

  @Test
  void verifiesTheApplicationDatabaseConnection() {
    assertThat(jdbcTemplate.queryForObject("SELECT 1", Integer.class)).isEqualTo(1);
  }

  @Test
  void mapsAnIssuerQualifiedSubjectToAStableInternalActorId() {
    ExternalSubject subject =
        new ExternalSubject(URI.create("https://identity.example.test"), "synthetic-subject-1");

    UUID first = actorIdentityService.resolveActorId(subject);
    UUID second = actorIdentityService.resolveActorId(subject);
    UUID otherIssuer =
        actorIdentityService.resolveActorId(
            new ExternalSubject(URI.create("https://other.example.test"), "synthetic-subject-1"));

    assertThat(first).isEqualTo(second);
    assertThat(first).isNotEqualTo(otherIssuer);
    assertThat(
            jdbcTemplate.queryForObject(
                """
                SELECT count(*) FROM sentinel.actors
                WHERE (issuer = ? AND subject = ?) OR (issuer = ? AND subject = ?)
                """,
                Long.class,
                "https://identity.example.test",
                "synthetic-subject-1",
                "https://other.example.test",
                "synthetic-subject-1"))
        .isEqualTo(2L);
  }

  @Test
  void grantsTheRuntimeRoleReadAndAppendOnlyAuditAccess() {
    assertThat(hasAuditPrivilege("SELECT")).isTrue();
    assertThat(hasAuditPrivilege("INSERT")).isTrue();
    assertThat(hasAuditPrivilege("UPDATE")).isFalse();
    assertThat(hasAuditPrivilege("DELETE")).isFalse();
    assertThat(hasAuditPrivilege("TRUNCATE")).isFalse();
  }

  private boolean hasAuditPrivilege(String privilege) {
    return jdbcTemplate.queryForObject(
        "SELECT has_table_privilege(current_user, 'sentinel.audit_entries', ?)",
        Boolean.class,
        privilege);
  }

  @Test
  void runtimeRoleCannotUpdateDeleteOrTruncatePersistedAuditEntries() {
    UUID actorId =
        actorIdentityService.resolveActorId(
            new ExternalSubject(
                URI.create("https://identity.example.test"),
                "append-only-permission-" + UUID.randomUUID()));
    Asset registered =
        assetService.register("Append-only permission fixture", AssetType.SERVER, null, actorId);
    AssetAuditEntry auditEntry =
        auditEntryRepository.findPageByAssetId(registered.id(), 1, 0).getFirst();

    assertThat(jdbcTemplate.queryForObject("SELECT current_user", String.class))
        .isEqualTo("sentinel_app");
    assertThat(
            jdbcTemplate.queryForObject(
                "SELECT pg_has_role(current_user, 'sentinel_runtime', 'member')", Boolean.class))
        .isTrue();

    assertPermissionDenied(() ->
        jdbcTemplate.update(
            """
            UPDATE sentinel.audit_entries
            SET occurred_at = occurred_at + INTERVAL '1 second'
            WHERE id = ?
            """,
            auditEntry.id()));
    assertPermissionDenied(() ->
        jdbcTemplate.update("DELETE FROM sentinel.audit_entries WHERE id = ?", auditEntry.id()));
    assertPermissionDenied(() -> jdbcTemplate.execute("TRUNCATE TABLE sentinel.audit_entries"));

    assertThat(auditEntryRepository.findById(auditEntry.id())).contains(auditEntry);
  }

  private void assertPermissionDenied(ThrowingCallable operation) {
    assertThatThrownBy(operation)
        .isInstanceOf(DataAccessException.class)
        .hasRootCauseInstanceOf(SQLException.class)
        .rootCause()
        .satisfies(cause -> assertThat(((SQLException) cause).getSQLState()).isEqualTo("42501"));
  }

  @Test
  void persistsAndAuditsTheCompleteAssetLifecycle() {
    UUID actorId =
        actorIdentityService.resolveActorId(
            new ExternalSubject(URI.create("https://identity.example.test"), "asset-admin-1"));
    Asset registered =
        assetService.register("Synthetic workstation", AssetType.WORKSTATION, "Lab asset", actorId);

    Asset updated =
        assetService.update(
            registered.id(), "Updated workstation", AssetType.SERVER, null, actorId);
    Asset deactivated = assetService.deactivate(registered.id(), actorId);

    assertThat(updated.name()).isEqualTo("Updated workstation");
    assertThat(updated.type()).isEqualTo(AssetType.SERVER);
    assertThat(updated.description()).isNull();
    assertThat(deactivated.status().name()).isEqualTo("INACTIVE");
    assertThat(
            jdbcTemplate.queryForObject(
                "SELECT count(*) FROM sentinel.audit_entries WHERE target_id = ? AND outcome = 'SUCCESS'",
                Long.class,
                registered.id()))
        .isEqualTo(3L);
    assertThat(
            jdbcTemplate.queryForObject(
                "SELECT count(*) FROM sentinel.audit_entries WHERE target_id = ? AND actor_id = ?",
                Long.class,
                registered.id(),
                actorId))
        .isEqualTo(3L);
  }

  @Test
  void queriesSafeAssetAuditProjectionInChronologicalOrderWithStableTies() {
    UUID actorId =
        actorIdentityService.resolveActorId(
            new ExternalSubject(URI.create("https://identity.example.test"), "audit-query-actor"));
    Instant assetTime = Instant.parse("2026-12-11T12:00:00Z");
    UUID assetId = UUID.randomUUID();
    assetRepository.insert(
        new Asset(
            assetId,
            "Audit history fixture",
            AssetType.SERVER,
            null,
            AssetStatus.ACTIVE,
            assetTime,
            assetTime));

    UUID laterId = UUID.fromString("ffffffff-ffff-ffff-ffff-fffffffffff0");
    UUID tiedLargerId = UUID.fromString("ffffffff-ffff-ffff-ffff-fffffffffff2");
    UUID tiedSmallerId = UUID.fromString("ffffffff-ffff-ffff-ffff-fffffffffff1");
    Instant earlier = Instant.parse("2026-12-11T12:01:00Z");
    Instant later = Instant.parse("2026-12-11T12:02:00Z");
    insertAuditEntry(laterId, actorId, assetId, AssetAuditAction.ASSET_DEACTIVATED, later);
    insertAuditEntry(tiedLargerId, actorId, assetId, AssetAuditAction.ASSET_UPDATED, earlier);
    insertAuditEntry(tiedSmallerId, actorId, assetId, AssetAuditAction.ASSET_REGISTERED, earlier);

    List<AssetAuditEntry> page = auditEntryRepository.findPageByAssetId(assetId, 2, 0);

    assertThat(page)
        .containsExactly(
            new AssetAuditEntry(tiedSmallerId, assetId, AssetAuditAction.ASSET_REGISTERED, earlier),
            new AssetAuditEntry(tiedLargerId, assetId, AssetAuditAction.ASSET_UPDATED, earlier));
    assertThat(auditEntryRepository.countByAssetId(assetId)).isEqualTo(3);
  }

  @Test
  void findsAnAssetAuditEventByItsExistingPrimaryKey() {
    UUID actorId =
        actorIdentityService.resolveActorId(
            new ExternalSubject(
                URI.create("https://identity.example.test"), "audit-detail-reader"));
    UUID assetId = UUID.randomUUID();
    UUID eventId = UUID.randomUUID();
    Instant occurredAt = Instant.parse("2026-12-11T12:00:00Z");
    assetRepository.insert(
        new Asset(
            assetId,
            "Audit detail fixture",
            AssetType.SERVER,
            null,
            AssetStatus.ACTIVE,
            occurredAt,
            occurredAt));
    insertAuditEntry(eventId, actorId, assetId, AssetAuditAction.ASSET_UPDATED, occurredAt);

    assertThat(auditEntryRepository.findById(eventId))
        .contains(
            new AssetAuditEntry(eventId, assetId, AssetAuditAction.ASSET_UPDATED, occurredAt));
    assertThat(auditEntryRepository.findById(UUID.randomUUID())).isEmpty();
  }

  @Test
  void servesAssetAuditEventDetailsFromPostgresAndReturns404ForAnUnknownId() throws Exception {
    ExternalSubject subject =
        new ExternalSubject(URI.create("https://identity.example.test"), "audit-event-detail-http");
    UUID actorId = actorIdentityService.resolveActorId(subject);
    UUID assetId = UUID.randomUUID();
    UUID eventId = UUID.randomUUID();
    Instant occurredAt = Instant.parse("2026-12-11T12:00:00Z");
    assetRepository.insert(
        new Asset(
            assetId,
            "HTTP audit event detail fixture",
            AssetType.SERVER,
            null,
            AssetStatus.ACTIVE,
            occurredAt,
            occurredAt));
    insertAuditEntry(eventId, actorId, assetId, AssetAuditAction.ASSET_UPDATED, occurredAt);

    mockMvc
        .perform(
            get("/api/v1/assets/audit-events/{eventId}", eventId)
                .with(authenticatedReader("audit-event-detail-http")))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.id").value(eventId.toString()))
        .andExpect(jsonPath("$.assetId").value(assetId.toString()))
        .andExpect(jsonPath("$.action").value("ASSET_UPDATED"))
        .andExpect(jsonPath("$.occurredAt").value("2026-12-11T12:00:00Z"))
        .andExpect(jsonPath("$.actorId").doesNotExist())
        .andExpect(jsonPath("$.outcome").doesNotExist());

    mockMvc
        .perform(
            get("/api/v1/assets/audit-events/{eventId}", UUID.randomUUID())
                .with(authenticatedReader("audit-event-detail-http")))
        .andExpect(status().isNotFound())
        .andExpect(jsonPath("$.code").value("AUDIT_EVENT_NOT_FOUND"));
  }

  @Test
  void returnsEmptyPageAndZeroCountForAssetWithoutAuditEntries() {
    Instant now = Instant.parse("2026-12-11T12:00:00Z");
    UUID assetId = UUID.randomUUID();
    assetRepository.insert(
        new Asset(
            assetId, "Empty audit fixture", AssetType.SERVER, null, AssetStatus.ACTIVE, now, now));
    assertThat(auditEntryRepository.findPageByAssetId(assetId, 10, 0)).isEmpty();
    assertThat(auditEntryRepository.countByAssetId(assetId)).isZero();
  }

  @Test
  void servesChronologicalAuditHistoryPagesThroughTheAuthorizedHttpApi() throws Exception {
    ExternalSubject subject =
        new ExternalSubject(
            URI.create("https://identity.example.test"), "audit-history-http-reader");
    UUID actorId = actorIdentityService.resolveActorId(subject);
    var authentication =
        UsernamePasswordAuthenticationToken.authenticated(
            new SentinelPrincipal(actorId, subject),
            null,
            new SentinelRoleMapper()
                .map(List.of(new SimpleGrantedAuthority(SentinelRole.ANALYST.authority()))));
    var readActor = SecurityMockMvcRequestPostProcessors.authentication(authentication);
    Instant now = Instant.parse("2026-12-11T12:00:00Z");
    UUID assetId = UUID.randomUUID();
    assetRepository.insert(
        new Asset(
            assetId,
            "HTTP audit history fixture",
            AssetType.SERVER,
            null,
            AssetStatus.ACTIVE,
            now,
            now));

    UUID tiedLargerId = UUID.fromString("eeeeeeee-eeee-eeee-eeee-eeeeeeeeeee2");
    UUID tiedSmallerId = UUID.fromString("eeeeeeee-eeee-eeee-eeee-eeeeeeeeeee1");
    UUID laterId = UUID.fromString("eeeeeeee-eeee-eeee-eeee-eeeeeeeeeee0");
    Instant firstTime = Instant.parse("2026-12-11T12:01:00Z");
    Instant secondTime = Instant.parse("2026-12-11T12:02:00Z");
    insertAuditEntry(laterId, actorId, assetId, AssetAuditAction.ASSET_DEACTIVATED, secondTime);
    insertAuditEntry(tiedLargerId, actorId, assetId, AssetAuditAction.ASSET_UPDATED, firstTime);
    insertAuditEntry(tiedSmallerId, actorId, assetId, AssetAuditAction.ASSET_REGISTERED, firstTime);

    mockMvc
        .perform(
            get("/api/v1/assets/{assetId}/audit-history", assetId)
                .with(readActor)
                .queryParam("page", "0")
                .queryParam("size", "1"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.items.length()").value(1))
        .andExpect(jsonPath("$.items[0].action").value("ASSET_REGISTERED"))
        .andExpect(jsonPath("$.items[0].occurredAt").value("2026-12-11T12:01:00Z"))
        .andExpect(jsonPath("$.items[0].actorId").doesNotExist())
        .andExpect(jsonPath("$.items[0].id").doesNotExist())
        .andExpect(jsonPath("$.items[0].targetId").doesNotExist())
        .andExpect(jsonPath("$.items[0].outcome").doesNotExist())
        .andExpect(jsonPath("$.page").value(0))
        .andExpect(jsonPath("$.size").value(1))
        .andExpect(jsonPath("$.totalElements").value(3))
        .andExpect(jsonPath("$.hasNext").value(true));

    mockMvc
        .perform(
            get("/api/v1/assets/{assetId}/audit-history", assetId)
                .with(readActor)
                .queryParam("page", "1")
                .queryParam("size", "1"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.items.length()").value(1))
        .andExpect(jsonPath("$.items[0].action").value("ASSET_UPDATED"))
        .andExpect(jsonPath("$.items[0].occurredAt").value("2026-12-11T12:01:00Z"))
        .andExpect(jsonPath("$.totalElements").value(3))
        .andExpect(jsonPath("$.hasNext").value(true));

    mockMvc
        .perform(
            get("/api/v1/assets/{assetId}/audit-history", assetId)
                .with(readActor)
                .queryParam("page", "2")
                .queryParam("size", "1"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.items.length()").value(1))
        .andExpect(jsonPath("$.items[0].action").value("ASSET_DEACTIVATED"))
        .andExpect(jsonPath("$.items[0].occurredAt").value("2026-12-11T12:02:00Z"))
        .andExpect(jsonPath("$.totalElements").value(3))
        .andExpect(jsonPath("$.hasNext").value(false));

    mockMvc
        .perform(
            get("/api/v1/assets/{assetId}/audit-history", assetId)
                .with(readActor)
                .queryParam("eventType", "ASSET_UPDATED"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.items.length()").value(1))
        .andExpect(jsonPath("$.items[0].action").value("ASSET_UPDATED"))
        .andExpect(jsonPath("$.totalElements").value(1))
        .andExpect(jsonPath("$.hasNext").value(false));

    mockMvc
        .perform(
            get("/api/v1/assets/{assetId}/audit-history", assetId)
                .with(readActor)
                .queryParam("from", "2026-12-11T12:01:00Z"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.items.length()").value(3))
        .andExpect(jsonPath("$.items[0].action").value("ASSET_REGISTERED"))
        .andExpect(jsonPath("$.totalElements").value(3));

    mockMvc
        .perform(
            get("/api/v1/assets/{assetId}/audit-history", assetId)
                .with(readActor)
                .queryParam("to", "2026-12-11T12:01:00Z"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.items.length()").value(2))
        .andExpect(jsonPath("$.items[0].action").value("ASSET_REGISTERED"))
        .andExpect(jsonPath("$.items[1].action").value("ASSET_UPDATED"))
        .andExpect(jsonPath("$.totalElements").value(2));

    mockMvc
        .perform(
            get("/api/v1/assets/{assetId}/audit-history", assetId)
                .with(readActor)
                .queryParam("eventType", "ASSET_UPDATED")
                .queryParam("from", "2026-12-11T12:01:00Z")
                .queryParam("to", "2026-12-11T12:01:00Z"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.items.length()").value(1))
        .andExpect(jsonPath("$.items[0].action").value("ASSET_UPDATED"))
        .andExpect(jsonPath("$.items[0].occurredAt").value("2026-12-11T12:01:00Z"))
        .andExpect(jsonPath("$.totalElements").value(1))
        .andExpect(jsonPath("$.hasNext").value(false));
  }

  private void insertAuditEntry(
      UUID entryId, UUID actorId, UUID assetId, AssetAuditAction action, Instant occurredAt) {
    jdbcTemplate.update(
        """
        INSERT INTO sentinel.audit_entries
            (id, actor_id, action, target_type, target_id, outcome, occurred_at)
        VALUES (?, ?, ?, 'ASSET', ?, 'SUCCESS', ?)
        """,
        entryId,
        actorId,
        action.name(),
        assetId,
        OffsetDateTime.ofInstant(occurredAt, ZoneOffset.UTC));
  }

  @Test
  void returnsAssetNotFoundThroughThePostgresBackedHistoryEndpoint() throws Exception {
    mockMvc
        .perform(
            get("/api/v1/assets/{assetId}/audit-history", UUID.randomUUID())
                .with(authenticatedReader("audit-history-missing-reader")))
        .andExpect(status().isNotFound())
        .andExpect(jsonPath("$.code").value("ASSET_NOT_FOUND"))
        .andExpect(jsonPath("$.detail").value("The requested asset does not exist."));
  }

  @Test
  void returnsEmptyHistoryForAnExistingPostgresAssetWithoutAuditRows() throws Exception {
    Instant now = Instant.now();
    UUID assetId = UUID.randomUUID();
    assetRepository.insert(
        new Asset(
            assetId,
            "PostgreSQL empty history fixture",
            AssetType.SERVER,
            null,
            AssetStatus.ACTIVE,
            now,
            now));

    mockMvc
        .perform(
            get("/api/v1/assets/{assetId}/audit-history", assetId)
                .with(authenticatedReader("audit-history-empty-reader")))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.items").isEmpty())
        .andExpect(jsonPath("$.totalElements").value(0))
        .andExpect(jsonPath("$.hasNext").value(false));
  }

  private RequestPostProcessor authenticatedReader(String subjectValue) {
    ExternalSubject subject =
        new ExternalSubject(URI.create("https://identity.example.test"), subjectValue);
    UUID actorId = actorIdentityService.resolveActorId(subject);
    var authentication =
        UsernamePasswordAuthenticationToken.authenticated(
            new SentinelPrincipal(actorId, subject),
            null,
            new SentinelRoleMapper()
                .map(List.of(new SimpleGrantedAuthority(SentinelRole.ANALYST.authority()))));
    return SecurityMockMvcRequestPostProcessors.authentication(authentication);
  }

  @Test
  void completesAndAuditsTheAssetLifecycleThroughTheHttpApi() throws Exception {
    ExternalSubject subject =
        new ExternalSubject(URI.create("https://identity.example.test"), "http-api-asset-actor");
    UUID actorId = actorIdentityService.resolveActorId(subject);
    var authentication =
        UsernamePasswordAuthenticationToken.authenticated(
            new SentinelPrincipal(actorId, subject),
            null,
            new SentinelRoleMapper()
                .map(List.of(new SimpleGrantedAuthority(SentinelRole.ADMINISTRATOR.authority()))));
    var trustedActor = SecurityMockMvcRequestPostProcessors.authentication(authentication);

    var createdResponse =
        mockMvc
            .perform(
                post("/api/v1/assets")
                    .with(trustedActor)
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(
                        "{\"name\":\"HTTP API workstation\",\"assetType\":\"WORKSTATION\",\"description\":\"Synthetic record\"}"))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.status").value("ACTIVE"))
            .andReturn();
    UUID assetId =
        UUID.fromString(
            (String) JsonPath.read(createdResponse.getResponse().getContentAsString(), "$.id"));

    mockMvc
        .perform(get("/api/v1/assets").with(trustedActor).queryParam("size", "100"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.size").value(100));
    mockMvc
        .perform(get("/api/v1/assets/{assetId}", assetId).with(trustedActor))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.id").value(assetId.toString()))
        .andExpect(jsonPath("$.description").value("Synthetic record"));
    mockMvc
        .perform(
            put("/api/v1/assets/{assetId}", assetId)
                .with(trustedActor)
                .contentType(MediaType.APPLICATION_JSON)
                .content(
                    "{\"name\":\"Updated HTTP workstation\",\"assetType\":\"SERVER\",\"description\":null}"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.name").value("Updated HTTP workstation"))
        .andExpect(jsonPath("$.assetType").value("SERVER"));
    mockMvc
        .perform(post("/api/v1/assets/{assetId}/deactivate", assetId).with(trustedActor))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.status").value("INACTIVE"));
    mockMvc
        .perform(post("/api/v1/assets/{assetId}/deactivate", assetId).with(trustedActor))
        .andExpect(status().isConflict())
        .andExpect(jsonPath("$.code").value("ASSET_STATE_CONFLICT"));

    assertThat(
            jdbcTemplate.queryForObject(
                "SELECT count(*) FROM sentinel.audit_entries WHERE target_id = ? AND actor_id = ?",
                Long.class,
                assetId,
                actorId))
        .isEqualTo(3L);
    assertThat(
            jdbcTemplate.queryForList(
                "SELECT action FROM sentinel.audit_entries WHERE target_id = ? AND actor_id = ?",
                String.class,
                assetId,
                actorId))
        .containsExactlyInAnyOrder("ASSET_REGISTERED", "ASSET_UPDATED", "ASSET_DEACTIVATED");
  }

  @Test
  void enforcesAdminAnalystAndAuditorPermissionsAcrossAssetEndpoints() throws Exception {
    String marker = "role-matrix-" + UUID.randomUUID();
    ExternalSubject adminSubject =
        new ExternalSubject(URI.create("https://identity.example.test"), marker + "-admin");
    UUID adminActorId = actorIdentityService.resolveActorId(adminSubject);
    var admin = authenticatedRole(adminActorId, adminSubject, SentinelRole.ADMINISTRATOR);
    var registered =
        mockMvc
            .perform(
                post("/api/v1/assets")
                    .with(admin)
                    .contentType(MediaType.APPLICATION_JSON)
                    .content("{\"name\":\"" + marker + "\",\"assetType\":\"SERVER\"}"))
            .andExpect(status().isCreated())
            .andReturn();
    UUID assetId =
        UUID.fromString(
            (String) JsonPath.read(registered.getResponse().getContentAsString(), "$.id"));

    for (SentinelRole role : List.of(SentinelRole.ANALYST, SentinelRole.AUDITOR)) {
      ExternalSubject subject =
          new ExternalSubject(
              URI.create("https://identity.example.test"), marker + "-" + role.name());
      UUID actorId = actorIdentityService.resolveActorId(subject);
      var reader = authenticatedRole(actorId, subject, role);
      mockMvc.perform(get("/api/v1/assets").with(reader)).andExpect(status().isOk());
      mockMvc.perform(get("/api/v1/assets/{id}", assetId).with(reader)).andExpect(status().isOk());
      mockMvc
          .perform(get("/api/v1/assets/{id}/audit-history", assetId).with(reader))
          .andExpect(status().isOk());
      mockMvc
          .perform(get("/api/v1/assets/audit-events/{id}", UUID.randomUUID()).with(reader))
          .andExpect(status().isNotFound());
      mockMvc
          .perform(post("/api/v1/assets").with(reader))
          .andExpect(status().isForbidden())
          .andExpect(jsonPath("$.code").value("ACCESS_DENIED"))
          .andExpect(jsonPath("$.detail").value("You are not allowed to access this resource."))
          .andExpect(jsonPath("$.exception").doesNotExist())
          .andExpect(jsonPath("$.trace").doesNotExist());
      mockMvc
          .perform(put("/api/v1/assets/{id}", assetId).with(reader))
          .andExpect(status().isForbidden());
      mockMvc
          .perform(post("/api/v1/assets/{id}/deactivate", assetId).with(reader))
          .andExpect(status().isForbidden());
    }
  }

  private RequestPostProcessor authenticatedRole(
      UUID actorId, ExternalSubject subject, SentinelRole role) {
    var authentication =
        UsernamePasswordAuthenticationToken.authenticated(
            new SentinelPrincipal(actorId, subject),
            null,
            new SentinelRoleMapper().map(List.of(new SimpleGrantedAuthority(role.authority()))));
    return SecurityMockMvcRequestPostProcessors.authentication(authentication);
  }

  @Test
  void persistsAssetFieldsAtUnicodeCodePointLimits() {
    UUID actorId =
        actorIdentityService.resolveActorId(
            new ExternalSubject(
                URI.create("https://identity.example.test"), "unicode-asset-fields"));
    String name = "😀".repeat(128);
    String description = "🛰".repeat(1000);

    Asset registered = assetService.register(name, AssetType.SERVER, description, actorId);
    Asset persisted = assetRepository.findById(registered.id()).orElseThrow();

    assertThat(persisted.name()).isEqualTo(name);
    assertThat(persisted.description()).isEqualTo(description);
    assertThat(persisted.name().codePointCount(0, persisted.name().length())).isEqualTo(128);
    assertThat(persisted.description().codePointCount(0, persisted.description().length()))
        .isEqualTo(1000);
  }

  @Test
  void failedAuditAppendRollsBackTheAssetCreation() {
    UUID missingActorId = UUID.randomUUID();
    Long countBefore =
        jdbcTemplate.queryForObject("SELECT count(*) FROM sentinel.assets", Long.class);

    assertThatThrownBy(() ->
            assetService.register(
                "Rolled back workstation", AssetType.WORKSTATION, null, missingActorId))
        .isInstanceOf(DataAccessException.class);

    assertThat(jdbcTemplate.queryForObject("SELECT count(*) FROM sentinel.assets", Long.class))
        .isEqualTo(countBefore);
  }

  @Test
  void failedAuditAppendRollsBackTheAssetUpdate() {
    UUID actorId =
        actorIdentityService.resolveActorId(
            new ExternalSubject(
                URI.create("https://identity.example.test"), "failed-update-audit-append"));
    Asset registered =
        assetService.register("Update rollback fixture", AssetType.SERVER, "Original", actorId);
    Asset persistedBeforeUpdate = assetRepository.findById(registered.id()).orElseThrow();
    UUID missingActorId = UUID.randomUUID();
    Long auditCountBefore =
        jdbcTemplate.queryForObject(
            "SELECT count(*) FROM sentinel.audit_entries WHERE target_id = ?",
            Long.class,
            registered.id());

    assertThatThrownBy(() ->
            assetService.update(
                registered.id(), "Changed", AssetType.APPLICATION, null, missingActorId))
        .isInstanceOf(DataAccessException.class);

    assertThat(assetRepository.findById(registered.id())).contains(persistedBeforeUpdate);
    assertThat(
            jdbcTemplate.queryForObject(
                "SELECT count(*) FROM sentinel.audit_entries WHERE target_id = ?",
                Long.class,
                registered.id()))
        .isEqualTo(auditCountBefore);
  }

  @Test
  void failedAuditAppendRollsBackAssetDeactivation() {
    UUID actorId =
        actorIdentityService.resolveActorId(
            new ExternalSubject(
                URI.create("https://identity.example.test"), "failed-deactivation-audit-append"));
    Asset registered =
        assetService.register("Deactivation rollback fixture", AssetType.SERVER, null, actorId);
    Asset persistedBeforeDeactivation = assetRepository.findById(registered.id()).orElseThrow();
    UUID missingActorId = UUID.randomUUID();
    Long auditCountBefore =
        jdbcTemplate.queryForObject(
            "SELECT count(*) FROM sentinel.audit_entries WHERE target_id = ?",
            Long.class,
            registered.id());

    assertThatThrownBy(() -> assetService.deactivate(registered.id(), missingActorId))
        .isInstanceOf(DataAccessException.class);

    assertThat(assetRepository.findById(registered.id())).contains(persistedBeforeDeactivation);
    assertThat(
            jdbcTemplate.queryForObject(
                "SELECT count(*) FROM sentinel.audit_entries WHERE target_id = ?",
                Long.class,
                registered.id()))
        .isEqualTo(auditCountBefore);
  }

  @Test
  void rejectsChangesAfterAnAssetIsDeactivatedWithoutAddingAuditRows() {
    UUID actorId =
        actorIdentityService.resolveActorId(
            new ExternalSubject(URI.create("https://identity.example.test"), "asset-admin-2"));
    Asset registered =
        assetService.register("Inactive workstation", AssetType.WORKSTATION, null, actorId);
    assetService.deactivate(registered.id(), actorId);
    Long auditCount =
        jdbcTemplate.queryForObject(
            "SELECT count(*) FROM sentinel.audit_entries WHERE target_id = ?",
            Long.class,
            registered.id());

    assertThatThrownBy(() ->
            assetService.update(
                registered.id(), "Not allowed", AssetType.WORKSTATION, null, actorId))
        .isInstanceOf(AssetStateConflictException.class);

    assertThat(
            jdbcTemplate.queryForObject(
                "SELECT count(*) FROM sentinel.audit_entries WHERE target_id = ?",
                Long.class,
                registered.id()))
        .isEqualTo(auditCount);
  }

  @Test
  void servesTheFoundationApiAndOpenApiDescription() throws Exception {
    mockMvc
        .perform(get("/api/v1/info"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.version").value("0.6.0"));
    mockMvc
        .perform(get("/api/v1/health/ready"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.status").value("UP"));
    mockMvc
        .perform(get("/v3/api-docs"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.paths['/api/v1/info']").exists())
        .andExpect(jsonPath("$.paths['/api/v1/assets/{assetId}/audit-history']").exists())
        .andExpect(jsonPath("$.paths['/api/v1/assets/audit-events/{eventId}'].get").exists())
        .andExpect(
            jsonPath("$.paths['/api/v1/assets/audit-events/{eventId}'].get.responses['200']")
                .exists());
  }
}
