package io.sentinel.soc.info.api;

import io.sentinel.soc.info.application.ApplicationInfoService;
import io.sentinel.soc.info.application.ApplicationInfoService.ApplicationInfoResponse;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping(path = "/api/v1/info", produces = MediaType.APPLICATION_JSON_VALUE)
public class ApplicationInfoController {

  private final ApplicationInfoService applicationInfoService;

  public ApplicationInfoController(ApplicationInfoService applicationInfoService) {
    this.applicationInfoService = applicationInfoService;
  }

  @GetMapping
  public ApplicationInfoResponse getInformation() {
    return applicationInfoService.getInformation();
  }
}
