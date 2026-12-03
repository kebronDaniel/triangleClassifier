# Triangle Classifier: Design

The design of a small, production-ready Spring Boot REST API that classifies a
triangle by the lengths of its three sides as **Equilateral**, **Isosceles** or
**Scalene**. For a short overview and how to run it, see [README.md](README.md).

> **Status: Implemented.**
> This document is the full design, including the alternatives that were
> rejected. The API and run sections describe the actual behaviour, verified
> with the test suite and `curl` against the running jar.

---

## 1. Context and intent

This is the coding exercise for the BMS technical interview. The brief
(`BMS Technical Interview_ Coding Exercise Brief.pdf`) asks for:

- **Objective:** a production-ready, executable Java application that
  classifies a triangle by its side lengths.
- **Input:** three numbers representing the side lengths.
- **Output:** `"Equilateral"`, `"Isosceles"` or `"Scalene"`.

The problem itself is simple on purpose. The interview will cover:

| Interview focus | How this design addresses it |
|---|---|
| Rationale for the solution | Every major decision and its alternatives are written down below (§4, §5). |
| Code quality and use of AI | Small classes with one job each, every behaviour pinned down by a test, AI output reviewed against this design (§11). |
| Design decisions and trade-offs | The alternatives that were rejected, and why, are kept in §4 and §5. |
| Naming | Clear domain names, and the misspelled package and project names are fixed (§6.4). |
| Structure | Layered: the triangle rules are separate from HTTP, and the web layer stays at the edge (§6). |

## 2. Goals, non-goals, anti-goals

**Goals**
- Classify any valid triangle given as three positive numbers, including decimals.
- Reject invalid input with a clear, standard HTTP error response. Invalid
  input means missing values, values that aren't numbers, zero or negative
  sides, and lengths that can't form a triangle.
- Keep the triangle rules separate from the web layer and easy to unit-test.
- Make it trivial to run: one command to start, one `curl` to try it.
- Test it well enough that the tests themselves are worth showing in the interview.

**Non-goals** (deliberately left out of scope)
- Persistence, authentication, UI, or multiple API versions.
- Other classifications (right-angled, obtuse, acute). The structure allows
  for them, but they are not built.
- Containerisation, CI pipeline, OpenAPI/Swagger UI, or Actuator. These are
  listed as possible extensions in §12.

**Anti-goals** (the design fails if any of these happen, even if the code works)
- **Over-engineering:** patterns or layers that a three-way classification
  doesn't need, such as a strategy class per triangle type.
- **Floating-point tolerance hacks:** equality decided by an arbitrary epsilon.
- **HTTP in the domain:** request, response or status-code concerns inside the triangle rules.
- **Silent acceptance of nonsense:** for example, classifying `1, 2, 10` as "Scalene".

## 3. Constraints

- Java 21, Spring Boot 4.2 with `spring-boot-starter-webmvc` (already set up),
  Gradle wrapper.
- No new runtime dependencies are needed.
- The output text must match the brief exactly: `Equilateral`, `Isosceles`, `Scalene`.

## 4. Approaches considered

### 4.1 How the application is exposed

| Option | Verdict |
|---|---|
| Command line (`java -jar app.jar 3 4 5`) | Simplest to run, but it wastes the Spring web setup that's already in place. |
| **REST API** | **Chosen.** Spring web is already set up, and an HTTP API is a realistic "production" shape. |

### 4.2 Overall structure

| Option | Description | Trade-off | Verdict |
|---|---|---|---|
| A. Logic in the controller | One `@RestController` method validates and classifies. | Fastest to write, but mixes HTTP with the triangle rules, which can only be tested through Spring. | Rejected: weak on structure. |
| **B. Layered, domain separate from the web layer** | Controller → `Triangle` / `TriangleClassifier`; validation lives in the domain; errors are mapped in one place. | About six small files. Easy to test and extend. | **Chosen.** |
| C. Strategy per type | One rule class per classification, tried in order. | Open for extension, but over-engineered for three fixed types. | Rejected. Kept as a talking point: what we'd move to if the number of classifications grew. |

