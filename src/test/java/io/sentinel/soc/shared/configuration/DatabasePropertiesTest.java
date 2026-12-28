package io.sentinel.soc.shared.configuration;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.context.annotation.Configuration;

@ExtendWith(OutputCaptureExtension.class)
class DatabasePropertiesTest {

  private static final List<String> VALID_PROPERTIES =
      List.of(
          "sentinel.database.url=jdbc:postgresql://localhost:5432/sentinel_soc",
          "sentinel.database.username=sentinel_app",
          "sentinel.database.password=test-only-app-password",
          "sentinel.database.migration-username=sentinel_migrator",
          "sentinel.database.migration-password=test-only-migration-password");

  @Test
  void acceptsCompleteNonblankDatabaseSettings() {
    new ApplicationContextRunner()
        .withUserConfiguration(PropertiesConfiguration.class)
        .withPropertyValues(VALID_PROPERTIES.toArray(String[]::new))
        .run(context -> assertThat(context).hasNotFailed());
  }

  @ParameterizedTest
  @MethodSource("missingOrBlankRequiredProperties")
  void rejectsMissingOrBlankRequiredDatabaseSettings(
      String propertyName, String invalidValue, CapturedOutput output) {
    List<String> properties = new ArrayList<>(VALID_PROPERTIES);
    String propertyPrefix = propertyName + "=";
    properties.removeIf(property -> property.startsWith(propertyPrefix));
    if (invalidValue != null) {
      properties.add(propertyPrefix + invalidValue);
    }

    new ApplicationContextRunner()
        .withUserConfiguration(PropertiesConfiguration.class)
        .withPropertyValues(properties.toArray(String[]::new))
        .run(context -> {
          assertThat(context).hasFailed();
          assertThat(context.getStartupFailure().toString())
              .doesNotContain("test-only-app-password", "test-only-migration-password");
          assertThat(output.getAll())
              .doesNotContain("test-only-app-password", "test-only-migration-password");
        });
  }

  private static Stream<Arguments> missingOrBlankRequiredProperties() {
    return Stream.of(
            "sentinel.database.url",
            "sentinel.database.username",
            "sentinel.database.password",
            "sentinel.database.migration-username",
            "sentinel.database.migration-password")
        .flatMap(property ->
            Stream.of(Arguments.of(property, (String) null), Arguments.of(property, "")));
  }

  @Configuration(proxyBeanMethods = false)
  @EnableConfigurationProperties(DatabaseProperties.class)
  static class PropertiesConfiguration {}
}
