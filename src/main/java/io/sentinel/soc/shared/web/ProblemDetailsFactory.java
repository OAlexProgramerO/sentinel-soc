package io.sentinel.soc.shared.web;

import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;

public final class ProblemDetailsFactory {

  private ProblemDetailsFactory() {}

  public static ProblemDetail create(
      HttpStatus status,
      String title,
      String detail,
      String code,
      String requestId,
      List<ValidationError> errors) {
    ProblemDetail problem = ProblemDetail.forStatusAndDetail(status, detail);
    problem.setTitle(title);
    problem.setProperty("code", code);
    if (requestId != null) {
      problem.setProperty("requestId", requestId);
    }
    if (errors != null && !errors.isEmpty()) {
      problem.setProperty("errors", errors);
    }
    return problem;
  }

  public record ValidationError(String field, String message) {}
}
