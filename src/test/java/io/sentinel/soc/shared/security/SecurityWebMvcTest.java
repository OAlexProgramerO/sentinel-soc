package io.sentinel.soc.shared.security;

import static org.mockito.BDDMockito.given;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import io.sentinel.soc.health.api.HealthController;
import io.sentinel.soc.health.application.ReadinessService;
import io.sentinel.soc.info.api.ApplicationInfoController;
import io.sentinel.soc.info.application.ApplicationInfoService;
import io.sentinel.soc.shared.configuration.SentinelProperties;
import io.sentinel.soc.shared.web.GlobalExceptionHandler;
import io.sentinel.soc.shared.web.RequestIdFilter;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest
@Import({
  ApplicationInfoController.class,
  HealthController.class,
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

  @MockitoBean private ReadinessService readinessService;

  @Test
  void exposesNonSensitiveApplicationInformation() throws Exception {
    given(applicationInfoService.getInformation())
        .willReturn(
            new ApplicationInfoService.ApplicationInfoResponse(
                "Sentinel SOC", "0.2.3-SNAPSHOT", "/api/v1"));

    mockMvc
        .perform(get("/api/v1/info"))
        .andExpect(status().isOk())
        .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
        .andExpect(jsonPath("$.name").value("Sentinel SOC"))
        .andExpect(jsonPath("$.version").value("0.2.3-SNAPSHOT"))
        .andExpect(jsonPath("$.apiBasePath").value("/api/v1"))
        .andExpect(header().exists(RequestIdFilter.HEADER_NAME));
  }

  @Test
  void exposesLivenessWithoutDatabaseDetails() throws Exception {
    mockMvc
        .perform(get("/api/v1/health/live"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.status").value("UP"));
  }

  @Test
  void reportsReadinessWithoutLeakingDatabaseErrors() throws Exception {
    given(readinessService.isReady()).willReturn(false);

    mockMvc
        .perform(get("/api/v1/health/ready"))
        .andExpect(status().isServiceUnavailable())
        .andExpect(jsonPath("$.status").value("DOWN"))
        .andExpect(jsonPath("$.exception").doesNotExist())
        .andExpect(jsonPath("$.trace").doesNotExist());
  }

  @Test
  void deniesUnimplementedRoutesWithAProblemDetailsResponse() throws Exception {
    mockMvc
        .perform(get("/actuator/env"))
        .andExpect(status().isUnauthorized())
        .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
        .andExpect(jsonPath("$.code").value("UNAUTHENTICATED"))
        .andExpect(jsonPath("$.requestId").exists());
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
        .andExpect(header().exists("Content-Security-Policy"));
  }

  @Configuration(proxyBeanMethods = false)
  @EnableConfigurationProperties(SentinelProperties.class)
  static class PropertiesConfiguration {}
}
