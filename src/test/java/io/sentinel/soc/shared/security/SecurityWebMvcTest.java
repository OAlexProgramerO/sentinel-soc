package io.sentinel.soc.shared.security;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import io.sentinel.soc.api.web.GlobalExceptionHandler;
import io.sentinel.soc.health.api.HealthController;
import io.sentinel.soc.health.application.ReadinessService;
import io.sentinel.soc.identity.application.ExternalSubject;
import io.sentinel.soc.identity.application.SentinelRole;
import io.sentinel.soc.info.api.ApplicationInfoController;
import io.sentinel.soc.info.application.ApplicationInfoService;
import io.sentinel.soc.shared.configuration.SentinelProperties;
import io.sentinel.soc.shared.web.RequestIdFilter;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.UUID;
import javax.sql.DataSource;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

@WebMvcTest
@ExtendWith(OutputCaptureExtension.class)
@Import({
  ApplicationInfoController.class,
  HealthController.class,
  ReadinessService.class,
  SecurityConfiguration.class,
  ProblemAuthenticationEntryPoint.class,
  ProblemAccessDeniedHandler.class,
  GlobalExceptionHandler.class,
  RequestIdFilter.class,
  SecurityWebMvcTest.PropertiesConfiguration.class
})
class SecurityWebMvcTest {

  @Autowired private MockMvc mockMvc;

  @MockitoBean private ApplicationInfoService applicationInfoService;

  @MockitoBean private DataSource dataSource;

  @Test
  void exposesNonSensitiveApplicationInformation() throws Exception {
    given(applicationInfoService.getInformation())
        .willReturn(
            new ApplicationInfoService.ApplicationInfoResponse("Sentinel SOC", "0.3.0", "/api/v1"));

    mockMvc
        .perform(get("/api/v1/info"))
        .andExpect(status().isOk())
        .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
        .andExpect(jsonPath("$.name").value("Sentinel SOC"))
        .andExpect(jsonPath("$.version").value("0.3.0"))
        .andExpect(jsonPath("$.apiBasePath").value("/api/v1"))
        .andExpect(jsonPath("$.database").doesNotExist())
        .andExpect(jsonPath("$.password").doesNotExist())
        .andExpect(
            header()
                .string(
                    RequestIdFilter.HEADER_NAME,
                    org.hamcrest.Matchers.matchesPattern(
                        "^[0-9a-f]{8}-[0-9a-f]{4}-4[0-9a-f]{3}-[89ab][0-9a-f]{3}-[0-9a-f]{12}$")));
  }

  @Test
  void replacesMalformedRequestIdBeforeProblemDetailsAndStructuredLogging(CapturedOutput output)
      throws Exception {
    String malformedRequestId = "bad-id\r\nX-Injected: TEST_ONLY_CORRELATION_MARKER";
    String internalDiagnostic = "TEST_ONLY_INTERNAL_DIAGNOSTIC_MARKER";
    given(applicationInfoService.getInformation())
        .willThrow(new IllegalStateException(internalDiagnostic));

    MvcResult result =
        mockMvc
            .perform(get("/api/v1/info").header(RequestIdFilter.HEADER_NAME, malformedRequestId))
            .andExpect(status().isInternalServerError())
            .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
            .andReturn();

    String generatedRequestId = result.getResponse().getHeader(RequestIdFilter.HEADER_NAME);
    assertThat(UUID.fromString(generatedRequestId).toString()).isEqualTo(generatedRequestId);
    assertThat(result.getResponse().getContentAsString())
        .contains("\"requestId\":\"" + generatedRequestId + "\"")
        .doesNotContain(malformedRequestId, internalDiagnostic);
    assertThat(output.getAll())
        .contains(generatedRequestId)
        .doesNotContain(malformedRequestId, internalDiagnostic, "X-Injected");
  }

