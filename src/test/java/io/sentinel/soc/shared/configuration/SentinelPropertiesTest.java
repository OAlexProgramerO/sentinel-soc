package io.sentinel.soc.shared.configuration;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import org.junit.jupiter.api.Test;

class SentinelPropertiesTest {

  @Test
  void defaultsToNoCrossOriginAccess() {
    SentinelProperties properties = new SentinelProperties();

    assertThat(properties.getCors().getAllowedOrigins()).isEmpty();
    assertThat(properties.getCors().isAllowedOriginsValid()).isTrue();
  }

  @Test
  void acceptsExplicitHttpOriginsWithoutPaths() {
    SentinelProperties.Cors cors = new SentinelProperties.Cors();
    cors.setAllowedOrigins(List.of("https://console.example.test", "http://localhost:4200"));

    assertThat(cors.isAllowedOriginsValid()).isTrue();
  }

  @Test
  void rejectsWildcardAndPathOrigins() {
    SentinelProperties.Cors cors = new SentinelProperties.Cors();
    cors.setAllowedOrigins(List.of("https://*.example.test", "https://console.example.test/path"));

    assertThat(cors.isAllowedOriginsValid()).isFalse();
  }
}
