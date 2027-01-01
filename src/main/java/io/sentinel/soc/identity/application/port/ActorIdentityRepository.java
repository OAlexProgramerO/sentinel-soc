package io.sentinel.soc.identity.application.port;

import io.sentinel.soc.identity.application.ExternalSubject;
import java.util.UUID;

public interface ActorIdentityRepository {

  UUID resolveOrCreate(ExternalSubject externalSubject);
}
