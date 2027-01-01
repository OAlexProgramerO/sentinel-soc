package io.sentinel.soc.identity.infrastructure;

import io.sentinel.soc.identity.application.ExternalSubject;
import io.sentinel.soc.identity.application.port.ActorIdentityRepository;
import java.util.UUID;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
public class JdbcActorIdentityRepository implements ActorIdentityRepository {

  private static final String INSERT_ACTOR =
      """
      INSERT INTO sentinel.actors (id, issuer, subject)
      VALUES (?, ?, ?)
      ON CONFLICT (issuer, subject) DO NOTHING
      """;
  private static final String FIND_ACTOR_ID =
      "SELECT id FROM sentinel.actors WHERE issuer = ? AND subject = ?";

  private final JdbcTemplate jdbcTemplate;

  public JdbcActorIdentityRepository(JdbcTemplate jdbcTemplate) {
    this.jdbcTemplate = jdbcTemplate;
  }

  @Override
  public UUID resolveOrCreate(ExternalSubject externalSubject) {
    UUID candidateId = UUID.randomUUID();
    String issuer = externalSubject.issuer().toASCIIString();
    jdbcTemplate.update(INSERT_ACTOR, candidateId, issuer, externalSubject.subject());
    return jdbcTemplate.queryForObject(
        FIND_ACTOR_ID, UUID.class, issuer, externalSubject.subject());
  }
}
