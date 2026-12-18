# SIP Framework version upgrade

[TOC]

## Upgrade from 4.5.x to 5.0.0

**This is a major update and contains breaking changes!**

The SIP Framework moves to Java 21, Spring Boot 4.2.1, Apache Camel 4.22.3 and Jackson 3. Besides the platform
upgrade, the release removes the log message translation from `sip-core` and changes the format of Test Kit test case
definitions.

| Component          | From                          | To                                                           |
|--------------------|-------------------------------|--------------------------------------------------------------|
| Java               | 17+                           | 21+                                                          |
| Spring Boot        | 3.5.x                         | 4.2.1 (Spring Framework 7.1, Spring Security 7.2)            |
| Apache Camel       | 4.18.x                        | 4.22.3                                                       |
| Jackson            | 2.x (`com.fasterxml.jackson`) | 3.x (`tools.jackson`)                                        |
| Embedded Tomcat    | 10.1 (Servlet 6.0)            | 11.0 (Servlet 6.1)                                           |
| springdoc-openapi  | 2.8                           | 3.2                                                          |
| Framework JSON API | `ObjectMapper`                | `JsonMapper`                                                 |
| Test Kit payloads  | plain strings                 | `value` / `eval` objects, see [Test Kit](#test-kit-test-case-definitions) |

### Java 21

SIP 5 requires Java 21 or higher, both for building and for running adapters.

- Adapters using `sip-starter-parent` inherit `java.version` 21. Remove any `java.version`, `maven.compiler.source`,
  `maven.compiler.target` or `maven.compiler.release` override below 21 from the adapter `pom.xml`.
- Switch the JDK of your build pipelines and local environments to Java 21 or higher.
- Switch container base images to a Java 21 runtime, for example `eclipse-temurin:21-jre` in the Jib plugin
  configuration (see [Docker images](../guides/docker.md)).

### Jackson 3 breaking changes

The package rename is mechanical; the immutable mappers and the new defaults are what need attention.

| Jackson 2                                                             | Jackson 3                                                        |
|-----------------------------------------------------------------------|------------------------------------------------------------------|
| `com.fasterxml.jackson.databind.*`, `com.fasterxml.jackson.core.*`    | `tools.jackson.databind.*`, `tools.jackson.core.*`               |
| `com.fasterxml.jackson.annotation.*` (`@JsonProperty`, `@JsonIgnore`) | unchanged                                                        |
| `JsonSerializer` / `JsonDeserializer` / `SerializerProvider`          | `ValueSerializer` / `ValueDeserializer` / `SerializationContext` |
| `JsonProcessingException` (checked)                                   | `JacksonException` (unchecked)                                   |
| `new ObjectMapper()` + setters, `copy()`                              | `JsonMapper.builder()...build()`, `rebuild()`                    |
| `JavaTimeModule`, `ParameterNamesModule`, `jackson-datatype-jsr310`   | built in: delete the dependency and registration                 |

**Mappers are immutable.** `registerModule`, `configure` and `setSerializationInclusion` no longer exist on a built mapper; 
configure through the builder, or derive a variant with `mapper.rebuild()...build()`.

#### Default changes

| Feature                                              | Jackson 2 | Jackson 3 | Effect                                                       |
|------------------------------------------------------|-----------|-----------|--------------------------------------------------------------|
| `DateTimeFeature.WRITE_DATES_AS_TIMESTAMPS`          | on        | off       | Dates are written as ISO-8601 strings                        |
| `MapperFeature.SORT_PROPERTIES_ALPHABETICALLY`       | off       | on        | Field order changes; string-compare tests fail               |
| `DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES`  | on        | off       | Extra fields in input are ignored                            |
| `DeserializationFeature.FAIL_ON_TRAILING_TOKENS`     | off       | on        | Content after the root value throws                          |
| `DeserializationFeature.FAIL_ON_NULL_FOR_PRIMITIVES` | off       | on        | `null` into `int`/`long`/`boolean` throws; use wrapper types |
| `EnumFeature.READ_ENUMS_USING_TO_STRING`             | off       | on        | Enums with a custom `toString()` read differently            |

Set `spring.jackson.use-jackson2-defaults=true` to keep Spring Boot 3 behaviour for the Spring-managed mapper while you migrate.

#### Spring Boot integration

| Spring Boot 3                           | Spring Boot 4                                 |
|-----------------------------------------|-----------------------------------------------|
| auto-configured `ObjectMapper` bean     | auto-configured `JsonMapper` bean             |
| `Jackson2ObjectMapperBuilderCustomizer` | `JsonMapperBuilderCustomizer`                 |
| `@JsonComponent`                        | `@JacksonComponent`                           |
| `MappingJackson2HttpMessageConverter`   | `JacksonJsonHttpMessageConverter`             |
| `spring.jackson.read.*` / `write.*`     | `spring.jackson.json.read.*` / `json.write.*` |

#### Lombok `@Jacksonized`

Lombok's `@Jacksonized` generates Jackson 2 annotations unless it is told otherwise. Add this line to the
`lombok.config` of your adapter (usually `src/main/java/lombok.config`):

```properties
lombok.jacksonized.jacksonVersion += 3
```

Without it, builders annotated with `@Jacksonized` still compile, because Jackson 2 is still on the classpath (see
below), but Jackson 3 ignores the generated annotations and fails to deserialize these classes at runtime. Adapters
generated from the SIP 5 archetype already contain the line.

### ObjectMapper to JsonMapper in the framework

The framework now works with the Jackson 3 `JsonMapper` (`tools.jackson.databind.json.JsonMapper`) and the
`camel-jackson3` data formats. `SIPExchangeHelper`, the basic authentication file validator of `sip-security` and the
JSON comparison of the Test Kit use their own `JsonMapper`, and the Test Kit otherwise uses the `JsonMapper` bean that
Spring Boot auto-configures.

`sip-integration-starter` no longer brings `jackson-datatype-jsr310`, and `sip-core` no longer brings
`jackson-module-jsonSchema`; both are Jackson 2 modules. Jackson 2 itself (`com.fasterxml.jackson.databind`) is
still on the classpath, because Camel's OpenAPI support (`camel-openapi-java`) depends on it. Code in your adapter
that still uses Jackson 2 therefore compiles, but neither Spring Boot nor SIP uses it: a Jackson 2 `ObjectMapper`
bean, a `JavaTimeModule` registration or a Jackson 2 serializer has no effect. Search your adapter for
`com.fasterxml.jackson.databind` and `com.fasterxml.jackson.core` to find such code.

```java
// Before (Jackson 2)
private static final ObjectMapper OBJECT_MAPPER = new ObjectMapper()
        .registerModule(new JavaTimeModule())
        .disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);

// After (Jackson 3): java.time support and ISO dates are the defaults
private static final JsonMapper JSON_MAPPER = new JsonMapper();
```

What to change in adapters:

- Replace `com.fasterxml.jackson.databind.ObjectMapper` fields, beans and arguments with `JsonMapper`.
- Delete `JavaTimeModule` registrations and `WRITE_DATES_AS_TIMESTAMPS` tweaks; they are now defaults.
- Turn a custom `ObjectMapper` `@Bean` into a `JsonMapper` built with `JsonMapper.builder()`, or a `JsonMapperBuilderCustomizer`. A leftover Jackson 2 bean is silently ignored.
- Remove `catch (JsonProcessingException e)` and `throws IOException` around `readValue`/`writeValueAsString`; catch `JacksonException` where you still need to.
- The mapper in `SIPExchangeHelper` is a plain `JsonMapper`, separate from Spring Boot's bean. Customising the Spring
  Boot bean does not change it.

### Camel Jackson components

Switch every Camel Jackson module to its Jackson 3 variant; keep only one variant on the classpath, because both share the `jackson` DSL name.

| Camel 4.18 (Jackson 2)   | Camel 4.22 (Jackson 3)    |
|--------------------------|---------------------------|
| `camel-jackson`          | `camel-jackson3`          |
| `camel-jacksonxml`       | `camel-jackson3xml`       |
| `camel-jackson-avro`     | `camel-jackson3-avro`     |
| `camel-jackson-protobuf` | `camel-jackson3-protobuf` |

Import `JacksonDataFormat` from the `camel-jackson3` module. Options such as `useList`, `unmarshalType` and `include`
work as before. For the other Camel changes between 4.18 and 4.22, including silent ones in `toD`/`enrich`
placeholders, `camel-mail` and multicast, read each Camel upgrade guide below in order.

### Log message translation removed

`sip-core` no longer translates log messages. The translation service, its `sip.core.translation.*` properties and
the framework's translation bundles are gone.

- Change the encoder class in your `logback-spring.xml` (or `logback.xml`) from
  `one.x1f.sip.foundation.core.translate.logging.SIPPatternLayoutEncoder` to
  `one.x1f.sip.foundation.core.logging.SIPPatternLayoutEncoder`. The old class no longer exists.
- Adapters generated from a SIP 4 archetype also use the old encoder in `src/test/resources/logback-test.xml`. Change
  it there as well, or use Logback's `ch.qos.logback.classic.encoder.PatternLayoutEncoder`, as the SIP 5 archetype
  does. Otherwise the tests fail to start.
- If your adapter used the translation classes directly, remove those uses: `SIPTranslateMessageService`,
  `TranslationsAutoConfig` and `TranslateMessageLayout` are gone. `TranslateMessageLayout` became
  `one.x1f.sip.foundation.core.logging.LoggingMessageLayout`, which no longer translates.
- Remove every `sip.core.translation.*` key from your configuration.
- Delete the `translations/` bundles from your adapter's resources, for example `translated-messages.properties`, and
  log plain messages instead of message keys. A key is now logged as it is.

See [Logging](core-features.md#logging) for what the encoder does in SIP 5.

### Trace output leaves out the message body

`sip-core` now sets `sip.core.tracing.exchange-formatter.show-body` to `false`, because message bodies can contain
personal data and can be large. Before, Camel's trace log lines included the body by default. Set the key to `true` in
the configurations where the trace output should show the body again. The connector and connector processor log lines
of the SIP tracers follow the same key.

### Deprecated connector orchestration marked for removal

`ConnectorBase.defineTransformationOrchestrator()` and `ConnectorOrchestrator`, deprecated since 3.4.0, and
`ConnectorProcessor.getProcessorName()`, deprecated since 4.0.0, are now marked for removal in a future major release.
They still work in SIP 5, but the compiler warns about every use.

- Replace a `ConnectorOrchestrator` request or response route transformer with a method annotated with
  `@RequestExtension` or `@ResponseExtension`, which receives the same `RouteDefinition` handle. See
  [Attaching connector extensions](../guides/building-adapters.md#attaching-connector-extensions).
- Replace a transformation between the connector model and the integration scenario model with a model mapper
  (`@UseRequestModelMapper`, `@UseResponseModelMapper`) or a method annotated with `@RequestProcessor` or
  `@ResponseProcessor`.
- Override `getExtensionName()` instead of `getProcessorName()`.

Adapters generated from the SIP 5 archetype use `@RequestExtension` in their demo connectors.

### Security matcher patterns include `/adapter`

With Spring Security 7, `sip-security` matches `sip.security.authentication.matcher-patterns` as Spring
`PathPattern`s against the request path after `server.servlet.context-path`. This path includes the Camel servlet
path `/adapter`, which SIP 4 left out.

- Prefix your matcher patterns with `/adapter`: in SIP 4, `/hello/**` matched `/adapter/hello/...`; in SIP 5, write
  `/adapter/hello/**`. If a pattern no longer matches, the SIP security filter chain is not applied to those
  requests.
- The global `sip.security.authentication.ignored-endpoints` are now `PathPattern`s too. They match the same path
  as before, but `**` is allowed only at the end of a pattern.
- The default `/**` and the per-provider `ignored-endpoints` and `included-endpoints` are not affected.

See [SIP Security](../guides/security.md) for the details.

### Own Spring Security configuration

Spring Security 7 removed `AntPathRequestMatcher` and `MvcRequestMatcher`. If your adapter defines its own
`SecurityFilterChain` and uses them, switch to `PathPatternRequestMatcher`
(`org.springframework.security.web.servlet.util.matcher.PathPatternRequestMatcher`), for example
`PathPatternRequestMatcher.withDefaults().matcher("/adapter/orders/**")`. Its patterns are Spring `PathPattern`s:
`**` is only allowed at the end of a pattern. See the
[Spring Security 7 migration guide](https://docs.spring.io/spring-security/reference/migration/index.html).

### Custom health checks

Spring Boot 4 moved its health API out of the Actuator module. If your adapter registers custom health checks with
`EndpointHealthRegistry` or implements its own health indicators, change the imports:

| Spring Boot 3                                             | Spring Boot 4                                                  |
|-----------------------------------------------------------|----------------------------------------------------------------|
| `org.springframework.boot.actuate.health.Health`          | `org.springframework.boot.health.contributor.Health`           |
| `org.springframework.boot.actuate.health.Status`          | `org.springframework.boot.health.contributor.Status`           |
| `org.springframework.boot.actuate.health.HealthIndicator` | `org.springframework.boot.health.contributor.HealthIndicator`  |
| `org.springframework.boot.actuate.health.HealthEndpoint`  | `org.springframework.boot.health.actuate.endpoint.HealthEndpoint` |

`CamelEndpointHealthMonitor`, a `CompositeHealthContributor`, returns its contributors with `stream()` instead of
`iterator()`.

### Tests of your adapter

Spring Boot 4 split its test support into modules per technology. Adapters with their own Spring Boot tests need:

- **MockMvc:** add `spring-boot-starter-webmvc-test` (test scope). `@AutoConfigureMockMvc` moved to
  `org.springframework.boot.webmvc.test.autoconfigure`.
- **REST calls against the running adapter:** `TestRestTemplate` moved to the `spring-boot-resttestclient` module
  (`org.springframework.boot.resttestclient.TestRestTemplate`) and needs `@AutoConfigureTestRestTemplate`. The
  framework itself switched to Spring's `RestTestClient` (`org.springframework.test.web.servlet.client.RestTestClient`)
  with `@AutoConfigureRestTestClient` from the same module. Add `spring-boot-resttestclient` (test scope) for either.
- **Mocks:** `@MockBean` and `@SpyBean` no longer exist. Use `@MockitoBean` and `@MockitoSpyBean` from
  `org.springframework.test.context.bean.override.mockito`.

### Test Kit test case definitions

Test case definitions can now use JavaScript to build payloads and to validate results. For this, the format of
message bodies and headers changed. A `body` and every header value is no longer a plain string, but an object with
`value` or `eval`:

- `value` holds the content as before: the payload in the when-phase and in mocks, and the regular expression in the
  then-phase.
- `eval` holds a JavaScript expression. In the when-phase and in mocks, its result is the payload. In the then-phase,
  it validates the actual content, which it receives as the variable `input`.

The prefix that loads content from a file changed from `resource-file:` to `classpath:`. It works for `value` and
`eval`.

```yaml
# Before (SIP 4)
with:
  body: "resource-file:requests/order.json"
  headers:
    Content-Type: "application/json"

# After (SIP 5)
with:
  body:
    value: "classpath:requests/order.json"
  headers:
    Content-Type:
      value: "application/json"
```

Convert every `body` and header in the `WHEN-execute`, `WITH-mocks` and `THEN-expect` sections of your test case
files. A test case file in the old format fails when the Test Kit loads it, because a plain string cannot be bound
to a `body` or header object. See
[Test Kit](../guides/testing.md) for the JavaScript options.

### Official upgrade guides

#### Spring

- [Spring Boot 4.0 Migration Guide](https://github.com/spring-projects/spring-boot/wiki/Spring-Boot-4.0-Migration-Guide)
- [Spring Boot 4.0 Release Notes](https://github.com/spring-projects/spring-boot/wiki/Spring-Boot-4.0-Release-Notes)
- [Spring Boot 4.1 Release Notes](https://github.com/spring-projects/spring-boot/wiki/Spring-Boot-4.1-Release-Notes)
- [Spring Boot 4.2 Release Notes](https://github.com/spring-projects/spring-boot/wiki/Spring-Boot-4.2-Release-Notes)
- [Upgrading to Spring Framework 7.x](https://github.com/spring-projects/spring-framework/wiki/Upgrading-to-Spring-Framework-7.x)
- [Introducing Jackson 3 support in Spring](https://spring.io/blog/2025/10/07/introducing-jackson-3-support-in-spring/)
- [Spring Security 7 migration guide](https://docs.spring.io/spring-security/reference/migration/index.html)

#### Jackson

- [Jackson 3 Migration Guide](https://github.com/FasterXML/jackson/blob/main/jackson3/MIGRATING_TO_JACKSON_3.md)
- [JSTEP-2: Jackson 3 default changes](https://github.com/FasterXML/jackson-future-ideas/wiki/JSTEP-2)
- [OpenRewrite recipe UpgradeJackson_2_3](https://docs.openrewrite.org/recipes/java/jackson/upgradejackson_2_3)

#### Camel

- [Camel 4.18 to 4.19](https://camel.apache.org/manual/camel-4x-upgrade-guide-4_19.html)
- [Camel 4.19 to 4.20](https://camel.apache.org/manual/camel-4x-upgrade-guide-4_20.html)
- [Camel 4.20 to 4.21](https://camel.apache.org/manual/camel-4x-upgrade-guide-4_21.html)
- [Camel 4.21 to 4.22](https://camel.apache.org/manual/camel-4x-upgrade-guide-4_22.html)
- [Camel JSON Jackson 3 data format](https://camel.apache.org/components/next/dataformats/jackson3-dataformat.html)

## Upgrade from 3.6.2 to 4.0.0

4.0.0 is a new major release that focuses mainly on SIP Cloud Framework and SIP Cockpit related features.

Due to the merger of IKOR with x1F, all artifacts and packages have been moved to the `one.x1f.sip` namespace. 
This requires changes in the class imports as well as the Maven dependency structure (see below). Apart from those changes,
no substantial changes in the sources of existing adapters are required to make them work with the new framework release.

### Update Maven dependencies to x1f namespace

All listed dependencies in existing `pom.xml` files, as well as the parent declaration, must have their SIP related `<groupId>`switched
from `de.ikor.sip.foundation` to `one.x1f.sip.foundation`.

### Update imported framework classes to x1f namespace

All Java files importing SIP framework packages must switch those import statements from `de.ikor.sip.foundation` to `one.x1f.sip.foundation`.
We recommend using search / replace in your IDE if you have a lot of `.java` files importing SIP framework classes.

### Update annotation class imports due to typo

In older SIP framework releases, some annotations resided in the mistyped `de.ikor.sip.foundation.core.declarative.annonation` package. 
We used the opportunity of the global namespace migration to move these annotations to `one.x1f.sip.foundation.core.declarative.annotation`, so
imports need to be changed where necessary.

### Update connector processors annotation imports to extensions

Due to renaming connector processor annotation classes that were in `de.ikor.sip.foundation.core.declarative.annotation.connector.processor` package
are now moved to `one.x1f.sip.foundation.core.declarative.annotation.connector.extension` package.

### Attribute name change in ConnectorProcessor ordering annotations

The attribute in `@ExecuteBefore` and `@ExecuteAfter` annotations used for relative connector-processor ordering has been changed
from `processorName` to `extensionName`. This has been done as those annotations are also available for use with the broader connector-extensions API introduced in this release.
