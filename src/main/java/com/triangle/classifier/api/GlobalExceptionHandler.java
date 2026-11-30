package com.triangle.classifier.api;

import com.triangle.classifier.domain.InvalidTriangleException;
import jakarta.servlet.http.HttpServletRequest;
import org.jspecify.annotations.Nullable;
import org.springframework.beans.TypeMismatchException;
import org.springframework.http.*;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.ServletWebRequest;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

import java.net.URI;

@RestControllerAdvice
public class GlobalExceptionHandler extends ResponseEntityExceptionHandler {

    private static final String INVALID_REQUEST = "Invalid request";
    private static final String INVALID_TRIANGLE = "Invalid triangle";
    private static final String INTERNAL_ERROR = "Internal server error";

    @ExceptionHandler(InvalidTriangleException.class)
    public ResponseEntity<ProblemDetail> handleInvalidTriangleException(InvalidTriangleException exception,
                                                                        HttpServletRequest request){

        ProblemDetail problemDetail = ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, exception.getMessage());
        problemDetail.setTitle(INVALID_TRIANGLE);
        problemDetail.setInstance(URI.create(request.getRequestURI()));

        return ResponseEntity.badRequest().body(problemDetail);
    }

    @Override
    protected @Nullable ResponseEntity<Object> handleTypeMismatch(TypeMismatchException ex, HttpHeaders headers,
                                                                  HttpStatusCode status, WebRequest request) {
        String detail = null;
        if (ex instanceof MethodArgumentTypeMismatchException typeMismatchException){
            detail = "Parameter '%s' must be a number, but was '%s'.".formatted(typeMismatchException.getPropertyName(),
                    typeMismatchException.getValue());
        }
        ProblemDetail problemDetail = ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST,detail);
        problemDetail.setTitle(INVALID_REQUEST);
        problemDetail.setInstance(URI.create(((ServletWebRequest) request).getRequest().getRequestURI()));
        return ResponseEntity.badRequest().body(problemDetail);
    }

    @Override
    protected @Nullable ResponseEntity<Object> handleMissingServletRequestParameter(
            MissingServletRequestParameterException ex, HttpHeaders headers, HttpStatusCode status, WebRequest request) {

        String detail = "Parameter '%s' is required.".formatted(ex.getParameterName());
        ProblemDetail problemDetail = ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST,detail);
        problemDetail.setTitle(INVALID_REQUEST);
        problemDetail.setInstance(URI.create(((ServletWebRequest) request).getRequest().getRequestURI()));
        return ResponseEntity.badRequest().body(problemDetail);
    }
}
