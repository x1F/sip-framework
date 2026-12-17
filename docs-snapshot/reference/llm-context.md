# SIP Framework context for LLMs

This page condenses the developer documentation of the SIP Framework into one Markdown file. It is
written to be loaded into the context of a large language model (LLM) before you ask the model to
build a SIP adapter or to change an existing one. It states the concepts, the project layout, the
exact names of the classes, annotations and methods an adapter uses, and the rules that the
framework checks when an adapter starts.

Every section links the full page it condenses. Where this page and a full page differ, the full
page is the reference.

## How to use this page

- Load the whole file, unchanged, at the start of the conversation. The sections build on each
  other.
- Then describe the integration: the external systems, the operations between them, their data
  formats and protocols, and the expected responses.
- Ask the model to follow the rules on this page and to use only the classes, annotations and
  configuration keys named here or in the linked pages.

The page describes the SIP Framework as of release 5.0: Maven group id `one.x1f.sip.foundation`,
Java packages under `one.x1f.sip.foundation`, Java 21 or newer, Spring Boot 4 (Spring Framework 7),
Apache Camel 4 and Jackson 3.

The examples use one invented adapter that creates partners in a CRM. Its classes, such as
`CreatePartner`, `PartnerCdm` or `CreatePartnerCrmOutConnector`, stand for adapter code. Every
framework type is listed in "Where the types live".

## What a SIP adapter is

A SIP adapter is a standalone Spring Boot application, built on Apache Camel, that connects two or
more external systems. Every adapter has the same structure, whoever builds it. You describe its
parts as annotated Java classes, and the SIP Framework builds the Camel routes that connect them
when the adapter starts. You do not write Camel `RouteBuilder` classes for the integration flow.

The parts of an adapter are:

| Part | What it is | How you declare it |
|---|---|---|
| integration scenario | Links connectors into one flow, usually one concrete operation such as "create a partner". Defines the common domain model (CDM) of that flow. | A class that extends `IntegrationScenarioBase`, annotated with `@IntegrationScenario` |
| connector | Holds one external endpoint and represents one integration side. It is inbound (receives data) or outbound (sends data) and translates between the model of its system and the CDM. | A class that extends a connector base class, annotated with `@InboundConnector` or `@OutboundConnector` |
| connector group | Groups the connectors that talk to the same external system. | Optional: a class that extends `ConnectorGroupBase`, annotated with `@ConnectorGroup` |
| composite process | Combines several integration scenarios into one flow, with order, conditions, loops and mappings between their CDMs. | A class that extends `CompositeProcessBase`, annotated with `@CompositeProcess` |

