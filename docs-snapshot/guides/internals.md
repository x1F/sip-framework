# Framework internals

[TOC]

## Introduction

This page describes what the SIP Framework does behind the annotations: how an adapter starts, how
its Camel routes are assembled from the declared classes, which registries keep track of them, and
where data is transformed between models. You do not need any of it to build an adapter, which
[Building adapters](./building-adapters.md) describes. It helps when you:

- debug unexpected behaviour and need to know which route a message is in,
- write an extension that works with the framework's infrastructure,
- diagnose a failed startup, or
- reason about the performance of an adapter.

The classes named on this page live in `sip-core`. Most of them are marked *for internal use only*
in their Javadoc. They are not a public API: their names and behaviour can change between releases
without notice, so read them to understand an adapter, but do not build adapter code on them.

## Startup sequence

The following diagram shows what happens between the start of the Spring Boot application and the
moment the adapter is ready.

```plantuml
@startuml
hide footbox
participant "Spring Boot" as SB
participant "DeclarationsRegistry" as DR
participant "AdapterBuilder" as AB
participant "Apache Camel" as CAMEL
participant "RoutesRegistry" as RR
SB -> SB : apply SIP auto-configurations,\ncreate a bean per annotated class
SB -> DR : create with all declared elements
DR -> DR : drop disabled elements,\nadd missing connector groups,\nvalidate the structure
SB -> AB : create (a Camel RouteBuilder)
CAMEL -> AB : configure()
AB -> AB : build the routes of every\nintegration scenario, then of\nevery composite process
CAMEL -> CAMEL : create processors,\nwrap each one in a ProcessorProxy
CAMEL -> RR : CamelContextStartedEvent
RR -> RR : record the endpoints of every route
SB -> SB : ApplicationReadyEvent:\nlog the structure, set up\nendpoint health checks
@enduml
```

Step by step:

1. **Auto-configuration.** `sip-core` registers its Spring Boot auto-configurations. One of them,
   `SIPCoreAutoConfiguration`, adds the framework defaults from `sip-core-default-config.yaml`.
   Others switch on the declarative structure, the processor proxies, tracing and the actuator
   endpoints.
2. **Discovery.** `@IntegrationScenario`, `@InboundConnector`, `@OutboundConnector`,
   `@ConnectorGroup` and `@CompositeProcess` are themselves annotated with Spring's `@Component`.
   Spring therefore creates a bean for every annotated class it finds in the component scan of the
   adapter. There is no separate SIP scanning step.
