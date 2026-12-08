package io.sentinel.soc.shared.security;

import java.util.UUID;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.authentication.AuthenticationCredentialsNotFoundException;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Component;

@Component
public class AuthenticatedActorResolver {

  public UUID requireActorId(Authentication authentication) {
    if (authentication == null
        || !authentication.isAuthenticated()
        || authentication instanceof AnonymousAuthenticationToken) {
      throw new AuthenticationCredentialsNotFoundException("Authentication is required.");
    }
    if (!(authentication.getPrincipal() instanceof SentinelPrincipal principal)) {
      throw new IdentityMappingException();
    }
    return principal.actorId();
  }
}
