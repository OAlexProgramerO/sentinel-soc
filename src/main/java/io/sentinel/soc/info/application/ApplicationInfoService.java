package io.sentinel.soc.info.application;

import org.springframework.boot.info.BuildProperties;
import org.springframework.stereotype.Service;

@Service
public class ApplicationInfoService {

  private final BuildProperties buildProperties;

  public ApplicationInfoService(BuildProperties buildProperties) {
    this.buildProperties = buildProperties;
  }

  public ApplicationInfoResponse getInformation() {
    return new ApplicationInfoResponse(
        buildProperties.getName(), buildProperties.getVersion(), "/api/v1");
  }

  public record ApplicationInfoResponse(String name, String version, String apiBasePath) {}
}
