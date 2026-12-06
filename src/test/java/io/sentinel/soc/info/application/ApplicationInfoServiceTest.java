package io.sentinel.soc.info.application;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Properties;
import org.junit.jupiter.api.Test;
import org.springframework.boot.info.BuildProperties;

class ApplicationInfoServiceTest {

  @Test
  void returnsBuildMetadataAndVersionedApiPath() {
    Properties properties = new Properties();
    properties.setProperty("build.name", "Sentinel SOC");
    properties.setProperty("build.version", "0.1.0-SNAPSHOT");

    ApplicationInfoService service = new ApplicationInfoService(new BuildProperties(properties));

    assertThat(service.getInformation())
        .isEqualTo(
            new ApplicationInfoService.ApplicationInfoResponse(
                "Sentinel SOC", "0.1.0-SNAPSHOT", "/api/v1"));
  }
}