  @Test
  void doesNotExposeSensitiveExceptionDetailsInHealthErrorsApiErrorsOrLogs(CapturedOutput output)
      throws Exception {
    String testOnlySecret = "TEST_ONLY_SECRET_MARKER_NOT_A_CREDENTIAL";
    String diagnostic =
        "jdbc:postgresql://db.internal.example:5432/sentinel user=app password="
            + testOnlySecret
            + " SELECT * FROM accounts";
    String requestId = "cc8358d4-3f48-46a2-bce0-a8a3cf607a6a";
    given(dataSource.getConnection()).willThrow(new SQLException(diagnostic));

    mockMvc
        .perform(get("/api/v1/health/ready"))
        .andExpect(status().isServiceUnavailable())
        .andExpect(content().json("{\"status\":\"DOWN\"}", true))
        .andExpect(
            content()
                .string(
                    org.hamcrest.Matchers.not(
                        org.hamcrest.Matchers.containsString(testOnlySecret))));

    given(applicationInfoService.getInformation()).willThrow(new IllegalStateException(diagnostic));
    var firstError =
        mockMvc
            .perform(get("/api/v1/info").header(RequestIdFilter.HEADER_NAME, requestId))
            .andExpect(status().isInternalServerError())
            .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
            .andExpect(header().string(RequestIdFilter.HEADER_NAME, requestId))
            .andExpect(jsonPath("$.status").value(500))
            .andExpect(jsonPath("$.title").value("Internal server error"))
            .andExpect(jsonPath("$.detail").value("The request could not be completed."))
            .andExpect(jsonPath("$.code").value("INTERNAL_ERROR"))
            .andExpect(jsonPath("$.requestId").value(requestId))
            .andExpect(jsonPath("$.exception").doesNotExist())
            .andExpect(jsonPath("$.trace").doesNotExist())
            .andExpect(
                content()
                    .json(
                        "{\"instance\":\"/api/v1/info\",\"title\":\"Internal server error\","
                            + "\"status\":500,\"detail\":\"The request could not be completed.\","
                            + "\"code\":\"INTERNAL_ERROR\",\"requestId\":\""
                            + requestId
                            + "\"}",
                        true))
            .andExpect(
                content()
                    .string(
                        org.hamcrest.Matchers.not(
                            org.hamcrest.Matchers.containsString(diagnostic))))
            .andReturn();

    var repeatedError =
        mockMvc
            .perform(get("/api/v1/info").header(RequestIdFilter.HEADER_NAME, requestId))
            .andReturn();
    assertThat(repeatedError.getResponse().getContentAsString())
        .isEqualTo(firstError.getResponse().getContentAsString());

    assertThat(output.getAll())
        .doesNotContain(
            testOnlySecret,
            "db.internal.example",
            "password=",
            "SELECT * FROM accounts",
            "Using generated security password");
  }

  @Test
  void exposesLivenessWithoutDatabaseDetails() throws Exception {
    mockMvc
        .perform(get("/api/v1/health/live"))
        .andExpect(status().isOk())
        .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
        .andExpect(content().json("{\"status\":\"UP\"}", true));
    verify(dataSource, never()).getConnection();
  }

  @Test
  void reportsReadinessWhenTheDatabaseIsAvailable() throws Exception {
    Connection connection = mock(Connection.class);
    given(dataSource.getConnection()).willReturn(connection);
    given(connection.isValid(2)).willReturn(true);

    mockMvc
        .perform(get("/api/v1/health/ready"))
        .andExpect(status().isOk())
        .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
        .andExpect(content().json("{\"status\":\"UP\"}", true));
  }

  @Test
  void reportsReadinessWithoutLeakingDatabaseErrors() throws Exception {
    given(dataSource.getConnection())
        .willThrow(
            new SQLException(
                "jdbc:postgresql://db.internal.example:5432/sentinel user=app password=secret SELECT"));

    mockMvc
        .perform(get("/api/v1/health/ready"))
        .andExpect(status().isServiceUnavailable())
        .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
        .andExpect(content().json("{\"status\":\"DOWN\"}", true));
  }

  @Test
  void deniesUnimplementedRoutesWithAProblemDetailsResponse() throws Exception {
    mockMvc
        .perform(get("/actuator/env"))
        .andExpect(status().isUnauthorized())
        .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
        .andExpect(jsonPath("$.code").value("UNAUTHENTICATED"))
        .andExpect(
            jsonPath("$.detail").value("Authentication is required to access this resource."))
        .andExpect(
            jsonPath("$.detail")
                .value(
                    org.hamcrest.Matchers.not(org.hamcrest.Matchers.containsString("/actuator"))))
        .andExpect(jsonPath("$.exception").doesNotExist())
        .andExpect(jsonPath("$.trace").doesNotExist())
        .andExpect(jsonPath("$.requestId").exists());
  }