**"Free of Spring" means** that the triangle rules (`Triangle`, `TriangleType`,
`InvalidTriangleException`, and the logic in `TriangleClassifier`) don't
depend on HTTP or Spring web types. Only the outer layer (controller and error
handler) knows about requests, responses and status codes. The one pragmatic
exception is a single `@Service` annotation on `TriangleClassifier`, so that
Spring can inject it (§5.8).

The real benefit is **separation of concerns**: the controller translates HTTP,
and the domain decides what a triangle is. Because of that split, the rules can
be unit-tested with plain JUnit (`new TriangleClassifier()`, no Spring context).
That works even with the `@Service` annotation, because an annotation is only
metadata. Testability comes from keeping the logic out of the controller
(approach B rather than A), not from avoiding annotations.

## 5. Key design decisions

### 5.1 Endpoint: `GET` with query parameters
`GET /api/triangles/classification?a=3&b=4&c=5`

`GET` fits HTTP semantics because classification is a read-only operation: it
computes a result and changes nothing on the server. It is safe and idempotent.
`GET` responses are also cacheable under HTTP semantics, although whether
anything actually caches them depends on cache configuration and response
headers. This application does not add caching or cache headers. It's also
easy to try from a browser or `curl`.
*Alternative considered:* `POST` with a JSON body `{"a":3,"b":4,"c":5}`. It is
more common for "submitting data", but it is semantically weaker here, because
nothing is created.

### 5.2 Number type: `BigDecimal`, not `double` or `int`
- `int` would reject `2.5`, but the brief says "three numbers".
- `double` can't represent many decimals exactly (`0.1 + 0.2 != 0.3`). The
  triangle rule (`a + b > c`) and the equality checks would then need an
  arbitrary tolerance, which is an anti-goal.
- `BigDecimal` represents exactly what the caller typed. Comparisons use
  `compareTo`, never `equals`, so `2.0` and `2.00` count as equal.
- As a bonus, `NaN` and `Infinity` can't be parsed into a `BigDecimal`, so they
  are rejected automatically.

**Input size limit.** An unbounded `BigDecimal` is a resource-exhaustion risk.
For example, adding `1e999999999` to `1e-999999999` produces a number with
about two billion digits. Each side is therefore checked against three limits,
using `BigDecimal`'s own `precision()` and `scale()` **directly on the value as
the caller sent it**:

| Rule | Check | Meaning |
|---|---|---|
| At most 32 significant digits | `precision() <= 32` | the number of digits in the unscaled value |
| At most 32 decimal places | `scale() <= 32` | the number of digits after the decimal point |
| Value no greater than 1e32 | `compareTo(1E+32) <= 0` | bounds the magnitude, which also bounds negative scales |

**How scale and precision are read.** `BigDecimal` keeps exactly what was typed:

| Input | Precision | Scale | Notes |
|---|---|---|---|
| `2` | 1 | 0 | |
| `2.00` | 3 | 2 | trailing zeros are kept |
| `2.000` | 4 | 3 | |
| `2E+2` (= 200) | 1 | −2 | scientific notation can give a **negative** scale |
| `0.001` | 1 | 3 | leading zeros are not significant |

**Decision: trailing zeros count towards the limits.** No normalisation
(`stripTrailingZeros()`) is done before checking. This keeps the rule simple
and predictable: the limits apply to the value exactly as sent. As a result,
`2.` followed by 33 zeros is rejected even though it equals `2`, and `1`
followed by 32 zeros (33 digits) is rejected while `1E+32` is accepted. Both
are far outside realistic input, and the error message states the limits.
A negative scale is always allowed, because the value limit already bounds it.

With these limits, adding or comparing any two sides involves at most about
64 digits, so the arithmetic stays cheap.

Values outside these limits get a `400`. The limits are named constants in
`Triangle`.

