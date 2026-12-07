package io.sentinel.soc.shared.configuration;

import jakarta.validation.Valid;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.net.URI;
import java.util.ArrayList;
import java.util.List;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

@Validated
@ConfigurationProperties(prefix = "sentinel")
public class SentinelProperties {

  @Valid @NotNull private Cors cors = new Cors();

  public Cors getCors() {
    return cors;
  }

  public void setCors(Cors cors) {
    this.cors = cors;
  }

  public static class Cors {

    @NotNull
    @Size(max = 20)
    private List<String> allowedOrigins = new ArrayList<>();

    public List<String> getAllowedOrigins() {
      return allowedOrigins;
    }

    public void setAllowedOrigins(List<String> allowedOrigins) {
      this.allowedOrigins = allowedOrigins;
    }

    @AssertTrue(message = "CORS origins must be explicit HTTP or HTTPS origins without paths")
    public boolean isAllowedOriginsValid() {
      return allowedOrigins != null && allowedOrigins.stream().allMatch(Cors::isValidOrigin);
    }

    private static boolean isValidOrigin(String value) {
      if (value == null || value.isBlank() || value.contains("*") || value.equals("null")) {
        return false;
      }
      try {
        URI uri = URI.create(value);
        return ("http".equalsIgnoreCase(uri.getScheme())
                || "https".equalsIgnoreCase(uri.getScheme()))
            && uri.getHost() != null
            && uri.getUserInfo() == null
            && (uri.getRawPath() == null || uri.getRawPath().isEmpty())
            && uri.getRawQuery() == null
            && uri.getRawFragment() == null;
      } catch (IllegalArgumentException exception) {
        return false;
      }
    }
  }
}