3. **Registration and validation.** The `DeclarationsRegistry` receives all these beans. It drops
   the elements annotated with `@Disabled`, creates a `DefaultConnectorGroup` for every connector
   group that a connector refers to but no class defines, and then validates the structure (see
   [Diagnosing startup failures](#diagnosing-startup-failures)).
4. **Route building.** `AdapterBuilder` is a Camel `RouteBuilder`. When Camel calls its
   `configure()` method, it builds the routes of every integration scenario together with their
   connectors, and then the routes of every composite process. How it does that is described in
   [How routes are assembled](#how-routes-are-assembled).
5. **Proxies.** While Camel creates the processors of these routes, `AddProxyInterceptStrategy`
   wraps every processor in a `ProcessorProxy` and registers it in the `ProcessorProxyRegistry`
   under the processor's id.
6. **Endpoint mapping.** When the Camel context has started, the `RoutesRegistry` receives a
   `CamelContextStartedEvent` and records which endpoints each route uses.
7. **Ready.** On Spring Boot's `ApplicationReadyEvent`, `HealthMonitorSetup` sets up the health
   indicators of the external endpoints. After all other listeners, `AdapterStartupInfoLogger` logs
   the [adapter startup info](../operations/core-features.md#adapter-startup-info): the adapter and
   build details and the declared elements.

The log of step 7 is the quickest check that the framework found every part you declared. For the
adapter of [Your first adapter](../getting-started/first-adapter.md) its structure part reads:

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

A class that is missing from this tree was not picked up as a bean. Usually, it lies outside the
packages that Spring scans.

## How routes are assembled

`AdapterBuilder` turns every connector into a small chain of Camel routes, each with a fixed role.
The routes are connected through Camel `direct` endpoints. The `RoutesRegistry` generates every
route id from the connector id and the role:

```text
sip-connector_<connectorId>_<role>
```

### Routes of an inbound connector

| Route role | What the route does |
|---|---|
| `externalEndpoint` | Starts at the endpoint from `defineInitiatingEndpoint()`, or at the REST service from `configureRest(RestDefinition)`. Runs the optional request unmarshalling, hands the message to `requestOrchestration`, and runs the optional response marshalling on the way back. |
| `requestOrchestration` | Runs the request extensions of the connector, such as model mappers and processors, then hands the message to `scenarioHandoff`. |
| `scenarioHandoff` | Removes headers if the connector has `@CleanupHeaders`, checks that the body is the request model of the integration scenario, and passes it to the scenario. On the way back, it checks the scenario's response model, restores the headers and hands the response to `responseOrchestration`. |
| `responseOrchestration` | Runs the response extensions of the connector. |

### Routes of an outbound connector

| Route role | What the route does |
|---|---|
| `scenarioTakeover` | Takes the message over from the integration scenario, checks that the body is the request model of the scenario, and hands it to `requestOrchestration`. |
| `requestOrchestration` | Runs the request extensions of the connector, then hands the message to `externalEndpoint`. |
| `externalEndpoint` | Removes headers if the connector has `@CleanupHeaders`, runs the optional request marshalling, calls the endpoint from `defineOutgoingEndpoint()`, runs the optional response unmarshalling, restores the headers and hands the response to `responseOrchestration`. |
| `responseOrchestration` | Runs the response extensions of the connector and, if the scenario has a response model, checks that the body is of that type. |

The step that calls the external system in the `externalEndpoint` route gets the id
`sip-connector_<connectorId>_externalEndpoint_processor`. The [Test Kit](./testing.md) uses this id
to mock the external system. If the endpoint URI contains placeholders, this step is a dynamic
`toD` instead of a `to`.

### Connector extensions

Every connector extension gets a route of its own, named after the connector and the extension:

```text
<connectorId>-extension-request-<extensionName>
<connectorId>-extension-response-<extensionName>
```

The `requestOrchestration` and `responseOrchestration` routes call these extension routes one
after the other, in the order described in
[Ordering connector extensions](./building-adapters.md#ordering-connector-extensions). The order
is computed at startup and logged for each connector, as a line that starts with
`Order of request-extensions for connector` or `Order of response-extensions for connector`.

### Integration scenarios and composite processes

An integration scenario connects the `scenarioHandoff` routes of its inbound connectors with the
`scenarioTakeover` routes of its outbound connectors. Which connector is called when is decided by
the scenario's orchestrator:

- If the scenario overrides `getOrchestrator()`, its orchestration DSL decides.
- If it does not, the framework picks the first of two default orchestrators that fits the
  scenario. The first one fits a scenario with exactly one consumer, such as one outbound
  connector, and passes that consumer's response back unchanged. The second one fits a scenario
  without a response model and passes the request to every consumer.

Either way, the ids of the scenario's orchestration routes start with `sip-scenario_<scenarioId>`.

A composite process works the same way one level up. Its orchestrator connects the handoff
endpoints of the provider scenario with the takeover endpoints of the consumer scenarios.

### Example

The adapter of [Your first adapter](../getting-started/first-adapter.md) has one REST inbound
connector, one outbound connector with one request processor, and no orchestration of its own.
When it stops, Camel lists the ten routes the framework built for it:

```text
sip-connector_say-hello-in_externalEndpoint (rest://post:/hello)
sip-scenario_say-hello_SayHelloInConnector (direct://sip-scenario-handoff-say-hello-in)
archive-greeting-out-extension-request-toGreeting (direct://archive-greeting-out-extension-request-toGreeting)
sip-connector_archive-greeting-out_responseOrchestration (direct://sip-connector_archive-greeting-out_responseOrchestration)
sip-connector_archive-greeting-out_requestOrchestration (direct://sip-connector_archive-greeting-out_requestOrchestration)
sip-connector_archive-greeting-out_externalEndpoint (direct://sip-connector_archive-greeting-out_externalEndpoint)
sip-connector_archive-greeting-out_scenarioTakeover (direct://sip-scenario-takeover-archive-greeting-out)
sip-connector_say-hello-in_responseOrchestration (direct://sip-connector_say-hello-in_responseOrchestration)
sip-connector_say-hello-in_requestOrchestration (direct://sip-connector_say-hello-in_requestOrchestration)
sip-connector_say-hello-in_scenarioHandoff (direct://sip-connector_say-hello-in_scenarioHandoff)
```

The same routes, with their processors, are available at runtime through the actuator endpoint
`/actuator/adapterroutes`, described in
[Adapter lifecycle manipulation in runtime](../operations/core-features.md#adapter-lifecycle-manipulation-in-runtime).

## Registries

Several registries in `sip-core` hold the information that links the declared elements to the
Camel routes. They are filled at startup and read by the rest of the framework, the Test Kit and
the actuator endpoints.

| Registry | What it holds | Who reads it |
|---|---|---|
| `DeclarationsRegistry` | Every connector, connector group, integration scenario and composite process of the adapter, with lookups by id. Implements `DeclarationsRegistryApi`. | `AdapterBuilder`, the `RoutesRegistry`, the Test Kit, the startup log |
| `RoutesRegistry` | The id and role of every route built for a connector, and, once Camel has started, the endpoints each route uses. | The Test Kit, to resolve a `connectorId` to an `endpointId`; tracing; `/actuator/adapterroutes` |
| `ConnectorRegistry` | For every route of a connector, the processing steps it contains: entry and exit, marshalling and unmarshalling, the calls to the extension routes, scenario handoff and takeover, with their order. | Tracing, for the connector log lines of `sip.core.tracing.logging.connector` |
| `ProcessorProxyRegistry` | The `ProcessorProxy` of every processor, by processor id. | The Test Kit, to mock external endpoints; the `RoutesRegistry` |

The registries are built in a fixed order: the `DeclarationsRegistry` when the beans are created,
the route ids in the `RoutesRegistry` and the `ConnectorRegistry` while `AdapterBuilder` builds the
routes, the proxies while Camel creates the processors, and the endpoint mapping of the
`RoutesRegistry` when the Camel context has started. Code that reads a registry earlier than that
sees it incomplete.

## Model transformation

A message changes its model several times on its way through an adapter. In the middle, inside
the integration scenario, it is always in the scenario's common domain model (CDM). The following
diagram shows where the changes happen, for one inbound and one outbound connector.

```plantuml
@startuml
left to right direction
rectangle "Inbound connector" as IN {
  rectangle "unmarshalling\n(optional)" as U1
  rectangle "request extensions,\ne.g. ModelMapper" as M1
}
rectangle "Integration scenario\n(CDM check)" as IS
rectangle "Outbound connector" as OUT {
  rectangle "request extensions,\ne.g. ModelMapper" as M2
  rectangle "marshalling\n(optional)" as MA2
}
U1 --> M1 : connector\nrequest model
M1 --> IS : CDM
IS --> M2 : CDM
M2 --> MA2 : connector\nrequest model
@enduml
```

The response takes the same way back, through the response extensions and the optional response
marshalling and unmarshalling.

### Checking the CDM

At the borders of the integration scenario, a `CDMValidator` checks that the body is an instance of
the scenario's CDM:

- in the `scenarioHandoff` route of each inbound connector, for the request and for the response,
- in the `scenarioTakeover` route of each outbound connector, for the request, and
- in the `responseOrchestration` route of each outbound connector, for the response.

The check is a plain type check. If it fails, the exchange fails with a `SIPFrameworkException`
whose message starts with `Data type mismatch in Connector` and names the connector, the actual
type and the type the scenario expects. Such an error almost always means that a model mapper is
missing or attached to the wrong flow.

### Model mappers

A `ModelMapper` attached with `@UseRequestModelMapper` or `@UseResponseModelMapper` becomes a
connector extension. The framework derives its source and target types from the annotations:

| Mapper | Inbound connector | Outbound connector |
|---|---|---|
| Request mapper | connector `requestModel` to scenario `requestModel` | scenario `requestModel` to connector `requestModel` |
| Response mapper | scenario `responseModel` to connector `responseModel` | connector `responseModel` to scenario `responseModel` |

At startup, the framework checks that the mapper's own types are compatible with these types, and
fails if they are not. At runtime, it calls the mapper's `mapToTargetModel` method through Camel's
`transform()`.

Method-based processors convert their parameters with Camel's
[type converter API](https://camel.apache.org/manual/type-converter.html), as described in
[Building adapters](./building-adapters.md#attaching-processors-via-methods-inside-a-connector-class).

### Marshalling and unmarshalling

Generic connectors offer protected hooks for converting between the wire format of the external
system and the connector's model. They run in the connector's `externalEndpoint` route:

- `GenericInboundConnectorBase`: `defineRequestUnmarshalling()` and `defineResponseMarshalling()`
- `GenericOutboundConnectorBase`: `defineRequestMarshalling()` and `defineResponseUnmarshalling()`

Each hook returns an empty `Optional` by default, so nothing is converted unless you override it.
`RestInboundConnectorBase` does not extend `GenericInboundConnectorBase` and has no such hooks;
for REST connectors, Camel's REST binding converts the body.

## Diagnosing startup failures

The framework validates the declared structure while the beans are created and while the routes are
built. A problem stops the startup with a `SIPFrameworkInitializationException`. The most common
messages, and what they mean:

| Message starts with | Cause |
|---|---|
| `There is a non-unique ... ID` | Two elements of the same kind, such as two connectors, have the same id. |
| `Annotated ... is not inheriting ... parent class` | A class has a SIP annotation but does not extend the matching base class, such as `IntegrationScenarioBase` for `@IntegrationScenario`. |
| `Nothing is providing data to the integration scenario` | The scenario has no inbound connector and is not a consumer of a composite process. |
| `Nothing is consuming data from the integration scenario` | The scenario has no outbound connector and is not a provider of a composite process. |
| `There is no integration scenario with id` | A connector's `integrationScenario` does not match any `scenarioId`, often because of a typo. |
| `Orchestrator assigned to scenario ... declares being unable to orchestrate` | The scenario has no orchestration of its own, and neither default orchestrator fits it: it has several consumers and a response model. Define a [scenario orchestration](./building-adapters.md#scenario-orchestration). |
| `Mapper ... is not compatible with assigned type` | A model mapper's source or target type does not match the models of the connector and scenario it is attached to. |
| `More than one connector extension is ordered as first` (or `last`) | `@ExecutionOrder(first = true)` or `@ExecutionOrder(last = true)` is used more than once in one connector. |

When the error is not in this list, the exception message and the class named in it are usually
enough to find the element. The structure log of the
[startup sequence](#startup-sequence) appears only after a successful start, so its absence is
itself a sign that the validation failed.

## Performance characteristics

The structure adds a few, predictable costs to an adapter:

- **In-memory hops.** The routes of a connector, its extensions and the scenario are connected
  through Camel `direct` endpoints. These are synchronous calls in the same thread, with no queue or
  broker in between. A message therefore passes through several routes, but each hop is a method
  call, not a network call.
- **Route count.** A generic or REST connector has four routes, plus one route per connector
  extension. The
  number of routes grows linearly with the number of connectors and extensions, and so does the
  time spent building them at startup. Route building happens once, at startup only.
- **Processor proxies.** Every processor runs inside a `ProcessorProxy`. Before each call, the proxy
  takes a copy of the exchange, so that its extensions, such as the Test Kit's reporting, can
  compare the message before and after the step. For very large messages and many processing steps,
  this copy is the cost to keep an eye on.
- **CDM checks.** The checks at the scenario borders are type checks and cost next to nothing.

Everything else, such as the calls to external systems and the work of your own extensions, runs
as it would in a plain Camel application.
