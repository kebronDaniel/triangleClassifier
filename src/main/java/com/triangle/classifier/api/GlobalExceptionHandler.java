package com.triangle.classifier.api;

import com.triangle.classifier.domain.InvalidTriangleException;
import jakarta.servlet.http.HttpServletRequest;
import java.net.URI;
import org.jspecify.annotations.Nullable;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.TypeMismatchException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.ServletWebRequest;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

@RestControllerAdvice
public class GlobalExceptionHandler extends ResponseEntityExceptionHandler {

  private static final String INVALID_REQUEST = "Invalid request";
  private static final String INVALID_TRIANGLE = "Invalid triangle";
  private static final String INTERNAL_ERROR = "Internal server error";

  private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

  @ExceptionHandler(InvalidTriangleException.class)
  public ResponseEntity<ProblemDetail> handleInvalidTriangleException(
      InvalidTriangleException exception, HttpServletRequest request) {

    ProblemDetail problemDetail =
        ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, exception.getMessage());
    problemDetail.setTitle(INVALID_TRIANGLE);
    problemDetail.setInstance(URI.create(request.getRequestURI()));

    return ResponseEntity.badRequest().body(problemDetail);
  }

  @ExceptionHandler(RepeatedParameterException.class)
  public ResponseEntity<ProblemDetail> handleRepeatedParameterException(
      RepeatedParameterException exception, HttpServletRequest request) {

    ProblemDetail problemDetail =
        ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, exception.getMessage());
    problemDetail.setTitle(INVALID_REQUEST);
    problemDetail.setInstance(URI.create(request.getRequestURI()));

    return ResponseEntity.badRequest().body(problemDetail);
  }

  @ExceptionHandler(Exception.class)
  public ResponseEntity<ProblemDetail> handleUnexpectedError(
      Exception ex, HttpServletRequest request) {
    ProblemDetail problemDetail =
        ProblemDetail.forStatusAndDetail(
            HttpStatus.INTERNAL_SERVER_ERROR, "An unexpected error occurred.");

    log.error("Unexpected error while processing request: {}", request.getRequestURI(), ex);
    problemDetail.setTitle(INTERNAL_ERROR);
    problemDetail.setInstance(URI.create(request.getRequestURI()));
    return ResponseEntity.internalServerError().body(problemDetail);
  }

  @Override
  protected @Nullable ResponseEntity<Object> handleTypeMismatch(
      TypeMismatchException ex, HttpHeaders headers, HttpStatusCode status, WebRequest request) {
    String detail = null;
    if (ex instanceof MethodArgumentTypeMismatchException typeMismatchException) {
      detail =
          "Parameter '%s' must be a number, but was '%s'."
              .formatted(typeMismatchException.getPropertyName(), typeMismatchException.getValue());
    }
    ProblemDetail problemDetail = ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, detail);
    problemDetail.setTitle(INVALID_REQUEST);
    problemDetail.setInstance(
        URI.create(((ServletWebRequest) request).getRequest().getRequestURI()));
    return handleExceptionInternal(ex, problemDetail, headers, status, request);
  }

  @Override
  protected @Nullable ResponseEntity<Object> handleMissingServletRequestParameter(
      MissingServletRequestParameterException ex,
      HttpHeaders headers,
      HttpStatusCode status,
      WebRequest request) {

    String detail = "Parameter '%s' is required.".formatted(ex.getParameterName());
    ProblemDetail problemDetail = ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, detail);
    problemDetail.setTitle(INVALID_REQUEST);
    problemDetail.setInstance(
        URI.create(((ServletWebRequest) request).getRequest().getRequestURI()));
    return handleExceptionInternal(ex, problemDetail, headers, status, request);
  }
}
