# Your first adapter

[TOC]

This page takes you from an empty directory to a running adapter with a passing
[Test Kit](../guides/testing.md) test. You build one integration scenario, `say-hello`, with two
connectors:

- an inbound REST connector that receives a name, for example `{"name": "Ada"}`, and
- an outbound connector that writes the greeting `Hello, Ada!` into a directory, which stands in for
  an external system, and returns it as the adapter's response.

You need Java 21 or newer and Maven, as described in the [Installation guide](./installation.md).
The page uses SIP Framework 5.0.0. Every command runs in a terminal; the Java and YAML files are
complete, so you can copy them as they are.

## 1. Generate the project with the archetype

Run the SIP archetype in an empty directory:

```shell
mvn archetype:generate \
  -DinteractiveMode=false \
  -DarchetypeGroupId=one.x1f.sip.foundation \
  -DarchetypeArtifactId=sip-archetype \
  -DarchetypeVersion=5.0.0 \
  -DgroupId=one.x1f.sip.adapter \
  -DartifactId=hello-adapter \
  -DprojectName=HelloAdapter \
  -Dversion=1.0.0-SNAPSHOT \
  -DpackageSuffix=hello \
  -Dpackage=one.x1f.sip.adapter.hello \
  -DconnectorGroup1=frontend \
  -DconnectorGroup2=archive \
  -DuseLombok=n \
  -DuseSoap=n \
  -DuseSipSecurity=n \
  -DcreateDemoAdapter=n \
  -DuseSipCloudFramework=n \
  -DuseJibPlugin=n
cd hello-adapter
```

Maven prints `BUILD SUCCESS` and creates the project in `hello-adapter`. The two connector group
names, `frontend` and `archive`, become packages under `connectorgroups`. The options switch off
everything this example does not use, such as Lombok and SIP Security. What each option does is
described in [SIP Archetype](./create-an-adapter.md).

The parts of the generated project that this page uses are:

```text
hello-adapter
├───pom.xml
└───src
    ├───main
    │   ├───java/one/x1f/sip/adapter/hello
    │   │   ├───connectorgroups
    │   │   │   ├───archive
    │   │   │   │   └───connectors
    │   │   │   └───frontend
    │   │   │       └───connectors
    │   │   └───scenarios
    │   │       ├───definitions
    │   │       └───models
    │   └───resources
    │       └───application.yaml
    └───test
        ├───java/one/x1f/sip/adapter/hello
        └───resources
            └───application.yaml
```

## 2. Define the integration scenario

An integration scenario links the connectors of one flow and defines the common domain model (CDM)
that they exchange. In this example the CDM of the request is a record with one field, the name.

Create `src/main/java/one/x1f/sip/adapter/hello/scenarios/models/HelloRequest.java`:

```java
package one.x1f.sip.adapter.hello.scenarios.models;

public record HelloRequest(String name) {
}
```

Create `src/main/java/one/x1f/sip/adapter/hello/scenarios/definitions/SayHello.java`:

```java
package one.x1f.sip.adapter.hello.scenarios.definitions;

import one.x1f.sip.adapter.hello.scenarios.models.HelloRequest;
import one.x1f.sip.foundation.core.declarative.annotation.IntegrationScenario;
import one.x1f.sip.foundation.core.declarative.scenario.IntegrationScenarioBase;

@IntegrationScenario(
        scenarioId = SayHello.ID,
        requestModel = HelloRequest.class,
        responseModel = String.class)
public class SayHello extends IntegrationScenarioBase {
    public static final String ID = "say-hello";
}
```

