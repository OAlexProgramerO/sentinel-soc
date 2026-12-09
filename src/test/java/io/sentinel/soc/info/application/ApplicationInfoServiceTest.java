package io.sentinel.soc.info.application;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Properties;
import org.junit.jupiter.api.Test;
import org.springframework.boot.info.BuildProperties;

class ApplicationInfoServiceTest {

  @Test
  void returnsBuildMetadataAndVersionedApiPath() {
    Properties properties = new Properties();
    properties.setProperty("name", "Sentinel SOC");
    properties.setProperty("version", "0.2.1-SNAPSHOT");

    ApplicationInfoService service = new ApplicationInfoService(new BuildProperties(properties));

    assertThat(service.getInformation())
        .isEqualTo(
            new ApplicationInfoService.ApplicationInfoResponse(
                "Sentinel SOC", "0.2.1-SNAPSHOT", "/api/v1"));
  }
}