  @Test
  void returnsCorrelatedProblemDetailsForAuthenticationAndAuthorizationFailures() throws Exception {
    String requestId = "4ec77433-12ab-4b71-9a9d-bb7a0dd9af60";

    mockMvc
        .perform(get("/api/v1/assets").header(RequestIdFilter.HEADER_NAME, requestId))
        .andExpect(status().isUnauthorized())
        .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
        .andExpect(header().string(RequestIdFilter.HEADER_NAME, requestId))
        .andExpect(jsonPath("$.status").value(401))
        .andExpect(jsonPath("$.title").value("Authentication required"))
        .andExpect(
            jsonPath("$.detail").value("Authentication is required to access this resource."))
        .andExpect(jsonPath("$.requestId").value(requestId))
        .andExpect(
            content()
                .json(
                    "{\"status\":401,\"title\":\"Authentication required\","
                        + "\"detail\":\"Authentication is required to access "
                        + "this resource.\",\"code\":\"UNAUTHENTICATED\",\"requestId\":\""
                        + requestId
                        + "\"}",
                    true));

    mockMvc
        .perform(
            get("/api/v1/assets")
                .header(RequestIdFilter.HEADER_NAME, requestId)
                .with(
                    org.springframework.security.test.web.servlet.request
                        .SecurityMockMvcRequestPostProcessors.user("test")))
        .andExpect(status().isForbidden())
        .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
        .andExpect(header().string(RequestIdFilter.HEADER_NAME, requestId))
        .andExpect(jsonPath("$.status").value(403))
        .andExpect(jsonPath("$.title").value("Access denied"))
        .andExpect(jsonPath("$.detail").value("You are not allowed to access this resource."))
        .andExpect(jsonPath("$.requestId").value(requestId))
        .andExpect(
            content()
                .json(
                    "{\"status\":403,\"title\":\"Access denied\","
                        + "\"detail\":\"You are not allowed to access this "
                        + "resource.\",\"code\":\"ACCESS_DENIED\",\"requestId\":\""
                        + requestId
                        + "\"}",
                    true));
  }

  @ParameterizedTest
  @EnumSource(SentinelRole.class)
  void appliesReadAndManagePermissionsToEveryAssetRoute(SentinelRole role) throws Exception {
    given(applicationInfoService.getInformation())
        .willReturn(
            new ApplicationInfoService.ApplicationInfoResponse("Sentinel SOC", "0.6.0", "/api/v1"));
    var principal =
        new SentinelPrincipal(
            java.util.UUID.randomUUID(),
            new ExternalSubject(java.net.URI.create("https://identity.example.test"), "test"));
    var authentication =
        org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors
            .authentication(
                org.springframework.security.authentication.UsernamePasswordAuthenticationToken
                    .authenticated(
                        principal,
                        null,
                        new SentinelRoleMapper()
                            .map(
                                java.util.Set.of(
                                    new org.springframework.security.core.authority
                                        .SimpleGrantedAuthority(role.authority())))));
    boolean canManage = role == SentinelRole.ADMINISTRATOR;

    mockMvc.perform(get("/api/v1/info").with(authentication)).andExpect(status().isOk());
    mockMvc.perform(get("/api/v1/health/live").with(authentication)).andExpect(status().isOk());
    mockMvc.perform(get("/api/v1/assets").with(authentication)).andExpect(status().isNotFound());
    mockMvc
        .perform(get("/api/v1/assets/{id}", java.util.UUID.randomUUID()).with(authentication))
        .andExpect(status().isNotFound());
    mockMvc
        .perform(
            get("/api/v1/assets/{id}/audit-history", java.util.UUID.randomUUID())
                .with(authentication))
        .andExpect(status().isNotFound());
    mockMvc
        .perform(
            get("/api/v1/assets/audit-events/{id}", java.util.UUID.randomUUID())
                .with(authentication))
        .andExpect(status().isNotFound());

    var create = mockMvc.perform(post("/api/v1/assets").with(authentication));
    if (canManage) {
      create.andExpect(status().isNotFound());
    } else {
      create
          .andExpect(status().isForbidden())
          .andExpect(jsonPath("$.code").value("ACCESS_DENIED"))
          .andExpect(jsonPath("$.detail").value("You are not allowed to access this resource."))
          .andExpect(jsonPath("$.exception").doesNotExist())
          .andExpect(jsonPath("$.trace").doesNotExist());
    }

    var update =
        mockMvc.perform(
            put("/api/v1/assets/{id}", java.util.UUID.randomUUID()).with(authentication));
    if (canManage) {
      update.andExpect(status().isNotFound());
    } else {
      update.andExpect(status().isForbidden());
    }
    var deactivate =
        mockMvc.perform(
            post("/api/v1/assets/{id}/deactivate", java.util.UUID.randomUUID())
                .with(authentication));
    if (canManage) {
      deactivate.andExpect(status().isNotFound());
    } else {
      deactivate.andExpect(status().isForbidden());
    }
  }

