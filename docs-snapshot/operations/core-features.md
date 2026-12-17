# SIP Framework Core

[TOC]

## Description

Core project for base SIP functionalities

## Usage

To enable SIP Core features use @SIPIntegrationAdapter to annotate the Spring Boot entry class (no need to add @SpringBootApplication, it's included in the @SIPIntegrationAdapter)

## Features

### Actuator health check and metrics

SIP Core out-of-the-box information about health status of the adapter and the status of external systems with which it communicates.
 Provided checks are for HTTP(S), JMS and FTP (SFTP/FTPS) endpoints.

The health check functions will be executed periodically on a set interval and will only be available if actuator's
HealthEndpoint is enabled.

Actuator can be accessed from {base_url}/actuator

To enable/disable health calculation or set its execution interval the following configuration properties are available:

```yaml
sip:
  core:
    metrics:
      external-endpoint-health-check:
        enabled: true
        scheduler:
          fixed-delay: 900000
```

To customize health checks,
or introduce health checks for other kinds of components,
it is as simple as implementing the EndpointHealthConfigurer interface

```java
@Configuration
public class EndpointMonitoringConfiguration {
    @Bean
    EndpointHealthConfigurer defaultHttpConfigurer() {
        return registry -> registry.register("http*://**",
                HttpHealthIndicators::urlHealthIndicator);
    }
    @Bean
    EndpointHealthConfigurer ftpConfigurer() {
        return registry -> registry.register("*ftp*://**",
                FtpHealthIndicators::noopHealthIndicator);
    }
    @Bean
    EndpointHealthConfigurer httpConfigurerById() {
        return registry -> registry.registerById("processor_id",
                HttpHealthIndicators::urlHealthIndicator);
    }
}
```

There are a few possible ways to register health check indicators and they will be used in the following priority:

- by using the id of processor, it will be registered as the exact endpoint URI
- by using the exact endpoint URI as pattern
- by using wildcards (\*) in pattern, priority is based on how close they match the URI
- default one for generic components

If the same endpoint is used in more than one route,
meaning multiple processors with different ids have the same endpoint uri,
it is not possible to register 2 different health check functions (check important note below).
Only one function per endpoint is possible.

**Important**: If same uri pattern is specified more than one time by any of these methods, DuplicateUriPatternError will be
thrown and application will not be able to start.

**Warning:** Only one health indicator may exist for an exact endpoint URI.

It is worth noting that the HTTP(S) Health Check lists all existing HTTP(S) endpoints by default, but sets the status to UNKNOWN.
The reason for this is that for detected HTTP(S) endpoints a GET request is executed which may cause an unintended change of state
of the system to be invoked. Thus, for this behavior to not occur, health checks should be added explicitly.
To add an explicit Health Check for a URL it can be done in the following way.

```java
@Bean
EndpointHealthConfigurer enableHttpHealthCheckForX1F() {
  return registry -> registry.register("https://x1f.one",
         HttpHealthIndicators::urlHealthIndicator);
}
```

In case the URL https://www.x1f.one/kontakt/ is requested by the adapter, then on the one hand the explicit URL could be passed as
a parameter to `register()` or wildcards could be used to add a Health Check for this URL and at the same
time also matches https://www.x1f.one/impressum/. The passed argument to `register()` would look like this `https://x1f.one/**`.
However, HTTP(S) Health Checks can only be added for URLs that have also been detected in the adapter. In order to find out
what URLs have been discovered one could inspect the result of `{base_url}/actuator/health`.

**How to configure endpoint health checks:**

To inspect the health of Camel endpoints in an integration adapter, one needs to:

Make sure that this project uses sip-integration-starter maven dependency.
Instead of using @SpringBootApplication, use Java annotation @SIPIntegrationAdapter to annotate the Spring Boot entry class.
Configure the application actuator's Health endpoint to display details of health, as shown below.

_All prerequisites from above are met if you create an integration adapter using SIP archetype._

Spring Boot Actuator:

```yaml
#configuring health endpoint
management:
  endpoint:
    health:
      show-details: always #or when-authorized if security is in place
```

**Health Status Gauge**

The calculated health status is also available as a gauge inside `/actuator/metrics`.
If all endpoints are healthy it returns 0, otherwise 1.
By default, it is named `sip.core.metrics.health`, but can be changed via configuration.

```yaml
sip:
  core:
    metrics:
      gauge:
        name: "sip.core.metrics.health"
```

### Adapter lifecycle manipulation in runtime 

SIP Core provides a possibility to manipulate adapter lifecycle in runtime by controlling registered Camel routes.

All registered routes with basic info can be listed by using the following URI:

```text
GET /actuator/adapterroutes
```

Or for a details about specific routes a query parameter can be added:

```text
GET /actuator/adapterroutes?ids=route1,route2
```

More detailed info view for only one exact route can be seen by providing route id into following URI:

```text
GET /actuator/adapterroutes/{routeId}
```

The following operations can be executed per route, or for all routes. The operation names are not case sensitive:

- start
- stop
- suspend
- resume
- reset

To execute an operation on all routes, use following URIs:

```text
POST /actuator/adapterroutes/all/{operation}
```

There is a possibility to execute a route lifecycle operation on an exact route, by providing route id and operation.
This can be achieved by using following URI:

```text
POST /actuator/adapterroutes/{routeId}/{operation}
```

### Logging

SIP Core provides a Logback encoder, `one.x1f.sip.foundation.core.logging.SIPPatternLayoutEncoder`. It works like
Logback's `PatternLayoutEncoder` and takes the same `pattern`. In addition, it prefixes a log message with
`[SIP TEST]` when the entry `test-mode` in the Log4j `ThreadContext` of the logging thread is `true`. `test-mode` is
the marker the Test Kit uses for its requests.

An adapter generated with the SIP archetype uses this encoder for its console appender in
`src/main/resources/logback-spring.xml`:

```xml
<appender name="STDOUT" class="ch.qos.logback.core.ConsoleAppender">
    <!-- encoders are  by default assigned the type
         ch.qos.logback.classic.encoder.PatternLayoutEncoder -->
    <encoder class="one.x1f.sip.foundation.core.logging.SIPPatternLayoutEncoder">
        <pattern>%d{yyyy-MM-dd HH:mm:ss.SSS} [%thread] %-5level %logger{36}: %msg%n</pattern>
    </encoder>
</appender>
```

The encoder does not translate log messages. Message translation was removed in SIP Framework 5.0.0; see
[Upgrading](./upgrading.md#log-message-translation-removed) if your adapter still uses it.

### Changing log level programmatically

Actuator enables us to dynamically change log levels of all loggers during runtime.
This can be accomplished by using the following POST request:

```text
http://localhost:8080/actuator/loggers/{logger-name}
Header: Content-Type: application/json
Body: {
      "configuredLevel": "TRACE"
}
```

Log levels can be independently changed and will be individually set per logger or on root.

We can also use logback.xml auto scan to update log levels.

Here we need to enable auto scan and set the interval on which it occurs in logback.xml configuration, and then we can
open logback.xml in target directory\* and edit the log levels on loggers defined there.

```xml
<configuration scan="true" scanPeriod="30 seconds"/>
```

The `logback-spring.xml` of an adapter generated with the SIP archetype already enables the scan, every 45 seconds.

This works for all loggers except the ones on Camel routes.

### Tracing

SIP Core extends Camel's built-in Tracer for tracing and logging information about all processors
an exchange went through.
Configuration of the Tracer is enabled by adapting ExchangeFormatter.

Tracing functionality is set to false by default. In order to enable it, the following configuration should be added to
the application.yml:

```yaml
sip:
  core:
    tracing:
      enabled: true
```

Logging in console is enabled by default, but it can be turned off with `sip.core.tracing.log` property.

Configuring the ExchangeFormatter can be achieved through configuration file:

```yaml
sip:
  core:
    tracing:
      enabled: true
      log: true
      exchange-formatter:
        multiline: true
        show-headers: true
        show-exchange-id: true
        show-properties: true
        max-chars: 100
```

Exchanges will contain the "traceSet" header, which appears as a list of ordered exchange Ids,
appended based on EIP used in a route and separated by a coma. This allows to easily track the path of a message.

### OpenAPI Descriptor

Framework provides an Open API description of all custom, Camel's RestDSL or Spring provided endpoints within your adapter.
Endpoints are created as extension of Spring's actuator.

By using a sip-archetype code generator, you receive an adapter with a default setup for OpenAPI.

For working with Swagger OpenAPI, check their official [documentation](https://swagger.io/tools/swagger-ui/).

**Adding Custom Swagger Docs:**

SIP Framework provides a Swagger documentation for the actuator endpoints out of the box. In case a custom Swagger
documentation is needed it could be added by including Camel's OpenAPI component (`camel-openapi-java-starter`, which
the SIP starter parent already brings in). This component only supports the REST DSL. For controller classes annotated
with Spring's `@RestController` an entry is added to the default swagger docs. This might not be the expected behavior
for which reason the `REST DSL` component is recommended.

The custom Swagger documentation could easily be added by defining it in the `restConfiguration` as seen in the
following listing.

```java
restConfiguration()
  .contextPath("/adapter")
  .apiContextPath("/api-docs")
  .apiContextRouteId("api-docs");
```

If the application has a route based on the REST DSL a Swagger documentation is generated automatically.

```java
rest("/api/v1")
  .tag("Data Controller").description("REST service for creating new objects")
  .consumes(MediaType.APPLICATION_JSON_VALUE).produces(MediaType.APPLICATION_JSON_VALUE)
  .post("/data")
    .type(DataRequest.class)
    .description("Create a new object")
    .outType(DataResponse.class)
    .to("direct:handleRequest");
```

This will create a new Swagger documentation for the REST service. For further information see the Apache Camel
documentation of the [OpenAPI Java](https://camel.apache.org/components/next/others/openapi-java.html)
and [REST DSL](https://camel.apache.org/manual/rest-dsl.html) component. In case the custom Swagger documentation
should be displayed by default in the Swagger UI you can configure it accordingly in the `application.yaml` file.

```yaml
springdoc:
  show-actuator: true
  api-docs:
    path: /api-docs #default swagger docs
  swagger-ui:
    url: /adapter/api-docs #custom swagger docs set as default
    path: /swagger-ui.html
```

Based on this configuration the custom Swagger documentation is accessible by `/adapter/api-docs`.

### Adapter startup info

Once the adapter has started, SIP Core logs one message with the details of the adapter and its
structure. It is logged at level `INFO` by the logger
`one.x1f.sip.foundation.core.startup.AdapterStartupInfoLogger`, after all other listeners of
Spring Boot's `ApplicationReadyEvent`:

```text
SIP Framework - Adapter partner-adapter 2.3.0 started and ready
════════════════════════════════════════════════════════════════════════════════════════════════════
 ADAPTER
  Name             partner-adapter
  Version          2.3.0
  SIP Framework    5.0.0
  Build time       2026-12-17T08:15:30.123Z
  Build commit     3f2a9c1 (branch main)
  Build SHA        3f2a9c1e5b7d4a0f9e8c6b2d1a7f5e3c9b8d4a2e
  Runtime          Java 21.0.5+11-LTS (Eclipse Adoptium), Spring Boot 4.2.0, Apache Camel 4.22.3
  Active profiles  prod
  SIP modules      sip-core, sip-security (on the classpath, but not active: sip-test-kit)
  SIP features     adapter-routes v2, health v1, info v1
────────────────────────────────────────────────────────────────────────────────────────────────────
 STRUCTURE
  2 connector groups, 1 integration scenario, 0 composite processes, 3 connectors (1 inbound, 2 outbound)

  Integration scenarios
  └─ create-partner  (request PartnerRequest, response PartnerResponse, custom orchestration)
     ├─ provided by
     │  └─ inbound connector create-partner-in  [group crm]
     │     ├─ endpoint  post:/partners
     │     ├─ request   validateRequest → PartnerRequestMapper
     │     └─ response  PartnerResponseMapper
     └─ consumed by
        ├─ outbound connector create-partner-archive-out  [group erp]
        │  └─ endpoint  file://archive/partners
        └─ outbound connector create-partner-erp-out  [group erp]
           ├─ endpoint  https://erp.example.com/api/partners
           ├─ request   ErpPartnerMapper → marshal
           └─ response  unmarshal → ErpResponseMapper

  Connector groups
  ├─ crm
  │  └─ inbound  create-partner-in → create-partner
  └─ erp
     ├─ outbound create-partner-archive-out ← create-partner
     └─ outbound create-partner-erp-out ← create-partner
════════════════════════════════════════════════════════════════════════════════════════════════════
```

The `ADAPTER` part contains:

- **Name, version and build time** of the adapter, and the **SIP Framework** version. They are read
  from `META-INF/build-info.properties`, which the `build-info` goal of the `spring-boot-maven-plugin`
  creates. Adapters generated with the SIP archetype already contain this goal. Without the file,
  the name is taken from `spring.application.name`, and a `Build info` line explains what is
  missing.
- **Build commit and build SHA**, if the adapter contains `git.properties`. The recommended way to
  create it is the `git-commit-id-maven-plugin`. The `spring-boot-starter-parent`, which the
  `sip-starter-parent` extends, already manages its version and configures it to write
  `git.properties` into the adapter jar, so adding the plugin to the adapter's `pom.xml` is enough:

    ```xml
    <plugin>
        <groupId>io.github.git-commit-id</groupId>
        <artifactId>git-commit-id-maven-plugin</artifactId>
        <configuration>
            <!-- do not fail builds without a .git directory, for example in a Docker build -->
            <failOnNoGitDirectory>false</failOnNoGitDirectory>
        </configuration>
    </plugin>
    ```

    The plugin reads the commit from the `.git` directory of the checkout, so the pipeline needs no
    special handling. A shallow clone is enough. If the pipeline checks out a commit instead of a
    branch, the plugin takes the branch name from the variables of common CI servers, such as
    Jenkins, GitLab CI and GitHub Actions. Spring Boot also adds the commit to `/actuator/info`.

- **Other build details**. Every additional property of `build-info.properties` is listed, except
  for unresolved placeholders such as `${env.GIT_COMMIT}`. If the build has no `.git` directory, the
  pipeline can pass the commit this way instead. The keys `commit` and `sha` are shown as
  `Build commit` and `Build SHA`, and take precedence over `git.properties`:

    ```xml
    <plugin>
        <groupId>org.springframework.boot</groupId>
        <artifactId>spring-boot-maven-plugin</artifactId>
        <executions>
            <execution>
                <goals>
                    <goal>repackage</goal>
                    <goal>build-info</goal>
                </goals>
                <configuration>
                    <additionalProperties>
                        <sipFrameworkVersion>${project.parent.version}</sipFrameworkVersion>
                        <!-- for example the GitLab CI variables -->
                        <commit>${env.CI_COMMIT_SHORT_SHA}</commit>
                        <sha>${env.CI_COMMIT_SHA}</sha>
                    </additionalProperties>
                </configuration>
            </execution>
        </executions>
    </plugin>
    ```

- **Runtime**: the versions of Java, Spring Boot and Apache Camel, and the active Spring profiles.
- **SIP modules** that are active in the adapter. A module that is on the classpath but has turned
  itself off is listed separately. For example, the Test Kit is only active with the profile `test`
  or when runtime tests are enabled.
- **SIP features** that are turned on, with their version.

The `STRUCTURE` part shows how the declared elements are connected:

- **Integration scenarios** with their request and response models. `custom orchestration` marks a
  scenario that overrides `getOrchestrator()`. Below each scenario are the connectors and composite
  processes that provide its requests and those that consume them.
- For every **connector**, its connector group, its external endpoint and the steps that run on the
  request and on the response, in the order in which they run: the connector extensions and
  processors, ordered as described in [Attaching Connector Extensions](../guides/building-adapters.md#attaching-connector-extensions),
  and the marshalling and unmarshalling of the connector. Endpoints are shown without their query
  parameters and with credentials masked. Property placeholders are resolved.
- **Connector groups** with their connectors. A group that no `@ConnectorGroup` class defines is
  marked as created implicitly.
- **Composite processes**, with the scenario they serve and the scenarios they call. Only listed if
  the adapter has composite processes.
- **Disabled** elements, which are annotated with `@Disabled` or belong to a disabled scenario or
  connector group. Only listed if there are any.

The startup info never stops the adapter. If a detail cannot be determined, a note takes its place
and the rest is still logged. The cause is logged at level `DEBUG` by the loggers in
`one.x1f.sip.foundation.core.startup`.

To log only the line `SIP Framework - Adapter <name> <version> started and ready`, set:

```yaml
sip:
  core:
    startup-info:
      enabled: false
```

### SIP Details in actuator info endpoint

Under actuator endpoint `/actuator/info` there is basic information about the adapter (`adapter-name`, `adapter-version`,
`sip-framework-version`).
Additionally, there is also a list of all markdown files located in the adapter root directory, with their names and
content exposed.

By default, a mandatory **build-info** maven plugin is located in the `pom.xml` of adapter's application
module, which provides all basic information for this feature. We highly recommend using this plugin in your adapter!

**Warning about potential issue during development:**

There is one unpredictable problem with this feature that could happen only in your local environment and it
depends on IDE used for development. It is happening only after initial adapter generation and build/rebuild process
is executed after `mvn clean install` command.

Keep in mind that even if build and rebuild processes are not executed explicitly, simple running of the adapter could
execute them in the background, depending on IDE used.

Build/rebuild processes are deleting some generated sources. In our case build-info.properties which is used for
fetching adapter basic information is deleted.

The problem itself could be resolved by doing build/rebuild explicitly before `mvn clean install`.
Or for example in IntelliJ IDE by updating the specific settings:

Uncheck "Clear Output Directory On Rebuild" field which can be found under File -> Settings ->
Build, Execution, Deployment -> Compiler. Keep in mind that this setup has to be done with every new adapter created
or new IntelliJ repository used.

Check the image and additional warning message by IntelliJ:

> **WARNING**
> 
> If option *Clear output directory on rebuild* is enabled, the entire contents of directories where generated sources
> are stored **WILL BE CLEARED** on rebuild.


![Image of SIP connected systems](../img/intellij_setting_clear_on_rebuild.png "IntelliJ rebuild settings")


### Exception handling

SIP Framework offers a few types of exceptions. The base ones are:
- SIPFrameworkException - used for exceptions that may occur in the framework
- SIPAdapterException - used in adapter development, all custom exceptions should be extended from it
  - ModelValidationException - derived from SIPAdapterException, should be thrown for invalid models
  - ModelTransformationException - derived from SIPAdapterException, should be thrown for unsuccessful model transformation

If there is a need for additional exceptions it is highly encouraged that they have 
one of SIP base exceptions as parent class.
This provides uniformed data of exception origin for easier handling.