### 5.3 What counts as a valid triangle
A `Triangle` can only be created if all of the following hold:
1. All three sides are present.
2. Every side is **> 0**.
3. Each side is within the size limits in §5.2.
4. **Strict triangle inequality:** sorting the sides ascending as `x ≤ y ≤ z`,
   `x + y > z`. Only the largest side needs checking.

**Flat ("degenerate") triangles are rejected.** For example `1, 2, 3`, where
`1 + 2 = 3`: the three points lie on a line and enclose no area, so this is not
a triangle. *(Decided: rejected with 400. In code, it is `>` rather than `≥`.)*

### 5.4 Validation lives in the domain
`Triangle` is a Java `record` whose compact constructor enforces §5.3 and throws
`InvalidTriangleException` with a specific, readable message. As a result:
- An invalid `Triangle` can never exist, so the classifier never re-checks input.
- The rules hold no matter how the domain is called (HTTP, CLI, tests).

**Why a `record`:** a triangle is a value with no identity of its own. A
record gives an immutable object with final fields, accessors, `toString`
and `hashCode` for free, and its compact constructor is the natural single
place for validation.
*One detail to know:* a record's built-in `equals` compares `BigDecimal`
components with `BigDecimal.equals`, which treats `2.0` and `2.00` as
different. Nothing in the design compares whole `Triangle`s, and the
classifier always compares sides with `compareTo`, so this causes no bug.
But it is the reason `compareTo` is used everywhere.

*Alternative considered:* Bean Validation annotations (`@Positive`) on the
controller parameters. It's good for simple field rules, but it can't express
the triangle inequality across fields, and it would split validation between
two places.

### 5.5 Classification
Compare the sides pair by pair, always with `compareTo`, most specific first:
- all three sides equal (`a = b` and `b = c`) → `EQUILATERAL`
- any one pair equal (`a = b`, `b = c` or `c = a`) → `ISOSCELES`
- otherwise → `SCALENE`

Equilateral is **not** also reported as isosceles. The brief expects exactly one
answer, so the most specific one wins.

`TriangleType` is an enum with a display name:
`EQUILATERAL("Equilateral")`, `ISOSCELES("Isosceles")`, `SCALENE("Scalene")`.

### 5.6 Response format
Success, `200 OK`, `application/json`:
```json
{ "type": "Scalene" }
```
`ClassificationResponse` is a record built from `TriangleType.displayName()`,
so the API text matches the brief exactly and the enum constant names stay
internal.
*Alternative considered:* plain-text `Scalene`. It's simpler, but JSON can gain
fields later without breaking clients.

### 5.7 Errors: one global handler, one consistent format
**Every** error the API returns, expected or not, comes from a single
`GlobalExceptionHandler` and uses the same shape: RFC 9457 Problem Details
(`application/problem+json`), built with Spring's `ProblemDetail`.

```json
{
  "title": "Invalid triangle",
  "status": 400,
  "detail": "Sides 1, 2 and 10 do not form a triangle: 1 + 2 must be greater than 10.",
  "instance": "/api/triangles/classification"
}
```
The `type` member is left out because it has its default value, `about:blank`,
which RFC 9457 allows clients to assume when it is absent.

**Message convention**
- **`title`** is a short, *fixed* label for the category of error. Clients can
  rely on it, and it never contains request data.
- **`detail`** is one full sentence saying exactly what was wrong with *this*
  request and, where helpful, how to fix it. It names the parameter and the
  value it received.
- The titles and message templates are defined **in one place**: constants in
  `GlobalExceptionHandler` for the web errors, and in
  `InvalidTriangleException`'s factory methods for the domain errors. The
  wording therefore can't drift between handlers.

