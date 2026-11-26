package com.triangle.classifier.domain;

public enum TriangleType {
    EQUILATERAL("Equilateral")
    ,ISOSCELES("Isosceles")
    ,SCALENE("Scalene");

    private final String displayName;

    private TriangleType(String displayName){
        this.displayName = displayName;
    }

    public String displayName() {
        return displayName;
    }

    @Override
    public String toString() {
        return displayName;
    }
}
