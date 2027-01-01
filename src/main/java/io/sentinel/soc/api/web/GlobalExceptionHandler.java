package io.sentinel.soc.api.web;

import io.sentinel.soc.asset.application.AssetInventoryFilterException;
import io.sentinel.soc.asset.domain.AssetNotFoundException;
import io.sentinel.soc.asset.domain.AssetPageRequestException;
import io.sentinel.soc.asset.domain.AssetStateConflictException;
import io.sentinel.soc.audit.application.AssetAuditHistoryFilterException;
import io.sentinel.soc.audit.application.AuditEventNotFoundException;
import io.sentinel.soc.shared.security.IdentityMappingException;
import io.sentinel.soc.shared.web.ProblemDetailsFactory;
import io.sentinel.soc.shared.web.RequestIdFilter;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.ConstraintViolationException;
import jakarta.validation.ElementKind;
import jakarta.validation.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.MethodParameter;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.validation.FieldError;
import org.springframework.validation.method.ParameterValidationResult;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.servlet.NoHandlerFoundException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

@RestControllerAdvice
@Order(Ordered.HIGHEST_PRECEDENCE)
public class GlobalExceptionHandler {

  private static final Logger LOGGER = LoggerFactory.getLogger(GlobalExceptionHandler.class);

  @ExceptionHandler(MethodArgumentNotValidException.class)
  public ResponseEntity<ProblemDetail> handleInvalidArgument(
      MethodArgumentNotValidException exception, HttpServletRequest request) {
    List<ProblemDetailsFactory.ValidationError> errors =
        sorted(
            exception.getBindingResult().getFieldErrors().stream()
                .map(GlobalExceptionHandler::toValidationError)
                .toList());
    return response(
        HttpStatus.BAD_REQUEST,
        "Request validation failed",
        "One or more request fields are invalid.",
        "VALIDATION_FAILED",
        request,
        errors);
  }

  @ExceptionHandler(ConstraintViolationException.class)
  public ResponseEntity<ProblemDetail> handleConstraintViolation(
      ConstraintViolationException exception, HttpServletRequest request) {
    List<ProblemDetailsFactory.ValidationError> errors = new ArrayList<>();
    exception
        .getConstraintViolations()
        .forEach(violation -> {
          String field =
              java.util.stream.StreamSupport.stream(
                      violation.getPropertyPath().spliterator(), false)
                  .filter(node -> node.getKind() == ElementKind.PARAMETER)
                  .map(Path.Node::getName)
                  .findFirst()
                  .orElse(null);
          if (field != null) {
            errors.add(new ProblemDetailsFactory.ValidationError(field, violation.getMessage()));
          }
        });
    return response(
        HttpStatus.BAD_REQUEST,
        "Request validation failed",
        "One or more request values are invalid.",
        "VALIDATION_FAILED",
        request,
        sorted(errors));
  }

  @ExceptionHandler(HandlerMethodValidationException.class)
  public ResponseEntity<ProblemDetail> handleHandlerMethodValidation(
      HandlerMethodValidationException exception, HttpServletRequest request) {
    List<ProblemDetailsFactory.ValidationError> errors =
        exception.getParameterValidationResults().stream()
            .flatMap(result ->
                result.getResolvableErrors().stream()
                    .map(error ->
                        new ProblemDetailsFactory.ValidationError(
                            parameterName(result), safeMessage(error.getDefaultMessage()))))
            .toList();
    return response(
        HttpStatus.BAD_REQUEST,
        "Request validation failed",
        "One or more request values are invalid.",
        "VALIDATION_FAILED",
        request,
        sorted(errors));
  }

  @ExceptionHandler(HttpMessageNotReadableException.class)
  public ResponseEntity<ProblemDetail> handleUnreadableMessage(
      HttpMessageNotReadableException exception, HttpServletRequest request) {
    return response(
        HttpStatus.BAD_REQUEST,
        "Malformed request",
        "The request body is missing or could not be read.",
        "MALFORMED_REQUEST",
        request,
        List.of());
  }

  @ExceptionHandler(MethodArgumentTypeMismatchException.class)
  public ResponseEntity<ProblemDetail> handleInvalidParameter(
      MethodArgumentTypeMismatchException exception, HttpServletRequest request) {
    return response(
        HttpStatus.BAD_REQUEST,
        "Invalid request parameter",
        "One or more request parameters are invalid.",
        "INVALID_PARAMETER",
        request,
        List.of(new ProblemDetailsFactory.ValidationError(exception.getName(), "Invalid value.")));
  }

  @ExceptionHandler(AssetInventoryFilterException.class)
  public ResponseEntity<ProblemDetail> handleInvalidInventoryFilter(
      AssetInventoryFilterException exception, HttpServletRequest request) {
    return response(
        HttpStatus.BAD_REQUEST,
        "Invalid asset filter",
        "One or more asset filter values are invalid.",
        "INVALID_PARAMETER",
        request,
        List.of(
            new ProblemDetailsFactory.ValidationError(exception.field(), exception.getMessage())));
  }