| Cause | Status | `title` | Example `detail` | Handled by |
|---|---|---|---|---|
| Missing parameter (`?a=3&b=4`) | 400 | Invalid request | `Parameter 'c' is required.` | overridden `handleMissingServletRequestParameter` |
| Not a number (`a=abc`, `a=NaN`) | 400 | Invalid request | `Parameter 'a' must be a number, but was 'abc'.` | overridden `handleTypeMismatch` |
| Zero or negative side | 400 | Invalid triangle | `Side 'a' must be greater than 0, but was -3.` | `@ExceptionHandler(InvalidTriangleException)` |
| Side too large or too precise | 400 | Invalid triangle | `Side 'a' must have at most 32 significant digits, 32 decimal places and a value no greater than 1e32.` | same |
| Repeated parameter (`a=3&a=4`) | 400 | Invalid request | `Parameter 'a' must be given only once.` | `@ExceptionHandler(RepeatedParameterException)`, thrown by `SingleValueParameterInterceptor` |
| Breaks the triangle rule (including flat) | 400 | Invalid triangle | `Sides 1, 2 and 3 do not form a triangle: 1 + 2 must be greater than 3.` | same |
| Unknown URL / wrong HTTP method | 404 / 405 | Spring's standard title | Spring's standard detail, such as `Method 'POST' is not supported.` (no `instance`) | inherited from `ResponseEntityExceptionHandler` |
| **Anything unexpected** | **500** | Internal server error | `An unexpected error occurred.` | **`@ExceptionHandler(Exception.class)` catch-all** |

**How `GlobalExceptionHandler` is built**
- It is a `@RestControllerAdvice` that **extends `ResponseEntityExceptionHandler`**,
  so Spring's own framework errors (404, 405, 415, …) already return Problem
  Details with the correct status.
- It **overrides** the two inherited handlers we rely on (missing parameter and
  type mismatch) only to replace Spring's default wording, such as
  `Failed to convert 'a' with value: 'abc'`, with our message convention.
- A **catch-all `@ExceptionHandler(Exception.class)`** turns any unexpected
  exception into a 500 in the same format. It:
  - **never** puts the exception message, class name or stack trace in the
    response, because those can leak internals;
  - **logs the full exception at `ERROR`** with SLF4J, so the 500 can still be
    investigated on the server.
- **Spring's own errors keep their correct status.** Spring is expected to
  pick the most specific matching handler, so the inherited handlers for 404,
  405 and the rest should win over the catch-all. This was **verified, not
  assumed**, because a catch-all that swallowed framework exceptions would
  silently turn 404s and 405s into 500s. The 404, 405 and 500 tests in §8
  prove it.
- Expected client errors (the 400s) are **not** logged at `ERROR`, because
  they are normal traffic, not faults. At most they're logged at `DEBUG`.

**Repeated parameters are rejected.** For `a=3&a=4`, Spring would bind the
first value and silently ignore the second, so the answer would depend on the
order of the query string. `SingleValueParameterInterceptor`, registered for
`/api/**` in `WebConfig`, rejects any repeated parameter before the controller
runs. It only checks requests that reach a controller method, so an unknown
URL stays a 404. An interceptor keeps this HTTP concern out of both the
controller signature and the domain.

*Alternative considered:* leave unexpected errors to Spring Boot's default
error handling. It works, but those responses come back in a different JSON
shape from our 400s, and what they include depends on configuration. Clients
would then need two error formats.

### 5.8 Wiring: the classifier is injected
`TriangleClassifier` is annotated with **`@Service`**, and the controller
receives it through its constructor (constructor injection, no `@Autowired`
on fields).

**Why `@Service` rather than `@Component`:** both register the class as a
bean in exactly the same way, because `@Service` is a specialisation of
`@Component`. `@Service` also tells the reader *what* the class is: a
stateless piece of business logic. `@Component` is the generic choice for
classes that fit no clearer role.

*Alternatives considered:*
- **No annotation, plus a `@Configuration` class with a `@Bean` method.**
  This keeps `domain/` completely free of Spring imports, at the cost of an
  extra class. It's equally testable. It was rejected as unnecessary ceremony
  for a project this size, in keeping with the brief's "approach it
  pragmatically". It's still worth mentioning in the interview as the option
  if the domain ever had to be shared outside Spring.
- **`new TriangleClassifier()` inside the controller.** No annotation either,
  but the controller would be tied to a concrete instance, and `@WebMvcTest`
  couldn't replace it with a `@MockitoBean`.

