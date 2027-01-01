package io.sentinel.soc.shared.security;

import io.sentinel.soc.identity.application.ExternalSubject;
import java.util.UUID;

/** Internal identity passed to the application by a trusted Spring Security adapter. */
public record SentinelPrincipal(UUID actorId, ExternalSubject externalSubject) {

  public SentinelPrincipal {
    if (actorId == null) {
      throw new IllegalArgumentException("Internal actor identifier is required.");
    }
    if (externalSubject == null) {
      throw new IllegalArgumentException("Verified external subject is required.");
    }
  }
}