The class extends `IntegrationScenarioBase` and is annotated with `@IntegrationScenario`. The
`scenarioId` is what the connectors refer to. `requestModel` is the CDM that the inbound connector
hands over, and `responseModel` is the type of the response, here the greeting text. All fields of
the annotation are described in
[Integration Scenarios](../guides/building-adapters.md#integration-scenarios).

## 3. Define the connector groups and connectors

A connector group holds the connectors that talk to the same external system. This adapter has two:
`frontend` for the callers of the REST endpoint and `archive` for the directory the greetings are
written to.

### Connector groups

Create `src/main/java/one/x1f/sip/adapter/hello/connectorgroups/frontend/FrontendConnectorGroup.java`:

```java
package one.x1f.sip.adapter.hello.connectorgroups.frontend;

import one.x1f.sip.foundation.core.declarative.annotation.ConnectorGroup;
import one.x1f.sip.foundation.core.declarative.connectorgroup.ConnectorGroupBase;

@ConnectorGroup(groupId = FrontendConnectorGroup.ID)
public class FrontendConnectorGroup extends ConnectorGroupBase {
    public static final String ID = "frontend";
}
```

Create `src/main/java/one/x1f/sip/adapter/hello/connectorgroups/archive/ArchiveConnectorGroup.java`:

```java
package one.x1f.sip.adapter.hello.connectorgroups.archive;

import one.x1f.sip.foundation.core.declarative.annotation.ConnectorGroup;
import one.x1f.sip.foundation.core.declarative.connectorgroup.ConnectorGroupBase;

@ConnectorGroup(groupId = ArchiveConnectorGroup.ID)
public class ArchiveConnectorGroup extends ConnectorGroupBase {
    public static final String ID = "archive";
}
```

### Inbound connector

The inbound connector is the entry point of the adapter. It extends `RestInboundConnectorBase` and
defines a `POST /hello` endpoint in `configureRest(RestDefinition)`. The request body is read as a
`HelloRequest`, and the response is the greeting text.

Create `src/main/java/one/x1f/sip/adapter/hello/connectorgroups/frontend/connectors/SayHelloInConnector.java`:

```java
package one.x1f.sip.adapter.hello.connectorgroups.frontend.connectors;

import one.x1f.sip.adapter.hello.connectorgroups.frontend.FrontendConnectorGroup;
import one.x1f.sip.adapter.hello.scenarios.definitions.SayHello;
import one.x1f.sip.adapter.hello.scenarios.models.HelloRequest;
import one.x1f.sip.foundation.core.declarative.annotation.InboundConnector;
import one.x1f.sip.foundation.core.declarative.connector.RestInboundConnectorBase;
import org.apache.camel.model.rest.RestDefinition;

@InboundConnector(
        connectorId = "say-hello-in",
        connectorGroup = FrontendConnectorGroup.ID,
        integrationScenario = SayHello.ID,
        requestModel = HelloRequest.class,
        responseModel = String.class)
public class SayHelloInConnector extends RestInboundConnectorBase {

    @Override
    protected void configureRest(RestDefinition definition) {
        definition.post("/hello").type(HelloRequest.class).outType(String.class);
    }
}
```

### Outbound connector

The outbound connector extends `GenericOutboundConnectorBase`. Its endpoint, returned by
`defineOutgoingEndpoint()`, is the Apache Camel File component, which writes each message into the
directory named by the configuration key `endpoint.out.archive.uri`. You set that key in the next
step.

Before the message reaches the endpoint, the method annotated with `@RequestProcessor` turns the
CDM into the format of the external system: the greeting text. The File component leaves the
message as it is, so the same text comes back as the response of the connector.

Create `src/main/java/one/x1f/sip/adapter/hello/connectorgroups/archive/connectors/ArchiveGreetingOutConnector.java`:

```java
package one.x1f.sip.adapter.hello.connectorgroups.archive.connectors;

import one.x1f.sip.adapter.hello.connectorgroups.archive.ArchiveConnectorGroup;
import one.x1f.sip.adapter.hello.scenarios.definitions.SayHello;
import one.x1f.sip.adapter.hello.scenarios.models.HelloRequest;
import one.x1f.sip.foundation.core.declarative.annotation.OutboundConnector;
import one.x1f.sip.foundation.core.declarative.annotation.connector.extension.RequestProcessor;
import one.x1f.sip.foundation.core.declarative.connector.GenericOutboundConnectorBase;
import org.apache.camel.builder.EndpointProducerBuilder;
import org.apache.camel.builder.endpoint.StaticEndpointBuilders;

@OutboundConnector(
        connectorId = "archive-greeting-out",
        connectorGroup = ArchiveConnectorGroup.ID,
        integrationScenario = SayHello.ID,
        requestModel = HelloRequest.class,
        responseModel = String.class)
public class ArchiveGreetingOutConnector extends GenericOutboundConnectorBase {

    @Override
    protected EndpointProducerBuilder defineOutgoingEndpoint() {
        return StaticEndpointBuilders.file("{{endpoint.out.archive.uri}}");
    }

    @RequestProcessor
    public String toGreeting(HelloRequest request) {
        return "Hello, " + request.name() + "!";
    }
}
```

Other endpoint types, model mappers and the other ways to attach processing steps are described in
[Connectors](../guides/building-adapters.md#connectors) and
[Attaching Connector Extensions](../guides/building-adapters.md#attaching-connector-extensions).

## 4. Configure the adapter

The generated `src/main/resources/application.yaml` already configures the REST endpoints: they are
served under the context path `/adapter` and read and write JSON.

Add the archive directory to the end of `src/main/resources/application.yaml`:

```yaml
endpoint:
  out:
    archive:
      uri: target/greetings
```

`endpoint.out.archive.uri` is a key of your adapter, not of the SIP Framework. Its name follows the
convention described in [Endpoint configuration](../guides/building-adapters.md#endpoint-configuration).

When the tests run, Spring Boot reads `src/test/resources/application.yaml` instead of the main
file, because both have the same name. Add the same lines to the end of
`src/test/resources/application.yaml`, so that the file reads:

```yaml
spring:
  profiles:
    active: test

endpoint:
  out:
    archive:
      uri: target/greetings
```

## 5. Run the adapter

Start the adapter from the `hello-adapter` directory:

```shell
mvn spring-boot:run
```

When the adapter has started, it logs its details and the parts you have defined, and how they
are connected:

```text
SIP Framework - Adapter hello-adapter 1.0.0-SNAPSHOT started and ready
════════════════════════════════════════════════════════════════════════════════════════════════════
 ADAPTER
  Name             hello-adapter
  Version          1.0.0-SNAPSHOT
  SIP Framework    5.0.0
  Build time       2026-12-17T08:15:30.123Z
  Runtime          Java 21.0.5+11-LTS (Eclipse Adoptium), Spring Boot 4.2.0, Apache Camel 4.22.3
  Active profiles  default (no active profile)
  SIP modules      sip-core (on the classpath, but not active: sip-test-kit)
  SIP features     adapter-routes v2, health v1, info v1
────────────────────────────────────────────────────────────────────────────────────────────────────
 STRUCTURE
  2 connector groups, 1 integration scenario, 0 composite processes, 2 connectors (1 inbound, 1 outbound)

  Integration scenarios
  └─ say-hello  (request HelloRequest, response String)
     ├─ provided by
     │  └─ inbound connector say-hello-in  [group frontend]
     │     └─ endpoint  post:/hello
     └─ consumed by
        └─ outbound connector archive-greeting-out  [group archive]
           ├─ endpoint  file://target/greetings
           └─ request   toGreeting

  Connector groups
  ├─ archive
  │  └─ outbound archive-greeting-out ← say-hello
  └─ frontend
     └─ inbound  say-hello-in → say-hello
════════════════════════════════════════════════════════════════════════════════════════════════════
```

The output is described in [Adapter startup info](../operations/core-features.md#adapter-startup-info).

Leave the adapter running for the next step.

## 6. Call the adapter

In a second terminal, in the `hello-adapter` directory, send a name to the endpoint:

```shell
curl -s -X POST http://localhost:8080/adapter/hello \
  -H 'Content-Type: application/json' \
  -d '{"name": "Ada"}'
```

The adapter answers with the greeting as a JSON string:

```text
"Hello, Ada!"
```

The outbound connector has written the same greeting into the archive directory:

```shell
cat target/greetings/*
```

```text
Hello, Ada!
```

Stop the adapter with `Ctrl+C` in the first terminal. The Test Kit starts the adapter on the same
port, 8080, so the next step fails while the adapter is still running.

## 7. Assert the result with the Test Kit

The Test Kit runs the adapter, sends a test request to the inbound connector and replaces the
endpoint of every outbound connector with a mock, so no file is written. It then compares what the
mock received with your expectations.

Create the test class `src/test/java/one/x1f/sip/adapter/hello/HelloAdapterTest.java`. It extends
`SIPBatchTest`, which runs every test case in the test case definition file:

```java
package one.x1f.sip.adapter.hello;

import one.x1f.sip.foundation.testkit.SIPBatchTest;
import org.springframework.test.annotation.DirtiesContext;

@DirtiesContext
class HelloAdapterTest extends SIPBatchTest {
}
```

Create the test case definition `src/test/resources/test-case-definition.yml`:

```yaml
test-case-definitions:
  - TITLE: "Say hello to Ada"
    WHEN-execute:
      connectorId: "say-hello-in"
      with:
        body:
          value: '{"name": "Ada"}'
    THEN-expect:
      - endpointId: "sip-connector_archive-greeting-out_externalEndpoint_processor"
        having:
          body:
            value: "Hello, Ada!"
```

`WHEN-execute` sends `{"name": "Ada"}` to the inbound connector. It names the connector by its
`connectorId`, `say-hello-in`, and the Test Kit converts the body to the connector's request model,
`HelloRequest`. The body is not a plain string but an object: its `value` key holds the content.

`THEN-expect` checks what the mocked archive received. It names the mocked endpoint by its
`endpointId`, which the framework builds from the outbound connector's id:

```text
sip-connector_<connectorId>_externalEndpoint_processor
```

For the outbound connector `archive-greeting-out`, this is
`sip-connector_archive-greeting-out_externalEndpoint_processor`. The test report below prints the
same id, so you can copy it from there for your own connectors. Instead of the `endpointId`, the
entry can also name the outbound connector directly with `connectorId: "archive-greeting-out"`.

There is no `WITH-mocks` entry, so the mock returns the message it received, as the File component
does. The adapter's response can be checked with a further `THEN-expect` entry. That entry, and the
format of each section, is described in [Defining a Test Case](../guides/testing.md#defining-a-test-case).

Run the tests:

```shell
mvn test
```

The Test Kit prints a report for the test case, and Maven reports the test as passed:

```text
-----------------------------
| SIP Test Execution Report |
-----------------------------

    Test "Say hello to Ada" executed successfully.
    Actual response:
      Body: Hello, Ada!
    Endpoints:
      Endpoint "sip-connector_archive-greeting-out_externalEndpoint_processor" was mocked
      Validation successful
      Validation details:
        Body validation successful
      Received:
       Body: Hello, Ada!
      Expected:
       Body: Hello, Ada!

-----------------------------
```

```text
[INFO] Tests run: 2, Failures: 0, Errors: 0, Skipped: 0
[INFO] BUILD SUCCESS
```

The second test is the `contextLoads` test that the archetype generated. If you change the expected
body `value` in `test-case-definition.yml`, for example to `"Hello, Bob!"`, the report shows
`Validation unsuccessful` and `mvn test` fails.

Your adapter is complete. Composite processes, exception handling and the other building blocks are
described in [Building adapters](../guides/building-adapters.md).