## 6. Structure

### 6.1 Package layout
```
src/main/java/com/triangle/classifier/
├── TriangleClassifierApplication.java     @SpringBootApplication entry point
├── domain/                                 triangle rules, no HTTP/web types
│   ├── Triangle.java                       record(a, b, c), validates in constructor
│   ├── TriangleType.java                   enum with displayName
│   ├── TriangleClassifier.java             @Service; classify(Triangle) → TriangleType
│   └── InvalidTriangleException.java       extends RuntimeException
├── api/                                    HTTP layer
│   ├── TriangleController.java             GET /api/triangles/classification
│   ├── ClassificationResponse.java         record(String type)
│   ├── GlobalExceptionHandler.java         all errors → ProblemDetail; catch-all 500
│   ├── SingleValueParameterInterceptor.java rejects a repeated query parameter
│   ├── RepeatedParameterException.java     thrown by the interceptor
│   └── WebConfig.java                      registers the interceptor for /api/**

src/test/java/com/triangle/classifier/
├── TriangleClassifierApplicationTest.java  context loads
├── domain/
│   ├── TriangleTest.java                   validation rules
│   └── TriangleClassifierTest.java         classification rules
└── api/
    ├── TriangleControllerTest.java         @WebMvcTest: HTTP contract and errors
    └── GlobalExceptionHandlerTest.java     @WebMvcTest: 500 catch-all, 404/405 preserved
```

### 6.2 Dependency direction
```
api ──► domain
```
`domain` depends on nothing else in the application. `api` depends on
`domain`, never the other way round.

### 6.3 Request flow
```
GET /api/triangles/classification?a=3&b=4&c=5
  → SingleValueParameterInterceptor  400 if any parameter is repeated
  → TriangleController   Spring binds a, b, c to BigDecimal (400 if missing or not a number)
  → new Triangle(a,b,c)  validates (InvalidTriangleException → 400)
  → TriangleClassifier   returns TriangleType.SCALENE
  → ClassificationResponse("Scalene")  → 200 {"type":"Scalene"}
```

### 6.4 Clean-up of the existing scaffold (done)
- Deleted `src/main/java/com/triangle/triangleClassfier/test/TriangleClassifier.java`.
  It is a stub in a package called `test` inside production code, and its
  `int` signature is wrong for this design.
- Fixed the misspelling "Classfier" → "Classifier":
  - package `com.triangle.triangleClassfier` → `com.triangle.classifier`
  - `TriangleClassfierApplication` → `TriangleClassifierApplication` (and its test)
  - `settings.gradle`: `rootProject.name = 'triangle-classifier'`
  - `application.yaml`: `spring.application.name: triangle-classifier`
  - The local folder name doesn't matter to the build, so it can stay.

## 7. API reference

**Classify a triangle**
```
GET /api/triangles/classification?a={number}&b={number}&c={number}
```

| Request | Status | Body |
|---|---|---|
| `a=3&b=3&c=3` | 200 | `{"type":"Equilateral"}` |
| `a=3&b=3&c=5` | 200 | `{"type":"Isosceles"}` |
| `a=3&b=4&c=5` | 200 | `{"type":"Scalene"}` |
| `a=2.5&b=2.50&c=4` | 200 | `{"type":"Isosceles"}` |
| `a=2.0&b=2.00&c=2.000` | 200 | `{"type":"Equilateral"}` |
| `a=1&b=2&c=10` | 400 | Problem: triangle inequality |
| `a=1&b=2&c=3` | 400 | Problem: degenerate (flat) |
| `a=0&b=4&c=5` | 400 | Problem: sides must be positive |
| `a=-3&b=4&c=5` | 400 | Problem: sides must be positive |
| `a=abc&b=4&c=5` | 400 | Problem: `a` is not a number |
| `a=3&b=4` | 400 | Problem: `c` is required |
| `a=3&a=4&b=4&c=5` | 400 | Problem: `a` given more than once |
| `a=1e40&b=4&c=5` | 400 | Problem: value out of supported range |
| `POST` to the same URL | 405 | Problem: method not allowed |
| `GET /api/unknown` | 404 | Problem: not found |
| *(server fault)* | 500 | Problem: `Internal server error` / `An unexpected error occurred.` |