An adapter contains one or more integration scenarios. Full description:
[Building adapters](../guides/building-adapters.md#concepts) and [Why SIP](../overview.md).

### Common domain model (CDM)

The common domain model (CDM) is the shared data model of one integration scenario. It is the
contract between the connectors of that scenario:

- The integration scenario names its CDM in `requestModel` and, if the flow returns something, in
  `responseModel`.
- Every connector translates between the model of its external system and the CDM. Systems meet
  only in the CDM, so a change to one system's model stays inside that system's connector.
- At the borders of the scenario, the framework checks that the body is an instance of the CDM
  class. A failed check ends the exchange with a `SIPFrameworkException` whose message starts with
  `Data type mismatch in Connector`. It almost always means that a model mapper is missing or is
  attached to the wrong flow.

The CDM classes are plain Java objects with no integration logic.

### Request flow

The following diagram shows how one request travels through an adapter with one inbound and one
outbound connector. The response flow back is optional.

```plantuml
@startuml
hide footbox
participant "System A" as SA
participant "Inbound connector" as IC
participant "Integration scenario" as IS
participant "Outbound connector" as OC
participant "System B" as SB
SA -> IC : request (model of A)
IC -> IS : request (CDM)
IS -> OC : request (CDM)
OC -> SB : request (model of B)
SB --> OC : response (model of B)
OC --> IS : response (CDM)
IS --> IC : response (CDM)
IC --> SA : response (model of A)
@enduml
```

In words:

1. The inbound connector receives the request in the model of System A. Its request extensions,
   such as a model mapper, turn it into the scenario's request CDM.
2. The integration scenario passes the CDM to its outbound connectors. With more than one outbound
   connector, or with conditions, the scenario's orchestration decides which connector is called
   when.
3. The outbound connector turns the CDM into the model of System B and calls the external
   endpoint.
4. On the way back, the outbound connector turns the response into the scenario's response CDM,
   and the inbound connector turns it into the response model of System A.

### Orchestration

Orchestration is the custom behaviour you add at three predefined points:

| Point | What you control | How you write it |
|---|---|---|
| connector | The request flow and the optional response flow of the connector | Connector extensions: model mappers, processor methods and route extensions |
| integration scenario | The order in which connectors are called, conditions, loops and response aggregation | `getOrchestrator()` with the `ScenarioOrchestrator` DSL |
| composite process | The order of integration scenarios, conditions, loops and mappings between CDMs | `getOrchestrator()` with the `ProcessOrchestrator` DSL |

## Project layout

An adapter is a Maven project whose parent POM is `sip-starter-parent`. The
[SIP archetype](../getting-started/create-an-adapter.md) generates it with this layout:

```text
<adapter>
├───pom.xml
└───src
    ├───main
    │   ├───java/<package>
    │   │   ├───SIPApplication.java          entry class, annotated with @SIPIntegrationAdapter
    │   │   ├───config                       adapter-wide configuration, exception handlers
    │   │   ├───connectorgroups
    │   │   │   ├───<connectorGroup1>        one package per external system
    │   │   │   │   ├───config               configuration classes
    │   │   │   │   ├───connectors           inbound and outbound connectors
    │   │   │   │   ├───models               (optional) data model of the external system
    │   │   │   │   ├───processors           Camel processors
    │   │   │   │   ├───transformers         mappers between the system model and the CDM
    │   │   │   │   └───validators           Camel validators
    │   │   │   └───<connectorGroup2>
    │   │   └───scenarios
    │   │       ├───definitions              integration scenario classes
    │   │       ├───models                   CDM classes
    │   │       └───processes                composite process classes
    │   └───resources
    │       └───application.yaml
    └───test
        ├───java/<package>                   Test Kit test classes
        └───resources
            ├───application.yaml             test configuration, read instead of the main file
            └───test-case-definition.yml     Test Kit test cases (you add this file)
```

Rules for the layout:

- Put each class in the package for its job. All classes in a connector group relate to that one
  external system only.
- **Connector groups do not import each other.** A connector group uses its own classes, the CDM
  and the framework, never the classes of another connector group. Types that several connector
  groups need belong in `scenarios/models`.
- The parent POM runs two goals of the `sip-maven-plugin` at build time.
  `connectors-cross-dependencies-check` fails the build when it finds imports between connector
  packages. `declarative-structure-check` fails the build when a class with a SIP annotation does
  not extend the matching base class, and warns about a non-abstract class that extends a base
  class without the annotation.
- To integrate a further system, add a package under `connectorgroups` with the same sub-packages.
- The entry class is annotated with `@SIPIntegrationAdapter`, which includes
  `@SpringBootApplication`. Do not add `@SpringBootApplication` as well.
- The framework finds the parts of an adapter through Spring's component scan: the SIP annotations
  are themselves annotated with `@Component`. A class outside the packages that Spring scans is not
  part of the adapter. Keep every part below the package of the entry class.

Full description: [Project structure](../guides/building-adapters.md#project-structure).

## Ids and naming

Every part has an id, and the parts refer to each other by id. Keep the id in a
`public static final String ID` constant of the class and refer to that constant:

```java
@IntegrationScenario(scenarioId = SayHello.ID, requestModel = HelloRequest.class, responseModel = String.class)
public class SayHello extends IntegrationScenarioBase {
    public static final String ID = "say-hello";
}
```

| Id | Set in | Referred to by |
|---|---|---|
| `scenarioId` | `@IntegrationScenario` | `integrationScenario` of every connector of the scenario |
| `groupId` | `@ConnectorGroup` | `connectorGroup` of every connector of the group |
| `connectorId` | `@InboundConnector`, `@OutboundConnector` | The scenario orchestration DSL, the Test Kit and the route ids |
| `processId` | `@CompositeProcess` | The process itself only |

- Ids must be unique within their kind. Two connectors, or two scenarios, with the same id stop the
  startup.
- `connectorId` is optional. Without it, the framework generates
  `<in|out>-<scenarioId>-<connectorGroup>`, for example `in-say-hello-frontend`. Set it explicitly:
  the Test Kit, the logs and the route ids all use it.
- A connector may refer to a `connectorGroup` that has no class. The framework then creates the
  group with that id.

The framework builds the Camel route ids from the connector id. You need them to read logs and
traces, and the Test Kit uses them as `endpointId`:

| Route id | What it is |
|---|---|
| `sip-connector_<connectorId>_externalEndpoint` | Route that holds the connector's external endpoint |
| `sip-connector_<connectorId>_externalEndpoint_processor` | The step of an outbound connector that calls the external system. The Test Kit mocks it. |
| `sip-connector_<connectorId>_requestOrchestration` | Route that runs the connector's request extensions |
| `sip-connector_<connectorId>_requestOrchestration_processor` | Inbound connector: the id under which a Test Kit `THEN-expect` entry checks the adapter's response |
| `sip-connector_<connectorId>_responseOrchestration` | Route that runs the connector's response extensions |
| `sip-connector_<connectorId>_scenarioHandoff` | Inbound connector: hands the CDM to the scenario |
| `sip-connector_<connectorId>_scenarioTakeover` | Outbound connector: takes the CDM over from the scenario |
| `<connectorId>-extension-request-<extensionName>` | One route per request extension; the name of a method-based extension is the method name |
| `sip-scenario_<scenarioId>...` | Orchestration routes of an integration scenario |

When the adapter has started, it logs the parts the framework found and how they are connected. A
part missing from this tree was not picked up as a bean:

```text
SIP Framework - Adapter hello-adapter 1.0.0-SNAPSHOT started and ready
...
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
...
```

Full description: [Framework internals](../guides/internals.md#how-routes-are-assembled).

## Where the types live

Import the framework types from these packages. All of them are in `sip-core`, except where the
table names another module.

| Package | Types |
|---|---|
| `one.x1f.sip.foundation.core.annotation` | `SIPIntegrationAdapter` |
| `one.x1f.sip.foundation.core.declarative.annotation` | `IntegrationScenario`, `InboundConnector`, `OutboundConnector`, `ConnectorGroup`, `CompositeProcess`, `UseRequestModelMapper`, `UseResponseModelMapper`, `ConfigurationHandler`, `ConnectorExceptionHandler`, `Disabled` |
| `one.x1f.sip.foundation.core.declarative.annotation.connector` | `CleanupHeaders` |
| `one.x1f.sip.foundation.core.declarative.annotation.connector.extension` | `RequestProcessor`, `ResponseProcessor`, `RequestExtension`, `ResponseExtension`, `HeaderParameter`, `ExecutionOrder`, `ExecuteBefore`, `ExecuteAfter` |
| `one.x1f.sip.foundation.core.declarative.annotation.rest` | `ParameterMapping`, `PathParameter`, `QueryParameter` |
| `one.x1f.sip.foundation.core.declarative.scenario` | `IntegrationScenarioBase` |
| `one.x1f.sip.foundation.core.declarative.connectorgroup` | `ConnectorGroupBase` |
| `one.x1f.sip.foundation.core.declarative.connector` | `GenericInboundConnectorBase`, `RestInboundConnectorBase`, `GenericOutboundConnectorBase`, `ConnectorProcessor`, `ConnectorExtension` |
| `one.x1f.sip.foundation.core.declarative.process` | `CompositeProcessBase` |
| `one.x1f.sip.foundation.core.declarative.model` | `ModelMapper`, `MarshallerDefinition`, `UnmarshallerDefinition` |
| `one.x1f.sip.foundation.core.declarative.configuration` | `ConfigurationDefinition`, `ConnectorOnExceptionDefinition` |
| `one.x1f.sip.foundation.core.declarative.orchestration` | `Orchestrator` |
| `one.x1f.sip.foundation.core.declarative.orchestration.scenario` | `ScenarioOrchestrator`, `ScenarioOrchestrationInfo`, `ScenarioOrchestrationContext` |
| `one.x1f.sip.foundation.core.declarative.orchestration.scenario.dsl` | `ScenarioContextPredicates` |
| `one.x1f.sip.foundation.core.declarative.orchestration.process` | `ProcessOrchestrator`, `CompositeProcessOrchestrationInfo`, `CompositeProcessOrchestrationContext`, `ProcessOrchestrationContextPredicates` |
| `one.x1f.sip.foundation.core.util.exception` | `SIPAdapterException`, `ModelValidationException`, `ModelTransformationException`, `SIPFrameworkException` |
| `one.x1f.sip.foundation.soap.declarative.connector` (`sip-soap-starter`) | `SoapOperationInboundConnectorBase`, `SoapOperationOutboundConnectorBase` |
| `one.x1f.sip.foundation.testkit` (`sip-test-kit`) | `SIPBatchTest` |

Endpoints are built with Apache Camel's `org.apache.camel.builder.endpoint.StaticEndpointBuilders`,
and the DSL handles are Camel's `org.apache.camel.model.RouteDefinition` and
`org.apache.camel.model.rest.RestDefinition`.

JSON is handled by Jackson 3. Its classes live in `tools.jackson.*` packages, for example
`tools.jackson.databind.json.JsonMapper`; the Jackson annotations, such as `@JsonProperty`, stay in
`com.fasterxml.jackson.annotation`. Camel's JSON data format comes from `camel-jackson3`, so
`clause.json(...)` in a `MarshallerDefinition` or `UnmarshallerDefinition` uses Jackson 3. Do not
import `com.fasterxml.jackson.databind` classes in new code.

To switch a part off without deleting it, annotate its class with `@Disabled`. The framework then
leaves it out of the adapter.

## Integration scenarios

Create a class that extends `IntegrationScenarioBase` and annotate it with `@IntegrationScenario`:

| Field | Required | Meaning |
|---|---|---|
| `scenarioId` | yes | Unique id. Connectors join the scenario by naming it in `integrationScenario`. |
| `requestModel` | yes | The request CDM. |
| `responseModel` | no | The response CDM. Leave it out if the flow returns nothing. |
| `pathToDocumentationResource` | no | Path to a Markdown file that documents the scenario. |

```java
@IntegrationScenario(
        scenarioId = CreatePartner.ID,
        requestModel = PartnerCdm.class,
        responseModel = PartnerCreatedCdm.class)
public class CreatePartner extends IntegrationScenarioBase {
    public static final String ID = "create-partner";
}
```

A scenario without its own orchestration works in two cases: it has exactly one outbound
connector, whose response it returns unchanged, or it has no `responseModel`, and the request then
goes to every outbound connector. In every other case, define a scenario orchestration, described
in the section "Scenario orchestration" below.

Full description: [Integration scenarios](../guides/building-adapters.md#integration-scenarios).

## Connector groups

A connector group class is optional. Define one to give the group documentation:

```java
@ConnectorGroup(groupId = PartnerSystemConnectorGroup.ID)
public class PartnerSystemConnectorGroup extends ConnectorGroupBase {
    public static final String ID = "partner-system";
}
```

`@ConnectorGroup` has the fields `groupId` (required) and `pathToDocumentationResource` (optional
path to a Markdown file that documents the group).

## Connectors

`@InboundConnector` and `@OutboundConnector` have the same fields:

| Field | Required | Meaning |
|---|---|---|
| `connectorId` | no | Unique id. Generated from the direction, scenario id and group id if missing, as described in "Ids and naming"; set it explicitly. |
| `connectorGroup` | yes | Id of the connector group. |
| `integrationScenario` | yes | `scenarioId` of the scenario the connector takes part in. |
| `requestModel` | yes | Inbound: the model the connector receives from its system. Outbound: the model it sends to its system. |
| `responseModel` | no | Inbound: the model it returns to its caller. Outbound: the model its system returns. |
| `domains` | no | Domains the connector is part of. |
| `pathToDocumentationResource` | no | Path to a Markdown file that documents the connector. |

`requestModel` and `responseModel` of a connector are the models of the **external system**. The
CDM is set on the scenario. If they differ, the connector needs a mapping, described in the
section "Connector extensions" below.

### Inbound connectors

Choose the base class by the technology of the endpoint:

| Base class | Use it for | Override |
|---|---|---|
| `GenericInboundConnectorBase` | Any Camel consumer: file, FTP, JMS, Kafka, mail and others | `EndpointConsumerBuilder defineInitiatingEndpoint()` |
| `RestInboundConnectorBase` | A REST endpoint | `void configureRest(RestDefinition definition)` |
| `SoapOperationInboundConnectorBase<T>` | One operation of a SOAP service; `T` is the service interface generated from the WSDL | `String getServiceOperationName()` |

```java
@InboundConnector(
        connectorId = "partner-file-in",
        connectorGroup = PartnerSystemConnectorGroup.ID,
        integrationScenario = ImportPartners.ID,
        requestModel = String.class)
@UseRequestModelMapper(PartnerCsvToCdmMapper.class)   // String -> the request CDM of ImportPartners
public class PartnerFileInConnector extends GenericInboundConnectorBase {

    @Override
    protected EndpointConsumerBuilder defineInitiatingEndpoint() {
        return StaticEndpointBuilders.file("{{endpoint.in.partner-system.uri}}");
    }
}
```

A REST inbound connector defines **exactly one** REST operation; a second one stops the startup.
Read path and query parameters with a `@ParameterMapping` method, described in the section
"Processor methods" below:

```java
@InboundConnector(
        connectorId = "create-partner-rest-in",
        connectorGroup = "portal",
        integrationScenario = CreatePartner.ID,
        requestModel = PortalPartner.class,
        responseModel = PortalPartnerResult.class)
@UseRequestModelMapper(PortalPartnerToCdmMapper.class)                 // PortalPartner -> PartnerCdm
@UseResponseModelMapper(PartnerCreatedCdmToPortalResultMapper.class)   // PartnerCreatedCdm -> PortalPartnerResult
@ExecutionOrder(last = true)                                           // the mappers run after attachTenant
public class CreatePartnerRestInConnector extends RestInboundConnectorBase {

    @Override
    protected void configureRest(RestDefinition definition) {
        definition.post("/partners/{tenant}")
                .type(PortalPartner.class)
                .outType(PortalPartnerResult.class)
                .consumes("application/json");
    }

    @ParameterMapping
    public void attachTenant(PortalPartner partner, @PathParameter("tenant") String tenant) {
        partner.setTenant(tenant);
    }
}
```

The REST endpoints of an adapter are served under the Camel servlet path, `/adapter` by default, so
the operation above is `POST /adapter/partners/{tenant}`. SIP publishes the OpenAPI description of
these endpoints and a Swagger UI.

`GenericInboundConnectorBase` also has the hooks `defineRequestUnmarshalling()` and
`defineResponseMarshalling()`, which convert between the wire format and the connector's model.
`RestInboundConnectorBase` has no such hooks; Camel's REST binding converts the body.

### Outbound connectors

| Base class | Use it for | Override |
|---|---|---|
| `GenericOutboundConnectorBase` | Any Camel producer: HTTP, JMS, file, FTP, Kafka and others | `EndpointProducerBuilder defineOutgoingEndpoint()` |
| `SoapOperationOutboundConnectorBase<T>` | One operation of a SOAP service | `String getServiceOperationName()`, and `getServiceAddress()` unless a `CxfEndpoint` bean configures the address |

```java
@OutboundConnector(
        connectorId = "create-partner-crm-out",
        connectorGroup = "crm",
        integrationScenario = CreatePartner.ID,
        requestModel = CrmPartner.class,
        responseModel = CrmPartnerResult.class)
@UseRequestModelMapper(PartnerCdmToCrmPartnerMapper.class)
@UseResponseModelMapper(CrmPartnerResultToCdmMapper.class)
public class CreatePartnerCrmOutConnector extends GenericOutboundConnectorBase {

    @Override
    protected EndpointProducerBuilder defineOutgoingEndpoint() {
        return StaticEndpointBuilders.http("{{endpoint.out.crm.uri}}");
    }

    @Override
    protected Optional<MarshallerDefinition> defineRequestMarshalling() {
        return Optional.of(MarshallerDefinition.forClause(clause -> clause.json()));
    }

    @Override
    protected Optional<UnmarshallerDefinition> defineResponseUnmarshalling() {
        return Optional.of(UnmarshallerDefinition.forClause(clause -> clause.json(CrmPartnerResult.class)));
    }
}
```

- If the endpoint URI contains placeholders, the framework calls it as a dynamic endpoint (`toD`).
  `${...}` takes a value from the exchange, for example `${body.id}` or `${header.partnerId}`, and
  `{{...}}` takes a value from the configuration.
- `defineRequestMarshalling()` and `defineResponseUnmarshalling()` convert between the connector's
  model and the wire format. `MarshallerDefinition` and `UnmarshallerDefinition` are created with
  `forDataFormat(...)` or `forClause(...)`. Without an override, nothing is converted.

### Header cleanup

Headers travel with the message. A header set by the inbound side, such as the many headers of
Camel's REST endpoint, reaches the outbound endpoint and can make it fail. Annotate a connector
with `@CleanupHeaders` to remove every header that does not match one of the regular expressions in
`keep`. A pattern must match the **whole** header name and is case-insensitive, so `token` keeps
`Token` but not `x-token`:

- On an inbound connector, the headers are removed before the message reaches the scenario and
  restored on the response. Other connectors do not see them.
- On an outbound connector, the headers are removed just before the external endpoint is called and
  restored afterwards. Only the external system does not see them.

A removed header is restored only if no header of that name was set in the meantime.

```java
@CleanupHeaders(keep = {"token", "^mq-.+$"})
```

### SOAP connectors

SOAP connectors need `sip-soap-starter`; the archetype adds it with `useSoap=y`. Put the WSDL in
`src/main/resources` and run `mvn compile`: the `cxf-codegen-plugin` generates the service classes.
Each SOAP connector handles one operation of the service. Configure the service address and other
CXF options with a `CxfEndpoint` bean named after the service class. The adapter publishes its SOAP
services under `/soap-ws`.

```java
@InboundConnector(
        connectorGroup = "soap-customer-service",
        integrationScenario = UpdateCustomerScenario.ID,
        requestModel = UpdateCustomer.class)
public class UpdateCustomerConnector extends SoapOperationInboundConnectorBase<CustomerService> {

    @Override
    public String getServiceOperationName() {
        return "updateCustomer";
    }
}
```

Full description: [Connectors](../guides/building-adapters.md#connectors) and
[SIP SOAP Starter](../guides/soap.md).

## Connector extensions

Connector extensions are the steps of a connector's request flow and response flow: mapping between
models, reading parameters, validating, enriching. Every extension is a `ConnectorExtension`; a
`ConnectorProcessor` is an extension that is a Camel `Processor` and runs on every call.

On an inbound connector, the request extensions turn the connector's `requestModel` into the
scenario's request CDM, and the response extensions turn the response CDM into the connector's
`responseModel`. On an outbound connector, it is the other way round.

### Model mappers

A `ModelMapper<S, T>` maps a source model to a target model in `T mapToTargetModel(S sourceModel)`.
Attach it to a connector with `@UseRequestModelMapper` or `@UseResponseModelMapper` on the
connector class. The framework derives the types it must map between:

| Mapper | Inbound connector | Outbound connector |
|---|---|---|
| Request mapper | connector `requestModel` to scenario `requestModel` | scenario `requestModel` to connector `requestModel` |
| Response mapper | scenario `responseModel` to connector `responseModel` | connector `responseModel` to scenario `responseModel` |

At startup, the framework checks that the mapper's own types fit these types, and fails if they do
not. It uses the mapper's Spring bean if there is one, else a MapStruct mapper instance, else the
mapper's no-argument constructor.

```java
public class PortalPartnerToCdmMapper implements ModelMapper<PortalPartner, PartnerCdm> {

    @Override
    public PartnerCdm mapToTargetModel(PortalPartner source) {
        return new PartnerCdm(source.getName(), source.getTenant());
    }
}
```

### Processor methods

Annotate a public method of the connector with `@RequestProcessor` or `@ResponseProcessor` to add
it to the request or response flow. Three signatures are supported:

1. No parameters, returns a `ConnectorProcessor`: called once at startup; the returned processor is
   attached.
2. Returns `void`: called on every message, with the parameters filled in.
3. Returns any other type: like 2, and the returned object becomes the new body. This is a simple
   model mapper.

The parameters are filled in by type and annotation:

| Parameter | Receives |
|---|---|
| `org.apache.camel.Exchange` | The exchange |
| `org.apache.camel.Message` | The current message |
| annotated with `@HeaderParameter("name")` | The header of that name, converted to the parameter type |
| annotated with `@PathParameter("name")` or `@QueryParameter("name")` | The REST path or query parameter of that name, which Camel puts into a header of the same name |
| any other parameter | The body, converted with Camel's type converters. A missing body fails the call unless the parameter is annotated with `jakarta.annotation.Nullable`. |

`@ParameterMapping` is an alias of `@RequestProcessor`. Use it with `@PathParameter` and
`@QueryParameter` in REST connectors to make the intent clear.

```java
@RequestProcessor
public PartnerQuery toQuery(@HeaderParameter("partnerId") String id) {
    return new PartnerQuery(id);
}

@ResponseProcessor
public void maskPersonalData(PartnerCdm partner) {
    partner.setTaxId(null);
}
```

### Route extensions

Annotate a public method with `@RequestExtension` or `@ResponseExtension` to get Camel's DSL
handle for the flow. The method returns `void` and takes a `RouteDefinition` as its only parameter:

```java
@RequestExtension
public void logRequest(RouteDefinition route) {
    route.log("Request received: ${exchangeId}");
}
```

### Extensions from outside the connector

To attach an extension to a connector that you cannot or should not change, write a Spring bean
that implements `ConnectorExtension` or `ConnectorProcessor`, and name the connector's class or
`connectorId` in the annotation:

```java
@Component
@RequestProcessor(ClosedSourceInboundConnector.class)
class MessagePeek implements ConnectorProcessor {

    @Override
    public void process(Exchange exchange) {
        // inspect exchange.getMessage()
    }
}
```

### Ordering extensions

**Without an ordering annotation, the order of a connector's extensions is not deterministic.**
Order them whenever a connector has more than one extension in the same flow:

- `@ExecutionOrder(n)` runs extensions from the lowest to the highest number.
- `@ExecutionOrder(first = true)` and `@ExecutionOrder(last = true)` run an extension before or
  after all others. Each may be used at most once per connector.
- `@ExecuteBefore` and `@ExecuteAfter` order relative to another extension, named by its class or
  by `extensionName`. The name of a method-based extension is the method name.
- On the connector class, `@ExecutionOrder` orders the model mapper attached with
  `@UseRequestModelMapper` or `@UseResponseModelMapper`.

Absolute orderings are applied first, then relative ones. The framework logs the resulting order
of every connector at startup, in lines that start with `Order of request-extensions for
connector` and `Order of response-extensions for connector`.

### Older connector orchestration

Existing adapters may contain connectors that override `defineTransformationOrchestrator()` or
`getOrchestrator()` and return a `ConnectorOrchestrator` with request and response route
transformers. `defineTransformationOrchestrator()` and `ConnectorOrchestrator` are deprecated since
3.4.0 and marked for removal in a future major release. Such a connector
does not run connector extensions: the framework builds the extension chain only for a connector
that keeps the default `getOrchestrator()`. A connector that overrides
`defineTransformationOrchestrator()` together with `@UseRequestModelMapper` or
`@UseResponseModelMapper` stops the startup. Use connector extensions in new code.

Full description: [Connector orchestration](../guides/building-adapters.md#connector-orchestration).

## Scenario orchestration

Override `getOrchestrator()` in the integration scenario to define which outbound connectors are
called, in which order and under which conditions:

```java
@Override
public Orchestrator<ScenarioOrchestrationInfo> getOrchestrator() {
    return ScenarioOrchestrator.forOrchestrationDslWithResponse(PartnerCreatedCdm.class,
            dsl -> dsl.forInboundConnectors(CreatePartnerRestInConnector.class)
                    .callOutboundConnector(CreatePartnerCrmOutConnector.class)
                    .andAggregateResponse((latestResponse, previous) -> latestResponse)
                    .ifCase(context -> context.<PartnerCdm>getOriginalRequest().isVip())
                        .callOutboundConnector(NotifyVipDeskOutConnector.class)
                        .andNoResponseHandling()
                    .endCases());
}
```

Here the CRM's response becomes the aggregated response, so the scenario returns it even when the
VIP desk is called as well.

- `ScenarioOrchestrator.forOrchestrationDslWithResponse(ResponseCdm.class, dsl -> ...)` for a
  scenario with a `responseModel`, `forOrchestrationDslWithoutResponse(dsl -> ...)` for one
  without.
- Select the inbound side with `forInboundConnectors(Class...)` or `forInboundConnectors(String...)`
  (connector ids), or `forScenarioProviders(Class...)`. `forAnyUnspecifiedScenarioProvider()`
  covers every provider not named before and must be the last one. `endDefinitionForThisProvider()`
  returns to the previous scope to define the next provider.
- Call a consumer with `callOutboundConnector(Class)`, `callOutboundConnector(String)` or
  `callScenarioConsumer(Class)`. `callAnyUnspecifiedScenarioConsumer()` calls every consumer not
  named before and must be the last call.
- Each call can have `withRequestPreparation(context -> request)`, which returns the request for
  that call; without it, the call receives the original request. `withResponseCloner(...)` sets how
  the step's response is copied.
- Each call ends with exactly one of `andNoResponseHandling()`,
  `andHandleResponse((latestResponse, context) -> ...)` or
  `andAggregateResponse((latestResponse, previousAggregate) -> aggregate)`.
- Control flow: `ifCase(predicate)`, `elseIfCase(predicate)`, `elseCase()`, `endCases()`;
  `doWhile(predicate)` ... `endDoWhile()`; `forLoop(context -> iterations)` ... `endForLoop()`.
  `process(context -> ...)` runs code with the context without calling a consumer.
- `ScenarioContextPredicates` offers ready-made predicates: `hasHeader(name)`,
  `headerEquals(name, value)`, `originalRequestMatches(type, predicate)` and
  `responseMatches(predicate)`.

The scenario returns the aggregated response if one was set, and otherwise the response of the
latest call. In a scenario with a `responseModel`, the response of **every** outbound connector is
checked against that CDM, after the connector's response extensions, even if the orchestration
ignores it. If a request passes through the orchestration without calling any consumer, the
exchange fails with a `SIPFrameworkException`; give every branch a call, for example in
`elseCase()`.

`ScenarioOrchestrationContext` is passed to the lambdas. Its main methods are
`getOriginalRequest()`, `getResponse()`, `getResponseForLatestStep()`, `getAggregatedResponse()`,
`setAggregatedResponse(response, cloner)`, `getOrchestrationStepResponses()`,
`getFirstResponseFromConsumer(Class)`, `getLastResponseFromConsumer(Class)`, `getBody(Class)` and
`getHeader(name, Class)`.

Full description: [Scenario orchestration](../guides/building-adapters.md#scenario-orchestration).

## Composite processes

A composite process combines integration scenarios. One scenario is the **provider**: its inbound
connectors start the process. The other scenarios are **consumers**: the process calls them, and
their outbound connectors talk to the external systems. In the archetype's demo adapter, the
provider scenario has only an inbound connector and each consumer scenario only an outbound
connector. Each scenario has its own CDM, and the process maps between them.

Create a class that extends `CompositeProcessBase`, annotate it with `@CompositeProcess`, and
override `getOrchestrator()`; a composite process without its own orchestrator stops the startup.

| Field | Required | Meaning |
|---|---|---|
| `processId` | yes | Unique id of the process. |
| `provider` | yes | Class of the provider scenario. |
| `consumers` | yes | Classes of the consumer scenarios. |
| `pathToDocumentationResource` | no | Path to a Markdown file that documents the process. |

```java
@CompositeProcess(
        processId = "partner-onboarding",
        provider = OnboardPartner.class,
        consumers = {RegisterPartner.class, CreateContract.class})
public class PartnerOnboardingProcess extends CompositeProcessBase {

    @Override
    public Orchestrator<CompositeProcessOrchestrationInfo> getOrchestrator() {
        // toRegistrationCdm and toContractCdm are mapping methods of this class
        return ProcessOrchestrator.forOrchestrationDsl(dsl -> {
            dsl.callConsumer(RegisterPartner.class)
                    .withRequestPreparation(context -> toRegistrationCdm(context.<OnboardingCdm>getOriginalRequest()))
                    .withResponseHandling((response, context) ->
                            context.setProcessResponse(new OnboardingResultCdm((RegisteredPartnerCdm) response), Optional.empty()))
                    .callConsumer(CreateContract.class)
                    .withRequestPreparation(context -> toContractCdm(context.<OnboardingCdm>getOriginalRequest()))
                    .withNoResponseHandling();
        });
    }
}
```

- `callConsumer(ScenarioClass.class)` calls a consumer scenario. `withRequestPreparation(context ->
  request)` is optional and may be given once per call; without it, the call receives the original
  request, or the current element inside `split`.
- Every call ends with `withResponseHandling((latestResponse, context) -> ...)` or
  `withNoResponseHandling()`.
- Control flow: `ifCase`, `elseIfCase`, `elseCase`, `endCases`; `doWhile` ... `endDoWhile`;
  `forLoop(context -> iterations)` ... `endForLoop`; `split(context -> collection)` or
  `parallelSplit(context -> collection)` ... `endSplit`; `process(context -> ...)`.
- `ProcessOrchestrationContextPredicates` offers `hasHeader`, `headerEquals`,
  `originalRequestMatches` and `responseMatches`.
- The process returns the process response if one was set with `setProcessResponse(response,
  cloner)`, and otherwise the response of the latest call. Use one model for the process response
  and build it up step by step, especially in loops.

`CompositeProcessOrchestrationContext` offers `getOriginalRequest()`, `getLatestResponse()`,
`getProcessResponse()`, `setProcessResponse(response, cloner)`, `getResultForLatestStep()`,
`getOrchestrationSteps()`, `getResultOfFirstStepFromConsumer(Class)`,
`getResultOfLastStepFromConsumer(Class)` and `getHeader(name, Class)`.

Full description: [Composite processes](../guides/building-adapters.md#composite-processes).

## Error handling

Use the framework's exception types, so that handlers can tell the origin of an error:

- `SIPAdapterException` is the base class for exceptions of your adapter. Derive your own
  exceptions from it.
- `ModelValidationException` and `ModelTransformationException` extend it, for invalid models and
  failed transformations.
- `SIPFrameworkException` is thrown by the framework itself.

There are three levels of handlers. A connector's own handler takes priority over the others.

**Scenario or connector handler.** Write a class that implements `ConfigurationDefinition` and
adds one handler to the `RouteConfigurationDefinition`: `onException`, `onCompletion`,
`intercept`, `interceptFrom` or `interceptSendToEndpoint`. Attach it with
`@ConfigurationHandler(HandlerClass.class)` to an integration scenario, where it applies to every
connector of the scenario, or to a single connector.

```java
@Configuration
public class BadRequestHandler implements ConfigurationDefinition {

    @Override
    public OutputDefinition define(RouteConfigurationDefinition definition) {
        return definition
                .onException(SIPAdapterException.class, IllegalArgumentException.class)
                .process(exchange -> {
                    String message = exchange.getProperty(Exchange.EXCEPTION_CAUGHT, Exception.class).getMessage();
                    exchange.getMessage().setBody(message);
                    exchange.getMessage().setHeader(Exchange.HTTP_RESPONSE_CODE, 400);
                })
                .handled(true);
    }
}

@IntegrationScenario(scenarioId = CreatePartner.ID, requestModel = PartnerCdm.class, responseModel = PartnerCreatedCdm.class)
@ConfigurationHandler(BadRequestHandler.class)
public class CreatePartner extends IntegrationScenarioBase { /* ... */ }
```

**Connector exception handler.** A public method of a connector that returns
`ConnectorOnExceptionDefinition` and is annotated with `@ConnectorExceptionHandler(...)`, naming the
exception types it handles:

```java
@ConnectorExceptionHandler(IllegalArgumentException.class)
public ConnectorOnExceptionDefinition handleIllegalArgument() {
    return onException -> onException
            .process(exchange -> exchange.getMessage().setHeader(Exchange.HTTP_RESPONSE_CODE, 400))
            .handled(true);
}
```

**Global handler.** A Camel `RouteConfigurationBuilder`, as in any Camel application.

Full description:
[Configuration and exception handling](../guides/building-adapters.md#configuration-and-exception-handling)
and [Exception handling](../operations/core-features.md#exception-handling).

## Configuration

An adapter is configured in `src/main/resources/application.yaml`. The modules ship defaults for
their keys, so set only what you change.

Name the endpoint keys of your adapter after this convention, and refer to them in connectors with
Camel's `{{...}}` placeholders:

```yaml
endpoint:
  in:                    # endpoints that receive messages (inbound connectors)
    portal:              # name of the external system
      uri: 0.0.0.0
  out:                   # endpoints that send messages (outbound connectors)
    crm:
      partners:          # optional: one level per endpoint if a system has several
        uri: 0.0.0.0
```

```java
return StaticEndpointBuilders.http("{{endpoint.out.crm.partners.uri}}");
```

These keys belong to your adapter. Keys of the SIP Framework that adapters often set:

| Key | Default | Meaning |
|---|---|---|
| `camel.servlet.mapping.context-path` | `/adapter/*` | Path under which the REST endpoints are served |
| `sip.core.tracing.enabled` | `false` | Camel tracing with the SIP tracers |
| `sip.core.tracing.logging.connector` | `false` | Log a line when a message enters and leaves a connector |
| `sip.core.metrics.external-endpoint-health-check.enabled` | `true` | Scheduled health checks of the external endpoints |
| `sip.testkit.enabled` | `true` | Turns the Test Kit on or off |
| `sip.testkit.test-cases-path` | `test-case-definition.yml` | File with the Test Kit test cases |
| `sip.security.authentication.auth-providers` | empty | Authentication providers of `sip-security` |
| `sip.security.ssl.enabled` | `false` | SSL for the adapter's HTTP server |

Write the keys in kebab-case, as shown and as the [configuration reference](./configuration.md)
lists them.

To use a further Camel component, add its Spring Boot starter without a version; the parent POM
manages it:

```xml
<dependency>
    <groupId>org.apache.camel.springboot</groupId>
    <artifactId>camel-kafka-starter</artifactId>
</dependency>
```

Full description: [Configuration reference](./configuration.md) and
[Endpoint configuration](../guides/building-adapters.md#endpoint-configuration).

## Modules

| Module | Use |
|---|---|
| `sip-starter-parent` | Parent POM of every adapter. Manages the versions of SIP, Spring Boot and Camel dependencies and brings in `sip-integration-starter`. |
| `sip-integration-starter` | The dependencies every adapter needs, including `sip-core` and `sip-test-kit`. |
| `sip-core` | The adapter structure, actuator endpoints, health checks and tracing. |
| `sip-test-kit` | Tests an adapter with its external systems mocked. |
| `sip-security` | Optional. SSL and authentication (Basic Auth, X.509) for the adapter's HTTP endpoints. |
| `sip-soap-starter` | Optional. SOAP connectors on Apache CXF. |
| `sip-maven-plugin` | Build-time checks of the SIP conventions. |
| `sip-archetype` | Generates a new adapter project. |

At runtime, an adapter offers `/actuator/health` with the health of its external endpoints,
`/actuator/adapterroutes` to list, start, stop, suspend, resume and reset its routes, and
`/actuator/info` with the adapter and SIP Framework versions.

Full description: [Modules](./modules.md), [Core features](../operations/core-features.md) and
[SIP Security](../guides/security.md).

## Testing with the Test Kit

The Test Kit runs the whole adapter, sends a test request to an inbound connector, replaces the
external endpoint of every outbound connector with a mock, and compares what the mocks received,
and what the adapter answered, with your expectations. Test cases are YAML, not Java.

Set it up once:

1. A test class that extends `SIPBatchTest`. It runs every test case in the definition file as a
   separate test.

    ```java
    @DirtiesContext
    class PartnerAdapterTest extends SIPBatchTest {
    }
    ```

2. The `test` profile in `src/test/resources/application.yaml`, which replaces the main file in
   tests. Repeat there every key, such as an endpoint URI, that the adapter needs to start:

    ```yaml
    spring:
      profiles:
        active: test
    ```

3. The test cases in `src/test/resources/test-case-definition.yml`.

A test case has three sections. A `body` and every header value are not plain strings but objects
with the key `value` (a literal) or `eval` (a JavaScript expression), as described below:

```yaml
test-case-definitions:
  - TITLE: "Create a partner"
    WHEN-execute:                          # the request sent to an inbound connector
      connectorId: "create-partner-rest-in"
      with:
        body:
          value: '{"name": "Ada", "tenant": "t1"}'
        headers:
          tenant:
            value: "t1"
    WITH-mocks:                            # optional: responses of mocked outbound connectors
      - connectorId: "create-partner-crm-out"
        returning:
          body:
            value: "classpath:crm-partner-created.json"   # read from src/test/resources
    THEN-expect:                           # what is checked
      - connectorId: "create-partner-rest-in"
        having:
          body:
            value: '4711'                  # the adapter's response contains 4711
      - connectorId: "create-partner-crm-out"
        having:
          body:
            value: 'Ada'                   # the request the CRM received contains Ada
```

- `WHEN-execute` with `connectorId` passes the body straight to the inbound connector's first
  request extension, skipping the Camel consumer, so a JSON body is converted to the connector's
  `requestModel`. To go through the consumer instead, use `endpointId:
  "sip-connector_<connectorId>_externalEndpoint"` and give the payload in its raw format.
- An outbound connector without a `WITH-mocks` entry is mocked with the default behaviour: the mock
  returns the message it received. A JSON body in `returning` is converted to the connector's
  `responseModel`.
- In `THEN-expect`, an entry with the `connectorId` (or `endpointId`) used in `WHEN-execute` checks
  the adapter's response. `endpointId: "sip-connector_<inboundConnectorId>_requestOrchestration_processor"`
  does the same. An entry with the `connectorId` of a mocked **outbound** connector checks the
  request that connector sent. Each entry has either `connectorId` or `endpointId`, never both.
- A `value` or `eval` that starts with `classpath:` is read from that classpath file, for example
  `value: "classpath:partner.json"` or `eval: "classpath:scripts/partner.js"`. The older
  `resource-file:` prefix and plain-string bodies are no longer supported.

`eval` runs JavaScript (GraalJS, without access to Java classes). If both keys are given, `eval`
is used:

- In `WHEN-execute` and `WITH-mocks`, the result of the script becomes the body or header value,
  converted to a string. Return a string; build JSON with `JSON.stringify(...)`.
- In `THEN-expect`, the script is a validator instead of a pattern. The actual body or header value
  is bound to the variable `input` as a string. Return a boolean: `true` passes, `false` fails. A
  script that throws fails the check.

```yaml
    THEN-expect:
      - connectorId: "create-partner-crm-out"
        having:
          body:
            eval: 'JSON.parse(input).name === "Ada"'
          headers:
            tenant:
              eval: 'input.startsWith("t")'
```

Expected `value` bodies and header values are Java regular expressions, with these rules:

- The pattern only has to be **found** in the body (`Matcher.find()`), not match all of it. Anchor
  with `^` and `\z` where that matters.
- `.` also matches line breaks, and carriage returns are removed before the comparison.
- `[`, `]`, `{`, `}` and `$` are always literal, so JSON can be written as it is. Do not escape
  them. Character classes such as `[0-9]` and counts such as `\d{5}` are therefore not available;
  use `\d\d\d\d\d`.
- Escape the other metacharacters, such as `.`, `+`, `?`, `(` and `)`, with a backslash to match
  them literally.
- The body also passes if expected and actual body are equal as JSON or as XML. Give the complete
  JSON to compare it regardless of key order and formatting.
- Write patterns in single quotes in YAML; in double quotes every backslash must be doubled.

Run the tests with `mvn test`. The Test Kit prints a report per test case with the received and
expected values. It starts the adapter on its configured port, so stop a running adapter first.

Supported Camel components: REST, SOAP (CXF), File, FTP, FTPS, SFTP, JMS, Mail and Kafka. Their
special rules, such as the headers the Test Kit sets automatically, are in the full page.

Full description: [SIP Test Kit](../guides/testing.md).

## Recipe: build a new adapter

1. Generate the project with the archetype. Replace the values in angle brackets; set an option to
   `y` to include the feature:

    ```shell
    mvn archetype:generate -DinteractiveMode=false \
      -DarchetypeGroupId=one.x1f.sip.foundation -DarchetypeArtifactId=sip-archetype \
      -DarchetypeVersion=5.0.0 \
      -DgroupId=<group-id> -DartifactId=<artifact-id> -DprojectName=<ProjectName> -Dversion=1.0.0-SNAPSHOT \
      -DpackageSuffix=<suffix> -Dpackage=<group-id>.<suffix> \
      -DconnectorGroup1=<system-a> -DconnectorGroup2=<system-b> \
      -DuseLombok=y -DuseSoap=n -DuseSipSecurity=n -DcreateDemoAdapter=n \
      -DuseSipCloudFramework=n -DuseJibPlugin=n
    ```

2. For every operation, define the CDM in `scenarios/models` and an integration scenario in
   `scenarios/definitions`.
3. For every external system, create a connector group package under `connectorgroups`, with its
   own models in `models`.
4. For every system taking part in an operation, write a connector in the group's `connectors`
   package. Set `connectorId` explicitly, and name the endpoint URI with a `{{endpoint...}}` key.
5. Where a connector's models differ from the CDM, attach model mappers or processor methods, and
   order them if there is more than one.
6. If the scenario has several outbound connectors and a `responseModel`, or needs conditions,
   override `getOrchestrator()` in the scenario.
7. If an operation combines scenarios, add a composite process in `scenarios/processes`.
8. Add exception handlers where the caller needs a defined error response.
9. Add the endpoint keys to `src/main/resources/application.yaml` and to
   `src/test/resources/application.yaml`.
10. Write Test Kit test cases for every scenario and run `mvn test`.
11. Start the adapter with `mvn spring-boot:run` and check the `STRUCTURE` part of the startup
    info for every part.

The tutorial [Your first adapter](../getting-started/first-adapter.md) walks through these steps for
an adapter with one scenario and two connectors, with complete files.

## Recipe: work with an existing adapter

- **Start at `scenarios/definitions`.** Each class is one operation. Its annotation names the CDM,
  and its `getOrchestrator()`, if present, shows which connectors are called when.
- **Find the connectors of a scenario** by searching for its id constant, for example
  `CreatePartner.ID`, in `integrationScenario = ...`.
- **Read `src/test/resources/test-case-definition.yml`** for the expected behaviour of each
  scenario.
- **Read the startup log** for the parts and the extension order of every connector, and
  `/actuator/adapterroutes` for its routes.
- **Change the connector of the system that changed.** Change the CDM only when the contract between
  the systems changes, and then adapt every connector of that scenario.
- **Keep the style of the adapter.** An adapter may still use connector orchestrators instead of
  connector extensions. Do not mix both in one connector, and do not convert one into the other
  unless you are asked to.
- **Older adapters may use the `de.ikor.sip.foundation` packages** of SIP Framework 3.x. The
  [upgrade guide](../operations/upgrading.md) lists the renames to `one.x1f.sip.foundation`.
- **Adapters built for SIP Framework 4.x** need the changes of version 5.0 before they compile and
  their tests run: Java 21, Spring Boot 4 (moved health API, split test modules, `@MockitoBean`),
  Jackson 3 (`tools.jackson.*`, and `lombok.jacksonized.jacksonVersion += 3` in `lombok.config`),
  Spring Security 7 (`PathPatternRequestMatcher`; SIP's `matcher-patterns` include `/adapter`), the
  logback encoder `one.x1f.sip.foundation.core.logging.SIPPatternLayoutEncoder` in `logback-spring.xml`
  and `logback-test.xml`, no message translation, and the `value`/`eval` format of Test Kit test
  cases. The [upgrade guide](../operations/upgrading.md) lists them.

## Startup errors

The framework validates the adapter while it starts, and stops with a
`SIPFrameworkInitializationException` if something is wrong. The most common messages:

| Message starts with | Cause |
|---|---|
| `There is a non-unique ... ID` | Two parts of the same kind have the same id. |
| `Annotated ... is not inheriting ... parent class` | A class has a SIP annotation but does not extend the matching base class. |
| `Nothing is providing data to the integration scenario` | The scenario has no inbound connector and is not a consumer of a composite process. |
| `Nothing is consuming data from the integration scenario` | The scenario has no outbound connector and is not the provider of a composite process. |
| `There is no integration scenario with id` | A connector's `integrationScenario` matches no `scenarioId`, often because of a typo. |
| `Orchestrator assigned to scenario ... declares being unable to orchestrate` | The scenario has several consumers and a `responseModel`, but no orchestration of its own. |
| `Mapper ... is not compatible with assigned type` | A model mapper's types do not match the models of its connector and scenario. |
| `More than one connector extension is ordered as first` (or `last`) | `@ExecutionOrder(first = true)` or `last = true` is used twice in one connector. |
| `Using multiple REST endpoints in one Inbound connector is not allowed` | A REST inbound connector defines more than one operation. |

At runtime, `Data type mismatch in Connector` means that a body at the border of a scenario is not
the CDM: a model mapper is missing, attached to the wrong flow, or returns the wrong type.

Full description: [Diagnosing startup failures](../guides/internals.md#diagnosing-startup-failures).

## Rules and pitfalls

- Build every integration flow from scenarios, connectors and composite processes. Do not write
  Camel `RouteBuilder` classes for it, and do not annotate the entry class with
  `@SpringBootApplication` in addition to `@SIPIntegrationAdapter`.
- Do not import between connector groups. Shared types belong in the CDM.
- Give every connector an explicit `connectorId`, and keep every id in a constant.
- A connector's `requestModel` and `responseModel` are the models of its external system. Map them
  to and from the CDM in the connector.
- Order the extensions of a connector whenever it has more than one in a flow.
- In a scenario with a `responseModel`, every outbound connector must deliver an instance of that
  CDM, never `null`.
- Give every branch of an orchestration a call, so that no request leaves without calling a
  consumer.
- Use `@CleanupHeaders` when headers from one side would reach a system that rejects them.
- Put configuration values into `application.yaml` and refer to them with `{{...}}`. Repeat the
  keys the adapter needs in the test configuration.
- In Test Kit test cases, write every `body` and header as an object with `value` or `eval`, and
  refer to files with `classpath:`. In expected `value` patterns, do not escape `[`, `]`, `{`, `}`
  or `$`, and anchor short patterns.
- Use the Spring Boot 4 and Jackson 3 names, not those of Spring Boot 3: for example
  `@MockitoBean` instead of `@MockBean`, `RestTestClient` instead of `TestRestTemplate`,
  `JsonMapperBuilderCustomizer` instead of `Jackson2ObjectMapperBuilderCustomizer`, and
  `spring.jackson.json.read.*` instead of `spring.jackson.read.*`.
- In `sip.security.authentication.matcher-patterns` and the global
  `sip.security.authentication.ignored-endpoints`, include the Camel servlet path: write
  `/adapter/partners/**`, not `/partners/**`. Spring Security 7 matches these patterns against the
  path after `server.servlet.context-path`, and `**` is allowed only at the end of a pattern. The
  `ignored-endpoints` and `included-endpoints` of a single auth provider are still Ant patterns
  matched against the request URI.
- Name only classes, annotations, methods and configuration keys that exist in the framework. When
  in doubt, read the linked page or the source, instead of guessing from other frameworks.
