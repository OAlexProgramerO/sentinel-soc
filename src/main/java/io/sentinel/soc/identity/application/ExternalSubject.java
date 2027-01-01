package io.sentinel.soc.identity.application;

import java.net.URI;

/**
 * A provider subject qualified by its issuer. Instances come from a trusted authentication adapter.
 */
public record ExternalSubject(URI issuer, String subject) {

  public ExternalSubject {
    if (issuer == null
        || !issuer.isAbsolute()
        || !("https".equalsIgnoreCase(issuer.getScheme())
            || "http".equalsIgnoreCase(issuer.getScheme()))
        || issuer.getHost() == null
        || issuer.getUserInfo() != null
        || issuer.getQuery() != null
        || issuer.getFragment() != null) {
      throw new IllegalArgumentException(
          "Issuer must be an absolute HTTP(S) URI without credentials.");
    }
    if (subject == null
        || subject.isBlank()
        || subject.length() > 255
        || subject.chars().anyMatch(Character::isISOControl)) {
      throw new IllegalArgumentException("External subject is invalid.");
    }
  }

  @Override
  public String toString() {
    return "ExternalSubject[issuer=" + issuer + ", subject=[redacted]]";
  }
}
