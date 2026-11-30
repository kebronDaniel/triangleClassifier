package com.triangle.classifier.api;

import com.triangle.classifier.domain.InvalidTriangleException;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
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
}
