package io.sentinel.soc.shared.configuration;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import org.springframework.boot.info.BuildProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration(proxyBeanMethods = false)
public class OpenApiConfiguration {

  @Bean
  OpenAPI sentinelOpenApi(BuildProperties buildProperties) {
    return new OpenAPI()
        .info(
            new Info()
                .title("Sentinel SOC API")
                .version(buildProperties.getVersion())
                .description(
                    "Defensive backend foundation API. Operations are limited to application "
                        + "information and health checks in this milestone."));
  }
}
