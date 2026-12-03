# Triangle Classifier

A Spring Boot REST API that classifies a triangle by the lengths of its three
sides as **Equilateral**, **Isosceles** or **Scalene**.

The full design, with the alternatives considered and the reasons for each
decision, is in [DESIGN.md](DESIGN.md).

## Quick start

Requirements: **JDK 21**. The Gradle wrapper is included, so Gradle does not
need to be installed.

```bash
# run the tests
./gradlew test

# build and run the executable jar (http://localhost:8080)
./gradlew bootJar
java -jar build/libs/triangle-classifier-0.0.1-SNAPSHOT.jar

# or run straight from the source
./gradlew bootRun

# try it
curl "http://localhost:8080/api/triangles/classification?a=3&b=4&c=5"
# {"type":"Scalene"}
```

## API

```
GET /api/triangles/classification?a={number}&b={number}&c={number}
```

| Request | Status | Body |
|---|---|---|
| `a=3&b=3&c=3` | 200 | `{"type":"Equilateral"}` |
| `a=3&b=3&c=5` | 200 | `{"type":"Isosceles"}` |
| `a=3&b=4&c=5` | 200 | `{"type":"Scalene"}` |
| `a=2.0&b=2.00&c=2.000` | 200 | `{"type":"Equilateral"}` |
| `a=1&b=2&c=10` | 400 | the sides do not form a triangle |
| `a=1&b=2&c=3` | 400 | flat triangle, rejected |
| `a=0&b=4&c=5` | 400 | sides must be greater than 0 |
| `a=abc&b=4&c=5` | 400 | `a` is not a number |
| `a=3&b=4` | 400 | `c` is required |
| `a=3&a=4&b=4&c=5` | 400 | `a` given more than once |
| `a=1e40&b=4&c=5` | 400 | value out of the supported range |

Every error uses the same format, RFC 9457 Problem Details
(`application/problem+json`):

```json
{
  "title": "Invalid triangle",
  "status": 400,
  "detail": "Sides 1, 2 and 3 do not form a triangle: 1 + 2 must be greater than 3.",
  "instance": "/api/triangles/classification"
}
```

`title` is a fixed label for the kind of error. `detail` says exactly what was
wrong with this request. Unknown URLs return 404, other HTTP methods return
405, and unexpected failures return a 500 with a generic message. The
exception is logged on the server and never sent to the client.

## Key decisions

| Decision | Why | Design |
|---|---|---|
| REST API rather than a command-line program | Spring Web was already set up, and an HTTP API is a realistic production shape. | §4.1 |
| `BigDecimal`, not `double` | Exact decimals: `0.1, 0.2, 0.3` is correctly rejected as flat, and `2.0` equals `2.00` without an epsilon. Sides are limited in size so a request can't exhaust memory. | §5.2 |
| Validation in the domain | `Triangle` is a record that checks itself in its constructor, so an invalid triangle can never exist and the classifier never re-checks. | §5.3, §5.4 |
| Flat triangles rejected | `1, 2, 3` encloses no area, so it isn't a triangle. | §5.3 |
| One global error handler | Every error, expected or not, comes back in the same format. | §5.7 |
| Repeated parameters rejected | `a=3&a=4` would otherwise silently use the first value. | §5.7 |

## Structure

```
com.triangle.classifier
├── domain/   Triangle, TriangleType, TriangleClassifier, InvalidTriangleException
│             the triangle rules, with no HTTP types
└── api/      TriangleController, ClassificationResponse, GlobalExceptionHandler,
              SingleValueParameterInterceptor, WebConfig
              translates HTTP to and from the domain
```

`api` depends on `domain`, never the other way round. A new classification,
such as right-angled, is added in `domain` without touching the web layer.

## Tests

| Class | Level | Covers |
|---|---|---|
| `TriangleTest` | unit | validation: positive sides, size limits accepted exactly at and rejected just past each boundary, triangle inequality, flat triangles |
| `TriangleClassifierTest` | unit | each type, isosceles in every side order, decimals |
| `TriangleControllerTest` | `@WebMvcTest` | the HTTP contract, status codes and error responses |
| `GlobalExceptionHandlerTest` | `@WebMvcTest` | the 500 catch-all leaks nothing, and 404 and 405 still work |
| `TriangleClassifierApplicationTest` | `@SpringBootTest` | the application starts |

## Use of AI

I used Claude Code as a pair programmer, under direction:
- **Design first:** I compared the approaches and made the decisions in
  [DESIGN.md](DESIGN.md) before any code was written.
- **Small, reviewed steps:** code was generated one class at a time against
  the design, and I read and checked each piece before moving on.
- **Tests as the check:** every behaviour in the design is pinned down by a
  test, so the generated code is verified by running it, not trusted. Where a
  test was added, I also checked that it fails when the code it covers is
  broken.

## Limitations and possible extensions

- Each side is limited to 32 significant digits, 32 decimal places and a value
  of at most 1e32.
- One classification per request; there is no batch endpoint.
- Possible next steps: right-angled classification, a health endpoint
  (Spring Boot Actuator), an OpenAPI description, and a Dockerfile with a CI
  workflow.
