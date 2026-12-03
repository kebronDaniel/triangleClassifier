package com.triangle.classifier.api;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.servlet.HandlerInterceptor;

/**
 * Rejects a request that repeats a query parameter, such as {@code a=3&a=4}. Spring would otherwise
 * bind only the first value to a single-valued parameter and silently ignore the rest.
 */
class SingleValueParameterInterceptor implements HandlerInterceptor {

  @Override
  public boolean preHandle(
      HttpServletRequest request, HttpServletResponse response, Object handler) {
    if (!(handler instanceof HandlerMethod)) {
      return true; // not a controller method, e.g. an unknown URL that should stay a 404
    }
    request
        .getParameterMap()
        .forEach(
            (name, values) -> {
              if (values.length > 1) {
                throw new RepeatedParameterException(name);
              }
            });
    return true;
  }
}