## 8. Testing strategy

Every behaviour in this design is pinned down by a test, one behaviour per
test or table row.

| Level | Class | Uses Spring? | Covers |
|---|---|---|---|
| Unit | `TriangleTest` | No | Missing side; zero and negative sides, each naming the right side; size limits accepted exactly at and rejected just past each boundary (precision, scale, value), including trailing zeros counting and a negative scale such as `2E+2` being accepted; triangle inequality; degenerate (flat) case. |
| Unit | `TriangleClassifierTest` | No | `@ParameterizedTest` table: each type, each side-order permutation for isosceles, decimals such as `3.0` vs `3.00`. |
| Web slice | `TriangleControllerTest` | `@WebMvcTest` | 200 JSON shape and text for each type, including `3.0, 3.00, 3` → `Equilateral` to pin decimal equality at the API level; `application/problem+json` content type; exact `title`/`detail` wording for each 400 category in §5.7, including a repeated parameter. |
| Web slice | `GlobalExceptionHandlerTest` | `@WebMvcTest` | **Unexpected error:** the classifier is replaced with a `@MockitoBean` that throws a `RuntimeException`, and the test checks for a 500 with the generic detail and no exception text in the body. **Framework errors keep their status:** an unknown URL → 404 (also with a repeated parameter), `POST` to the endpoint → 405, all as Problem Details. |
| Smoke | `TriangleClassifierApplicationTest` | `@SpringBootTest` | The context starts. |

Run with `./gradlew test`. A manual `curl` check against the running app
completes the verification.

## 9. How to run

Requirements: JDK 21. The Gradle wrapper is included.

```bash
# run tests
./gradlew test

# start the API on http://localhost:8080
./gradlew bootRun

# or build and run the executable jar
./gradlew bootJar
java -jar build/libs/triangle-classifier-0.0.1-SNAPSHOT.jar

# try it
curl "http://localhost:8080/api/triangles/classification?a=3&b=4&c=5"
# {"type":"Scalene"}
```

## 10. Build order

1. Clean-up and renames (§6.4), checking that `./gradlew test` still passed.
2. `Triangle` record with validation, and `TriangleTest`.
3. `TriangleType` and `TriangleClassifier`, and `TriangleClassifierTest`.
4. `ClassificationResponse` and `TriangleController`, with the
   success-path `@WebMvcTest`.
5. `GlobalExceptionHandler`: domain and parameter errors with the message
   convention, then the catch-all 500 with logging.
6. Full test suite, then manual `curl` checks against the running jar.
7. After a review: tests at the exact size limits, and rejection of repeated
   parameters.

## 11. Use of AI

AI (Claude Code) was used as a pair-programmer, under direction:
- **Design first:** approaches were brainstormed and compared, and the decisions
  in this document were made by me before any code was written.
- **Small, reviewed steps:** code was generated one class at a time against
  this design, and I read and checked each piece before moving on.
- **Tests as the check:** every behaviour in this design is pinned down by a
  test, so AI output is verified by running it, not by trusting it. Where a
  test was added, I also checked that it fails when the code it covers is
  broken.

## 12. Limitations and possible extensions

**Known limitations**
- Each side is limited to 32 significant digits, 32 decimal places and a value of at most 1e32 (§5.2).
- One classification per request; there's no batch endpoint.

**Possible extensions**
- More classifications (right-angled via `x² + y² = z²`, which `BigDecimal` can
  check exactly). With several independent rules, approach C (strategy per
  classification) would start to pay off.
- Spring Boot Actuator `/actuator/health` for deployment health checks.
- OpenAPI description and a Postman collection for API consumers.
- Dockerfile and a CI workflow that runs `./gradlew test`.
