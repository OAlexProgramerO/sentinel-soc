package io.sentinel.soc.identity.application;

import io.sentinel.soc.identity.application.port.ActorIdentityRepository;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ActorIdentityService {

  private final ActorIdentityRepository actorIdentityRepository;

  public ActorIdentityService(ActorIdentityRepository actorIdentityRepository) {
    this.actorIdentityRepository = actorIdentityRepository;
  }

  @Transactional
  public UUID resolveActorId(ExternalSubject externalSubject) {
    return actorIdentityRepository.resolveOrCreate(externalSubject);
  }
}
