package io.sentinel.soc.shared.security;

import static org.assertj.core.api.Assertions.assertThat;

import io.sentinel.soc.identity.application.SentinelRole;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.security.core.authority.SimpleGrantedAuthority;

class SentinelRoleMapperTest {

  private final SentinelRoleMapper mapper = new SentinelRoleMapper();

  @Test
  void mapsAdministratorToAssetReadAndManage() {
    assertThat(
            mapper.map(List.of(new SimpleGrantedAuthority(SentinelRole.ADMINISTRATOR.authority()))))
        .extracting("authority")
        .containsExactlyInAnyOrder("asset:read", "asset:manage");
  }

  @Test
  void mapsAnalystAndAuditorToReadOnlyPermissions() {
    assertThat(mapper.map(List.of(new SimpleGrantedAuthority(SentinelRole.ANALYST.authority()))))
        .extracting("authority")
        .containsExactly("asset:read");
    assertThat(mapper.map(List.of(new SimpleGrantedAuthority(SentinelRole.AUDITOR.authority()))))
        .extracting("authority")
        .containsExactly("asset:read");
  }

  @Test
  void ignoresUnknownAndMissingAuthorities() {
    assertThat(mapper.map(List.of(new SimpleGrantedAuthority("ROLE_SUPERUSER")))).isEmpty();
    assertThat(mapper.map(List.of())).isEmpty();
    assertThat(mapper.map(null)).isEmpty();
  }
}
