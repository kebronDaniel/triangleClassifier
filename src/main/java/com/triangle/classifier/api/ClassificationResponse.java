package com.triangle.classifier.api;

import com.triangle.classifier.domain.TriangleType;

public record ClassificationResponse(String type) {

    public static ClassificationResponse from(TriangleType type){
        return new ClassificationResponse(type.displayName());
    }
}
