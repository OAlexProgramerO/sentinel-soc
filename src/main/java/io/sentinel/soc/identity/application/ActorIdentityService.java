package io.sentinel.soc.identity.application;

import io.sentinel.soc.shared.security.ExternalSubject;
import java.util.UUID;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ActorIdentityService {

  private static final String INSERT_ACTOR =
      """
      INSERT INTO sentinel.actors (id, issuer, subject)
      VALUES (?, ?, ?)
      ON CONFLICT (issuer, subject) DO NOTHING
      """;
  private static final String FIND_ACTOR_ID =
      "SELECT id FROM sentinel.actors WHERE issuer = ? AND subject = ?";

  private final JdbcTemplate jdbcTemplate;

  public ActorIdentityService(JdbcTemplate jdbcTemplate) {
    this.jdbcTemplate = jdbcTemplate;
  }

  @Transactional
  public UUID resolveActorId(ExternalSubject externalSubject) {
    UUID candidateId = UUID.randomUUID();
    String issuer = externalSubject.issuer().toASCIIString();

    jdbcTemplate.update(INSERT_ACTOR, candidateId, issuer, externalSubject.subject());
    return jdbcTemplate.queryForObject(
        FIND_ACTOR_ID, UUID.class, issuer, externalSubject.subject());
  }
}
