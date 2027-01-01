package io.sentinel.soc.audit.application;

import java.util.UUID;

public final class AuditEventNotFoundException extends RuntimeException {

  public AuditEventNotFoundException(UUID eventId) {
    super("Asset audit event was not found.");
  }
}
