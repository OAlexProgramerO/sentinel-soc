package io.sentinel.soc.shared.security;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import io.sentinel.soc.identity.application.ExternalSubject;
import java.net.URI;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.AuthenticationCredentialsNotFoundException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;

class AuthenticatedActorResolverTest {

  private final AuthenticatedActorResolver resolver = new AuthenticatedActorResolver();
  private final UUID actorId = UUID.fromString("014e807d-3506-4f84-8a40-c8e97577fddb");

  @Test
  void resolvesOnlyTypedAuthenticatedPrincipal() {
    SentinelPrincipal principal =
        new SentinelPrincipal(
            actorId, new ExternalSubject(URI.create("https://identity.example.test"), "sub-42"));
    var authentication =
        UsernamePasswordAuthenticationToken.authenticated(
            principal, null, List.of(new SimpleGrantedAuthority("asset:manage")));

    assertThat(resolver.requireActorId(authentication)).isEqualTo(actorId);
  }

  @Test
  void rejectsMissingAuthentication() {
    assertThatThrownBy(() -> resolver.requireActorId(null))
        .isInstanceOf(AuthenticationCredentialsNotFoundException.class);
  }

  @Test
  void rejectsAuthenticatedButUnmappedPrincipal() {
    var authentication =
        UsernamePasswordAuthenticationToken.authenticated(
            "unmapped-name", null, List.of(new SimpleGrantedAuthority("asset:manage")));

    assertThatThrownBy(() -> resolver.requireActorId(authentication))
        .isInstanceOf(IdentityMappingException.class);
  }
}
