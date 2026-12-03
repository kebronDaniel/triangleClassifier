package com.triangle.classifier.api;

/** Thrown when a query parameter appears more than once in the same request. */
public class RepeatedParameterException extends RuntimeException {

  public RepeatedParameterException(String parameterName) {
    super("Parameter '%s' must be given only once.".formatted(parameterName));
  }
}
