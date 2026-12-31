# spring-id-mask

A small Spring Boot 4 library that hides your database IDs from clients. Numeric IDs leave the
API as opaque strings and come back in as numbers, with two annotations:

```java
public record UserResponse(@Mask Long id, String name) { }
// {"id":"MA1OJXj2mw05ZzD6aNVeg6qYPpyKda48","name":"Ada"}

@GetMapping("/users/{id}")
UserResponse get(@PathVariable @UnMask(message = "Invalid user id") Long id) { ... }
// GET /users/tampered → 400 {"detail":"Invalid user id", ...}
```

It is the Spring counterpart of `nestjs-id-masking`. Both use [Hashids](https://hashids.org) with a
minimum length of 32, so with the same salt a Spring service and a NestJS service produce and
accept the same masked IDs.

## Requirements

| | Version |
|---|---|
| Java | 25 or later (see `java.version` in `pom.xml`) |
| Spring Boot | 4.2.x |
| JSON | Jackson 3 (`tools.jackson`), the Spring Boot 4 default |
| Web | Spring MVC (servlet), for `@UnMask` on controller parameters. WebFlux is not supported yet. |

## Installation

The library is published to GitHub Packages, which needs a classic GitHub token with
`read:packages` even for downloads. Add this server to `~/.m2/settings.xml`:

```xml
<servers>
    <server>
        <id>github</id>
        <username>${env.GITHUB_ACTOR}</username>
        <password>${env.GITHUB_TOKEN}</password>
    </server>
</servers>
```

```bash
# ~/.zshrc
export GITHUB_ACTOR=your-github-username
export GITHUB_TOKEN=ghp_xxxxxxxxxxxxxxxxxxxx
```

Then add the repository and the dependency to your project:

```xml
<repositories>
    <repository>
        <id>github</id>
        <url>https://maven.pkg.github.com/mcharolabs/spring-id-mask</url>
    </repository>
</repositories>

<dependency>
    <groupId>com.mcharolabs</groupId>
    <artifactId>spring-id-mask</artifactId>
    <version>0.2.0</version>
</dependency>
```

## Quick start

### 1. Set the salt

```yaml
mcharolabs:
  id-mask:
    salt: ${ID_MASK_SALT}     # required: a long random secret, never committed
```

The application refuses to start without a salt. Generate one with `openssl rand -base64 32`.
Use the same value as the NestJS service if you share IDs with one.

### 2. Mask IDs in responses

Put `@Mask` on any ID in an object that Spring writes as JSON:

```java
public record OrderResponse(
        @Mask Long id,
        @Mask Long customerId,
        @Mask List<Long> itemIds,     // each element is masked
        BigDecimal total) { }
```

```json
{"id":"Xk...","customerId":"9q...","itemIds":["Rz...","Lm..."],"total":12.50}
```

`null` stays `null`. Fields without `@Mask` are written as usual.

### 3. Unmask IDs in requests

**Request bodies.** Put `@UnMask` on DTO fields:

```java
public record CreateOrderRequest(
        @UnMask(message = "Invalid customer id") Long customerId,
        @UnMask(message = "Invalid item id") List<Long> itemIds,
        String note) { }

@PostMapping("/orders")
OrderResponse create(@RequestBody CreateOrderRequest request) {
    request.customerId();     // the real numeric ID
}
```

**Path variables and query parameters.** Put `@UnMask` on the controller parameter:

```java
@GetMapping("/customers/{customerId}/orders")
List<OrderResponse> list(
        @PathVariable @UnMask(message = "Invalid customer id") Long customerId,
        @RequestParam(required = false) @UnMask(message = "Invalid store id") Long storeId,
        @RequestParam(required = false) @UnMask List<Long> ids) { ... }
```

**Query objects** (`@ModelAttribute`, records or JavaBeans) work the same way:

```java
public record OrderSearch(@UnMask(message = "Invalid store id") Long storeId, String status) { }

@GetMapping("/orders")
List<OrderResponse> search(OrderSearch search) { ... }
```

`@Mask` and `@UnMask` can sit on the same field when one DTO is used in both directions.

## Errors

When a value cannot be unmasked, the request is answered with `400 Bad Request` and an
[RFC 9457](https://www.rfc-editor.org/rfc/rfc9457) problem body whose `detail` is the
`@UnMask(message)`:

```json
{"type":"about:blank","title":"Bad Request","status":400,"detail":"Invalid customer id","instance":"/customers/abc/orders"}
```

Without a `message`, the text is `Invalid ID provided`, the same as nestjs-id-masking.

A value is rejected when it is:

- not a string produced with this salt (tampered, truncated, made up, or masked with another salt),
- a **raw number**, such as `/customers/42` or `{"customerId":42}`, so clients cannot skip masking,
- an `Integer`/`int` target whose ID does not fit in an `int`,
- blank, for a `long`/`int` (primitive) field in a request body.

An empty query parameter (`?storeId=`) or empty string in JSON (`"storeId":""`) reads as `null`.

### Your own error format

The exception is `tz.co.vodacom.mpesa.b2c.lib.idmask.exception.InvalidMaskedIdException`. Handle it like any
other exception:

```java
@RestControllerAdvice
class ApiErrors {
    @ExceptionHandler(InvalidMaskedIdException.class)
    ResponseEntity<ApiError> invalidId(InvalidMaskedIdException ex) {
        return ResponseEntity.badRequest().body(new ApiError(ex.getMessage()));
    }
}
```

and turn off the default handler with `mcharolabs.id-mask.error-handler.enabled=false` (or give your
advice a higher precedence with `@Order`). Your handler receives the exception for request
bodies too, even though Spring wraps JSON errors in `HttpMessageNotReadableException`.

| Exception | When |
|---|---|
| `InvalidMaskedIdException` | A value could not be unmasked. The message is the `@UnMask(message)` and never contains the rejected value, so it is safe to return and to log. |
| `IdMaskException` | Base class. Thrown directly when masking an ID below 0 or above 2<sup>53</sup> - 1, or when `@Mask`/`@UnMask` is put on an unsupported type. |
| `IllegalStateException` | Missing salt or invalid settings at startup. |

## Supported types

| | `@Mask` | `@UnMask` on DTO fields | `@UnMask` on controller parameters |
|---|---|---|---|
| `Long`, `long`, `Integer`, `int` | ✓ | ✓ | ✓ |
| `List`/`Set`/`Collection` of `Long`/`Integer` | ✓ | ✓ | ✓ (`?ids=a&ids=b` or `?ids=a,b`) |
| `Long[]`, `Integer[]` | ✓ | ✓ | ✓ |
| `Optional<Long>` | ✓ | ✓ | ✓ |

Putting either annotation on another type (for example `String`) fails with an `IdMaskException`
the first time that class is written or read as JSON, so a mistake shows up in your tests.

## Using `IdMasker` directly

For anything the annotations don't cover (building links, messages, logs), inject `IdMasker`:

```java
String masked = idMasker.mask(42);                       // "MA1OJXj2..."
long id = idMasker.unmask(masked);                       // 42
long id = idMasker.unmask(value, "Invalid invoice id");  // custom error message
String maybe = idMasker.maskNullable(null);              // null
```

To change the algorithm, define your own `IdMasker` bean and the default `HashidsIdMasker` backs off.
Outside Spring Boot, register the Jackson module yourself:

```java
JsonMapper mapper = JsonMapper.builder()
        .addModule(new IdMaskJacksonModule(new HashidsIdMasker(salt, 32, null)))
        .build();
```

## Configuration

All properties live under `mcharolabs.id-mask`. Your IDE autocompletes them.

| Property | Default | Description |
|---|---|---|
| `salt` | *(none, required)* | Secret salt. Changing it changes every masked ID, so links and stored masked IDs stop working. |
| `min-length` | `32` | Minimum length of a masked ID. `32` matches nestjs-id-masking. |
| `alphabet` | *(Hashids default: `a-z A-Z 0-9`)* | Characters used in masked IDs: at least 16 unique characters, no spaces. |
| `error-handler.enabled` | `true` | Registers the default `400 Bad Request` handler for `InvalidMaskedIdException`. |

## Sharing IDs with nestjs-id-masking

Use the same `salt` on both sides and keep `min-length` at `32` and the default `alphabet`. The test
`HashidsIdMaskerTests.matchesNestjsIdMasking` checks values produced by the `hashids` npm package
2.3.0, which nestjs-id-masking uses.

| nestjs-id-masking | spring-id-mask |
|---|---|
| `MaskerModule.forRootAsync({ useFactory: () => ({ salt }) })` | `mcharolabs.id-mask.salt` |
| `MaskerService.mask / unmask / maskNullable / unmaskNullable` | `IdMasker.mask / unmask / maskNullable / unmaskNullable` |
| `@MaskId()` on response DTO fields | `@Mask` |
| `@UnmaskId()` on request DTO fields | `@UnMask` |
| `@UnmaskIdParam()` (the `:id` path param only) | `@UnMask` on any `@PathVariable`, `@RequestParam` or `@ModelAttribute` field |
| `BadRequestException('Invalid ID provided')` | `400` problem detail with `@UnMask(message)`, default `Invalid ID provided` |

## Security notes

- **Masking is not encryption or access control.** It hides how many records you have and stops
  casual ID guessing, but anyone with the salt can unmask, and a valid masked ID is still just an
  ID. Keep checking that the caller may see the record.
- **Keep the salt secret** and out of `application.yml`; read it from an environment variable or a
  secret store. Rotating it invalidates every masked ID already handed out.
- **Raw numbers are refused.** `@UnMask` only accepts strings this masker produced. Spring normally
  retries a failed conversion with plain number parsing, which would accept `42`; the library
  detects that and rejects the request.
- **One ID has one masked form.** Values that decode but are not the exact string the masker would
  produce are rejected, as are values that decode to several numbers.
- **Error messages never contain the rejected value**, so they are safe to log and to return.

### Dependency vulnerability scan

The build has an OWASP Dependency-Check profile that fails on any dependency with a CVSS score of 7 or more:

```bash
export NVD_API_KEY=...    # free key from https://nvd.nist.gov/developers/request-an-api-key
./mvnw -Psecurity verify
```

## Building and testing

```bash
./mvnw verify
```

`IdMaskWebMvcIntegrationTests` starts a small Spring MVC app with MockMvc and covers path
variables, query parameters, query objects, request bodies and the error responses.

## How it works

- **Responses and request bodies:** `IdMaskJacksonModule` is a `JacksonModule` bean, which Spring Boot
  adds to the application's `JsonMapper`. Its annotation introspector picks up `@Mask` and `@UnMask`.
- **Controller parameters:** `UnMaskConverter` converts annotated parameters, and
  `UnMaskArgumentResolver` runs ahead of Spring's own resolvers so a failed conversion always ends
  in `InvalidMaskedIdException`.
- **Errors:** `InvalidMaskedIdExceptionResolver` unwraps the exception from Spring's wrappers and
  hands it to your `@ExceptionHandler` methods, or to the default `IdMaskExceptionHandler`.

## Project layout

```
tz.co.vodacom.mpesa.b2c.lib.idmask
├── annotation    Mask, UnMask
├── config        IdMaskAutoConfiguration, IdMaskWebMvcAutoConfiguration, IdMaskProperties
├── exception     IdMaskException, InvalidMaskedIdException
├── jackson       IdMaskJacksonModule and its serializer/deserializer
├── service       IdMasker, HashidsIdMasker
└── web           Spring MVC support: converter, argument resolver, error handling
```

## Releasing

- [DEPLOY.md](DEPLOY.md): cut a version and publish it to GitHub Packages.
- [PUBLISH_MAVEN_CENTRAL.md](PUBLISH_MAVEN_CENTRAL.md): publish to Maven Central (future).

## License

Not specified yet.