  @Test
  void deniesUnknownAuthenticatedRoutesWithoutDisclosingRouteDetails() throws Exception {
    mockMvc
        .perform(
            get("/api/v1/internal/config")
                .with(
                    org.springframework.security.test.web.servlet.request
                        .SecurityMockMvcRequestPostProcessors.user("test")))
        .andExpect(status().isForbidden())
        .andExpect(jsonPath("$.code").value("ACCESS_DENIED"))
        .andExpect(jsonPath("$.detail").value("You are not allowed to access this resource."))
        .andExpect(
            jsonPath("$.detail")
                .value(
                    org.hamcrest.Matchers.not(
                        org.hamcrest.Matchers.containsString("/api/v1/internal"))))
        .andExpect(jsonPath("$.exception").doesNotExist())
        .andExpect(jsonPath("$.trace").doesNotExist());
  }

  @Test
  void deniesAnonymousAssetRead() throws Exception {
    mockMvc.perform(get("/api/v1/assets")).andExpect(status().isUnauthorized());
  }

  @Test
  @WithMockUser(authorities = SentinelRole.ASSET_READ)
  void deniesAssetCreationWithoutManagementPermission() throws Exception {
    mockMvc.perform(post("/api/v1/assets")).andExpect(status().isForbidden());
  }

  @Test
  @WithMockUser(authorities = "ROLE_UNKNOWN")
  void deniesUnknownRoleOnAssetRead() throws Exception {
    mockMvc.perform(get("/api/v1/assets")).andExpect(status().isForbidden());
  }

  @Test
  void appliesSecureHeaders() throws Exception {
    mockMvc
        .perform(get("/api/v1/info"))
        .andExpect(header().string("X-Content-Type-Options", "nosniff"))
        .andExpect(header().string("X-Frame-Options", "DENY"))
        .andExpect(
            header()
                .string(
                    "Content-Security-Policy",
                    "default-src 'none'; frame-ancestors 'none'; base-uri 'none'"))
        .andExpect(header().string("Referrer-Policy", "no-referrer"))
        .andExpect(header().doesNotExist("Strict-Transport-Security"));
  }

  @Test
  void appliesHttpStrictTransportSecurityOnlyToSecureRequests() throws Exception {
    mockMvc
        .perform(get("/api/v1/info").secure(true))
        .andExpect(
            header().string("Strict-Transport-Security", "max-age=31536000 ; includeSubDomains"));
  }

  @Test
  void rejectsCorsRequestsFromOriginsOutsideTheConfiguredAllowlist() throws Exception {
    mockMvc
        .perform(get("/api/v1/info").header("Origin", "https://untrusted.example.test"))
        .andExpect(status().isForbidden())
        .andExpect(header().doesNotExist("Access-Control-Allow-Origin"));

    mockMvc
        .perform(
            org.springframework.test.web.servlet.request.MockMvcRequestBuilders.options(
                    "/api/v1/info")
                .header("Origin", "https://untrusted.example.test")
                .header("Access-Control-Request-Method", "GET"))
        .andExpect(status().isForbidden())
        .andExpect(header().doesNotExist("Access-Control-Allow-Origin"));
  }

  @Configuration(proxyBeanMethods = false)
  @EnableConfigurationProperties(SentinelProperties.class)
  static class PropertiesConfiguration {}
}
