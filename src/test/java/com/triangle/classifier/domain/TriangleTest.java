package com.triangle.classifier.domain;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.math.BigDecimal;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class TriangleTest {

  @Test
  void createValidTriangleForValidInput() {
    BigDecimal a = new BigDecimal("3");
    BigDecimal b = new BigDecimal("4");
    BigDecimal c = new BigDecimal("5");

    assertDoesNotThrow(() -> new Triangle(a, b, c));
  }

  @Test
  void rejectNegativeSideA() {
    BigDecimal a = new BigDecimal("-3");
    BigDecimal b = new BigDecimal("4");
    BigDecimal c = new BigDecimal("5");

    InvalidTriangleException exception =
        assertThrows(InvalidTriangleException.class, () -> new Triangle(a, b, c));
    assertEquals("Side 'a' must be greater than 0, but was -3.", exception.getMessage());
  }

  @Test
  void rejectZeroSideB() {
    BigDecimal a = new BigDecimal("3");
    BigDecimal b = new BigDecimal("0");
    BigDecimal c = new BigDecimal("4");

    InvalidTriangleException exception =
        assertThrows(InvalidTriangleException.class, () -> new Triangle(a, b, c));
    assertEquals("Side 'b' must be greater than 0, but was 0.", exception.getMessage());
  }

  @Test
  void rejectZeroWithDecimalsSideC() {
    BigDecimal a = new BigDecimal("3");
    BigDecimal b = new BigDecimal("1");
    BigDecimal c = new BigDecimal("0.000");

    InvalidTriangleException exception =
        assertThrows(InvalidTriangleException.class, () -> new Triangle(a, b, c));
    assertEquals("Side 'c' must be greater than 0, but was 0.000.", exception.getMessage());
  }

  @ParameterizedTest(name = "accepts {0}, {1}, {2}")
  @CsvSource({
    // exactly 32 significant digits
    "99999999999999999999999999999999, 99999999999999999999999999999999, 99999999999999999999999999999999",
    // exactly 32 decimal places
    "0.00000000000000000000000000000001, 1, 1",
    // exactly the maximum value
    "1E+32, 1E+32, 1E+32",
    // a negative scale is allowed, because the value limit already bounds it
    "2E+2, 2E+2, 2E+2",
  })
  void acceptSidesAtTheSizeLimits(BigDecimal a, BigDecimal b, BigDecimal c) {
    assertDoesNotThrow(() -> new Triangle(a, b, c));
  }

  @Test
  void rejectTooManyDigits() {
    BigDecimal a = new BigDecimal("1.00000000000000000000000000000000");
    BigDecimal b = new BigDecimal("1");
    BigDecimal c = new BigDecimal("1");

    assertThrows(InvalidTriangleException.class, () -> new Triangle(a, b, c));
  }

  @Test
  void rejectTooManyDecimalPlaces() {
    BigDecimal a = new BigDecimal("1");
    BigDecimal b = new BigDecimal("0.000000000000000000000000000000001");
    BigDecimal c = new BigDecimal("1");

    assertThrows(InvalidTriangleException.class, () -> new Triangle(a, b, c));
  }

  @Test
  void rejectValueTooLarge() {
    BigDecimal a = new BigDecimal("1E+33");
    BigDecimal b = new BigDecimal("1E+33");
    BigDecimal c = new BigDecimal("1E+33");

    assertThrows(InvalidTriangleException.class, () -> new Triangle(a, b, c));
  }

  @Test
  void rejectNullValue() {
    BigDecimal a = new BigDecimal("1");
    BigDecimal b = new BigDecimal("4");
    BigDecimal c = null;

    assertThrows(InvalidTriangleException.class, () -> new Triangle(a, b, c));
  }

  @Test
  void rejectInvalidTriangle() {
    BigDecimal a = new BigDecimal("1");
    BigDecimal b = new BigDecimal("10");
    BigDecimal c = new BigDecimal("2");

    InvalidTriangleException exception =
        assertThrows(InvalidTriangleException.class, () -> new Triangle(a, b, c));
    assertEquals(
        "Sides 1, 10 and 2 do not form a triangle: 1 + 2 must be greater than 10.",
        exception.getMessage());
  }

  @Test
  void rejectFlatTriangle() {
    BigDecimal a = new BigDecimal("1");
    BigDecimal b = new BigDecimal("2");
    BigDecimal c = new BigDecimal("3");

    assertThrows(InvalidTriangleException.class, () -> new Triangle(a, b, c));
  }
}
