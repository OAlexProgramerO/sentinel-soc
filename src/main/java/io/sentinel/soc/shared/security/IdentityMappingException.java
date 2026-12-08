package io.sentinel.soc.shared.security;

public final class IdentityMappingException extends RuntimeException {

  public IdentityMappingException() {
    super("Authenticated identity is not mapped to an internal actor.");
  }
}
