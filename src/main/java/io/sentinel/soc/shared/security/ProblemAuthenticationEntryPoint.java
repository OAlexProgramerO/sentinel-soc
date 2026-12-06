package io.sentinel.soc.shared.security;

import com.fasterxml.jackson.databind.ObjectMapper;
import io.sentinel.soc.shared.web.ProblemDetailsFactory;
import io.sentinel.soc.shared.web.RequestIdFilter;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.stereotype.Component;

@Component
public class ProblemAuthenticationEntryPoint implements AuthenticationEntryPoint {

  private final ObjectMapper objectMapper;

  public ProblemAuthenticationEntryPoint(ObjectMapper objectMapper) {
    this.objectMapper = objectMapper;
  }

  @Override
  public void commence(
      HttpServletRequest request,
      HttpServletResponse response,
      AuthenticationException exception)
      throws IOException, ServletException {
    writeProblem(request, response, HttpStatus.UNAUTHORIZED, "UNAUTHENTICATED");
  }

  static void writeProblem(
      HttpServletRequest request,
      HttpServletResponse response,
      HttpStatus status,
      String code,
      ObjectMapper objectMapper)
      throws IOException {
    Object requestId = request.getAttribute(RequestIdFilter.ATTRIBUTE_NAME);
    var problem =
        ProblemDetailsFactory.create(
            status,
            status == HttpStatus.UNAUTHORIZED ? "Authentication required" : "Access denied",
            status == HttpStatus.UNAUTHORIZED
                ? "Authentication is required to access this resource."
                : "You are not allowed to access this resource.",
            code,
            requestId instanceof String value ? value : null,
            java.util.List.of());
    response.setStatus(status.value());
    response.setContentType(MediaType.APPLICATION_PROBLEM_JSON_VALUE);
    response.setCharacterEncoding(java.nio.charset.StandardCharsets.UTF_8.name());
    objectMapper.writeValue(response.getOutputStream(), problem);
  }

  private void writeProblem(
      HttpServletRequest request, HttpServletResponse response, HttpStatus status, String code)
      throws IOException {
    writeProblem(request, response, status, code, objectMapper);
  }
}
