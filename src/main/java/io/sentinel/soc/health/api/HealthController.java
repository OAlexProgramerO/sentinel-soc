package io.sentinel.soc.health.api;

import io.sentinel.soc.health.application.ReadinessService;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping(path = "/api/v1/health", produces = MediaType.APPLICATION_JSON_VALUE)
public class HealthController {

  private final ReadinessService readinessService;

  public HealthController(ReadinessService readinessService) {
    this.readinessService = readinessService;
  }

  @GetMapping("/live")
  public HealthResponse liveness() {
    return new HealthResponse("UP");
  }

  @GetMapping("/ready")
  public ResponseEntity<HealthResponse> readiness() {
    if (readinessService.isReady()) {
      return ResponseEntity.ok(new HealthResponse("UP"));
    }
    return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE)
        .body(new HealthResponse("DOWN"));
  }

  public record HealthResponse(String status) {}
}
