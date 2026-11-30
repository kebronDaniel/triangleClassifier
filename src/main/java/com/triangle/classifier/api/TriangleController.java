package com.triangle.classifier.api;

import com.triangle.classifier.domain.Triangle;
import com.triangle.classifier.domain.TriangleClassifier;
import com.triangle.classifier.domain.TriangleType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;

@RestController
@RequestMapping("/api/triangles")
public class TriangleController {

    private final TriangleClassifier triangleClassifier;

    public TriangleController(TriangleClassifier triangleClassifier) {
        this.triangleClassifier = triangleClassifier;
    }

    @GetMapping("/classification")
    public ClassificationResponse classify(@RequestParam BigDecimal a,
                                           @RequestParam BigDecimal b, @RequestParam BigDecimal c){
        Triangle triangle = new Triangle(a,b,c);
        TriangleType triangleType = triangleClassifier.classify(triangle);
        return ClassificationResponse.from(triangleType);
    }
}
