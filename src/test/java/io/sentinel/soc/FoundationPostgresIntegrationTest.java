package io.sentinel.soc;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import io.sentinel.soc.identity.application.ActorIdentityService;
import io.sentinel.soc.shared.security.ExternalSubject;
import java.net.URI;
import java.util.UUID;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.dao.DataAccessException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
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
      new PostgreSQLContainer<>("postgres:18.7-alpine3.24").withInitScript("db/test-init.sql");

  @Autowired private JdbcTemplate jdbcTemplate;

  @Autowired private Flyway flyway;

  @Autowired private MockMvc mockMvc;

  @Autowired private ActorIdentityService actorIdentityService;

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
    assertThat(flyway.info().current().getVersion().getVersion()).isEqualTo("2");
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
    assertThat(jdbcTemplate.queryForObject("SELECT count(*) FROM sentinel.actors", Long.class))
        .isEqualTo(2L);
  }

  @Test
  void runtimeRoleCannotMutateAuditHistory() {
    assertThatThrownBy(() ->
            jdbcTemplate.update(
                "UPDATE sentinel.audit_entries SET outcome = 'SUCCESS' WHERE false"))
        .isInstanceOf(DataAccessException.class);
  }

  @Test
  void servesTheFoundationApiAndOpenApiDescription() throws Exception {
    mockMvc
        .perform(get("/api/v1/info"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.version").value("0.2.0-SNAPSHOT"));
    mockMvc
        .perform(get("/api/v1/health/ready"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.status").value("UP"));
    mockMvc
        .perform(get("/v3/api-docs"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.paths['/api/v1/info']").exists());
  }
}