  @ExceptionHandler(AssetAuditHistoryFilterException.class)
  public ResponseEntity<ProblemDetail> handleInvalidAuditHistoryFilter(
      AssetAuditHistoryFilterException exception, HttpServletRequest request) {
    return response(
        HttpStatus.BAD_REQUEST,
        "Invalid asset filter",
        "One or more asset filter values are invalid.",
        "INVALID_PARAMETER",
        request,
        List.of(
            new ProblemDetailsFactory.ValidationError(exception.field(), exception.getMessage())));
  }

  @ExceptionHandler({NoHandlerFoundException.class, NoResourceFoundException.class})
  public ResponseEntity<ProblemDetail> handleNotFound(
      Exception exception, HttpServletRequest request) {
    return response(
        HttpStatus.NOT_FOUND,
        "Resource not found",
        "The requested resource does not exist.",
        "NOT_FOUND",
        request,
        List.of());
  }

  @ExceptionHandler(AuthenticationException.class)
  public ResponseEntity<ProblemDetail> handleAuthenticationRequired(
      AuthenticationException exception, HttpServletRequest request) {
    return response(
        HttpStatus.UNAUTHORIZED,
        "Authentication required",
        "Authentication is required to access this resource.",
        "UNAUTHENTICATED",
        request,
        List.of());
  }

  @ExceptionHandler(IdentityMappingException.class)
  public ResponseEntity<ProblemDetail> handleIdentityNotMapped(
      IdentityMappingException exception, HttpServletRequest request) {
    return response(
        HttpStatus.FORBIDDEN,
        "Access denied",
        "The authenticated identity is not mapped to an application actor.",
        "IDENTITY_NOT_MAPPED",
        request,
        List.of());
  }

  @ExceptionHandler(AssetNotFoundException.class)
  public ResponseEntity<ProblemDetail> handleAssetNotFound(
      AssetNotFoundException exception, HttpServletRequest request) {
    return response(
        HttpStatus.NOT_FOUND,
        "Asset not found",
        "The requested asset does not exist.",
        "ASSET_NOT_FOUND",
        request,
        List.of());
  }

  @ExceptionHandler(AuditEventNotFoundException.class)
  public ResponseEntity<ProblemDetail> handleAuditEventNotFound(
      AuditEventNotFoundException exception, HttpServletRequest request) {
    return response(
        HttpStatus.NOT_FOUND,
        "Audit event not found",
        "The requested asset audit event does not exist.",
        "AUDIT_EVENT_NOT_FOUND",
        request,
        List.of());
  }

  @ExceptionHandler(AssetStateConflictException.class)
  public ResponseEntity<ProblemDetail> handleAssetStateConflict(
      AssetStateConflictException exception, HttpServletRequest request) {
    return response(
        HttpStatus.CONFLICT,
        "Asset state conflict",
        "The requested operation is not valid for the asset's current state.",
        "ASSET_STATE_CONFLICT",
        request,
        List.of());
  }

  @ExceptionHandler(AssetPageRequestException.class)
  public ResponseEntity<ProblemDetail> handleInvalidAssetPage(
      AssetPageRequestException exception, HttpServletRequest request) {
    return response(
        HttpStatus.BAD_REQUEST,
        "Invalid page request",
        "Page must be from 0 through 1000 and size must be from 1 through 100.",
        "INVALID_PAGE_REQUEST",
        request,
        List.of());
  }

  @ExceptionHandler(Exception.class)
  public ResponseEntity<ProblemDetail> handleUnexpected(
      Exception exception, HttpServletRequest request) {
    String requestId = requestId(request);
    LOGGER.error(
        "Unhandled request failure requestId={} exceptionType={}",
        requestId,
        exception.getClass().getName());
    return response(
        HttpStatus.INTERNAL_SERVER_ERROR,
        "Internal server error",
        "The request could not be completed.",
        "INTERNAL_ERROR",
        request,
        List.of());
  }

  private static ProblemDetailsFactory.ValidationError toValidationError(FieldError error) {
    return new ProblemDetailsFactory.ValidationError(
        error.getField(), safeMessage(error.getDefaultMessage()));
  }

  private static String parameterName(ParameterValidationResult result) {
    MethodParameter parameter = result.getMethodParameter();
    String name = parameter.getParameterName();
    return name == null ? "parameter" : name;
  }

  private static String safeMessage(String message) {
    return message == null ? "Invalid value." : message;
  }

  private static List<ProblemDetailsFactory.ValidationError> sorted(
      List<ProblemDetailsFactory.ValidationError> errors) {
    return errors.stream()
        .sorted(
            Comparator.comparing(ProblemDetailsFactory.ValidationError::field)
                .thenComparing(ProblemDetailsFactory.ValidationError::message))
        .toList();
  }

  private static ResponseEntity<ProblemDetail> response(
      HttpStatus status,
      String title,
      String detail,
      String code,
      HttpServletRequest request,
      List<ProblemDetailsFactory.ValidationError> errors) {
    ProblemDetail problem =
        ProblemDetailsFactory.create(status, title, detail, code, requestId(request), errors);
    return ResponseEntity.status(status).body(problem);
  }

  private static String requestId(HttpServletRequest request) {
    Object requestId = request.getAttribute(RequestIdFilter.ATTRIBUTE_NAME);
    return requestId instanceof String value ? value : null;
  }
}
