package com.triangle.classifier.domain;

import java.math.BigDecimal;

public class InvalidTriangleException extends RuntimeException {
    private InvalidTriangleException(String message) {
        super(message);
    }

    public static InvalidTriangleException missingSide(String side) {
        return new InvalidTriangleException("Side '%s' is required.".formatted(side));
    }

    public static InvalidTriangleException nonPositiveSide(String side, BigDecimal value) {
        return new InvalidTriangleException("Side '%s' must be greater than 0, but was %s.".formatted(side, value));
    }

    public static InvalidTriangleException sideOutOfRange(String side) {
        return new InvalidTriangleException(
                "Side '%s' must have at most %d significant digits, %d decimal places and a value no greater than %s."
                        .formatted(side, Triangle.MAX_PRECISION, Triangle.MAX_SCALE, "1e32"));
    }

    public static InvalidTriangleException notATriangle(BigDecimal a, BigDecimal b, BigDecimal c,
                                                        BigDecimal shortest, BigDecimal middle, BigDecimal longest) {
        return new InvalidTriangleException(
                "Sides %s, %s and %s do not form a triangle: %s + %s must be greater than %s."
                        .formatted(a, b, c, shortest, middle, longest));
    }
}
