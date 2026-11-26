package com.triangle.classifier.domain;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import java.math.BigDecimal;
import static org.junit.jupiter.api.Assertions.assertEquals;

class TriangleClassifierTest {

    @ParameterizedTest
    @CsvSource({
            "3, 3, 3, Equilateral",
            "3.0, 3, 3.00, Equilateral",
            "3, 3, 4, Isosceles",
            "4, 3, 3, Isosceles",
            "4, 3, 4, Isosceles",
            "4, 3.0, 3.00, Isosceles",
            "3, 4, 5, Scalene",
            "0.3, 0.4, 0.5, Scalene",
    })
    void shouldClassifyTriangles(BigDecimal a, BigDecimal b, BigDecimal c, String expectedType){
        TriangleClassifier classifier = new TriangleClassifier();
        Triangle triangle = new Triangle(a,b,c);
        assertEquals(expectedType, classifier.classify(triangle).displayName());
    }

}