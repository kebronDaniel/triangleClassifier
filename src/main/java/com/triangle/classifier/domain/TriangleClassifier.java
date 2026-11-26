package com.triangle.classifier.domain;

import org.springframework.stereotype.Service;

@Service
public class TriangleClassifier {
    public TriangleType classify(Triangle triangle) {
        if (isEquilateral(triangle)) return TriangleType.EQUILATERAL;
        if (isIsosceles(triangle)) return TriangleType.ISOSCELES;
        return TriangleType.SCALENE;
    }

    private boolean isEquilateral(Triangle triangle){
        return triangle.a().compareTo(triangle.b()) == 0
                && triangle.b().compareTo(triangle.c()) == 0;
    }

    private boolean isIsosceles(Triangle triangle){
        return triangle.a().compareTo(triangle.b()) == 0
                || triangle.b().compareTo(triangle.c()) == 0
                || triangle.c().compareTo(triangle.a()) == 0;
    }
}
