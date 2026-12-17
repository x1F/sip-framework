# Building adapters

[TOC]

## Introduction

Every SIP adapter is built from the same few parts: connectors, connector groups, integration
scenarios and composite processes. You declare these parts as annotated Java classes, and the SIP
Framework builds the adapter's Camel routes from them at startup. Because the adapter is declared
rather than wired by hand, SIP calls this the *declarative structure*. It is the way to build a SIP
adapter, and the rest of the documentation describes adapters in its terms.

The structure follows best practices from many integration projects, so that adapters built by
different teams look alike and are easier to maintain. You write the parts that are specific to
your systems, such as endpoints, mappings and orchestration, and the framework provides the rest.

### Finding your way around this page

The page first explains the concepts and the project layout, and then has one section per building
block, in the order you usually build them. Jump to the section for your task:

| Task | Section |
|---|---|
| Understand the parts of an adapter and how a request flows through it | [Concepts](#concepts) |
| Find where a class belongs in the project | [Project structure](#project-structure) |
| Define an integration scenario and the order its connectors are called in | [Integration scenarios](#integration-scenarios) |
| Group the connectors of one external system | [Connector groups](#connector-groups) |
| Receive data from a system or send data to it | [Connectors](#connectors) |
| Map models, read parameters or add processing steps inside a connector | [Connector orchestration](#connector-orchestration) |
| Combine several integration scenarios into one flow | [Composite processes](#composite-processes) |
| Handle exceptions for a scenario or a connector | [Configuration and exception handling](#configuration-and-exception-handling) |
| Name endpoint properties, add Camel components, build a Docker image | [Development tips](#development-tips) |

## Concepts

The following diagram shows the parts of an adapter and how they relate. Each part is described
below.

```plantuml
@startuml
left to right direction
rectangle "System A" as SA
rectangle "System B" as SB
rectangle "SIP adapter" as adapter {
  rectangle "Connector group A" as GA {
    rectangle "Inbound\nconnector" as IC
  }
  rectangle "Integration scenario\n(defines the CDM)" as IS
  rectangle "Connector group B" as GB {
    rectangle "Outbound\nconnector" as OC
  }
}
SA --> IC : model of A
IC --> IS : CDM
IS --> OC : CDM
OC --> SB : model of B
@enduml
```

A composite process, not shown, combines several such integration scenarios into one flow.

### Common domain model (CDM)

The common domain model (CDM) is the shared data model of an integration scenario. Every connector
that takes part in the scenario understands it. Standard integration patterns call the same idea a
*canonical data model*.

- Each integration scenario specifies the CDM it uses.
- Each connector acts as an interpreter: it translates between the CDM and the model of the
  external system it connects to.

Because systems only meet in the CDM, a change to one system's model stays inside that system's
connector.

### Integration scenario

An integration scenario links connectors into one flow. It usually stands for one concrete
operation between the integration sides, such as "create a partner". An adapter contains one or
more integration scenarios that belong to its scope.

### Connector group

A connector group groups the connectors that belong to the same external system.

### Connector

A connector holds one **external** endpoint and represents one integration side. Its job is the
processing and translation to and from the CDM.

- A connector is either **inbound** (it receives data) or **outbound** (it sends data).
- For inbound connectors, REST and SOAP are available as ready-made variants.
- A connector usually talks to one external system. Let it talk to several systems only if they
  form a dependent unit; otherwise, give each system its own connector.

### Composite process

A composite process combines several integration scenarios into one flow. You use it to:

- reuse integration scenarios,
- map between the CDMs of different scenarios, and
- define the order of execution, with conditions and loops.

### Orchestration

Orchestration is the custom behaviour you add at the predefined points of an adapter. The SIP
Framework builds the adapter from its own constructs, such as mapping and control flow, plus the
orchestration you supply. There are three points of orchestration:

| Point | What you control | How you write it |
|---|---|---|
| Connector | The request flow and the optional response flow of the connector | Connector processors, see [Connector orchestration](#connector-orchestration) |
| Integration scenario | The order in which connectors are called, control flow and response aggregation | The SIP orchestration DSL and Java, see [Scenario orchestration](#scenario-orchestration) |
| Composite process | The order of integration scenarios, control flow and mappings | The SIP orchestration DSL and Java, see [Composite processes](#composite-processes) |

### Request flow

The next diagram shows how one request travels through an adapter with one inbound and one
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

The inbound connector translates the request of System A into the CDM of the integration scenario,
and the outbound connector translates it into the model of System B. On the way back, each
connector translates the response in the same way.

## Project structure

The integration logic of an adapter is divided into packages. Each package has one job.

**Common**

The common package holds the CDM shared by the systems of the adapter and common utility
functions.

**Models**

The models package contains only simple Java objects that represent the domain the connectors
operate in. It contains no integration logic.

- This common model is the contract between the connectors of the adapter. It ensures that they can
  communicate with each other.
- Every connector adapts the data model of its system to or from this common model, depending on
  the direction of the data flow.

**Connector groups**

Each connector group contains the connectors that communicate with one external system. All classes
in a connector group relate only to that integration side.

- The local domain objects of a connector group follow the API of the external system.
- To send a message from system A to system B, the adapter maps it from the model of system A to
  the shared domain object, and from there to the model of system B. Responses travel the same way
  back.
- As a result, a change to one connector does not necessarily require a change to another. This
  matters most when the changed connector is reused across several adapters.
- The model packages of a connector group are optional, because two systems sometimes use the same
  data model.

Each connector group has the following packages:

- `config` - configuration classes
- `connectors` - the inbound and outbound connectors
- `transformers` - classes that adapt the connector model to the CDM
- `models` - (optional) the data model of the system
- `processors` - Camel processors
- `validators` - Camel validators

### Adding new connector groups

An adapter created with the SIP archetype has two connector groups. If you integrate more than two
systems, add a connector group for each further system.

The project structure usually looks like this:

```text
fancy-sip-adapter
├───src/main/java/<package-path>
│   ├───config
│   ├───connectorgroups
│   │   ├───connectorGroup1
│   │   │   ├───config
│   │   │   ├───connectors
│   │   │   ├───models
│   │   │   ├───processors
│   │   │   ├───transformers
│   │   │   └───validators
│   │   └───connectorGroup2
│   │       ├───config
│   │       ├───connectors
│   │       ├───models
│   │       ├───processors
│   │       ├───transformers
│   │       └───validators
│   ├───scenarios
│   │   ├───definitions
│   │   ├───models
│   │   └───processes
│   └───SIPApplication.java
└───pom.xml
```

To add a connector group, copy an existing connector group package, which already has the
structure, or create the packages by hand. Either way, keep the new package inside the
`connectorgroups` package, next to the existing ones.

## Integration scenarios

### Defining an integration scenario

To define an integration scenario:

1. Create a class that extends `IntegrationScenarioBase`.
2. Annotate it with `@IntegrationScenario` and fill in its fields:

| Field | Required | Meaning |
|---|---|---|
| `scenarioId` | yes | Unique id of the scenario. Connectors refer to it to join the scenario. |
| `requestModel` | yes | The CDM through which the integration sides communicate. |
| `responseModel` | no | The response model that the outbound side of the flow is expected to return. |
| `pathToDocumentationResource` | no | Path to the scenario's documentation file. By default, the framework looks for _document/structure/integration-scenarios/{scenarioId}.md_. |

```java
@IntegrationScenario(
        scenarioId = DemoScenario.ID,
        requestModel = DemoCDMRequest.class,
        responseModel = DemoCDMResponse.class)
public class DemoScenario extends IntegrationScenarioBase {
    public static final String ID = "Demo scenario";
}
```

### Scenario orchestration

A scenario orchestration defines the order in which the scenario's connectors are called. You
write it by overriding `getOrchestrator()` and returning an orchestrator built with the DSL of
`ScenarioOrchestrator`.

#### A simple flow

In the following example, `DemoScenario` has the scenario id "Demo scenario" and the request and
response models `DemoCDMRequest` and `DemoCDMResponse`.

- `ScenarioOrchestrator.forOrchestrationDslWithResponse` creates an orchestrator for a flow with a
  response.
- `forInboundConnectors(DemoConnector.class)` starts the flow with requests from the inbound
  connector `DemoConnector`.
- `callOutboundConnector(DemoOutboundConnector.class)` then calls the outbound connector.
- `andNoResponseHandling()` states that the response of that call needs no further handling.

```java
@IntegrationScenario(
        scenarioId = DemoScenario.ID,
        requestModel = DemoCDMRequest.class,
        responseModel = DemoCDMResponse.class)
public class DemoScenario extends IntegrationScenarioBase {

    public static final String ID = "Demo scenario";

    @Override
    public Orchestrator<ScenarioOrchestrationInfo> getOrchestrator() {
        return ScenarioOrchestrator.forOrchestrationDslWithResponse(DemoCDMResponse.class,
                dsl -> dsl.forInboundConnectors(DemoConnector.class)
                        .callOutboundConnector(DemoOutboundConnector.class)
                        .andNoResponseHandling());
    }
}
```

The example is deliberately simple. With only two connectors taking part, you would not normally
need an orchestration at all; it is there to show the structure of the DSL.

#### Conditions, request preparation and response handling

The next example has four participants: `DemoConnector`, `FirstDemoOutboundConnector`,
`SecondDemoOutboundConnector` and `ThirdDemoOutboundConnector`. A condition at the start checks the
size of the item list.

If the list has more than 10 items:

- `FirstDemoOutboundConnector` is called, and its response is not handled.
- `SecondDemoOutboundConnector` is called next, also without response handling.

Otherwise:

- `withRequestPreparation()` changes the request before the third outbound connector is called.
  Although it is written after `callOutboundConnector()`, it runs before the request is sent. In the
  example, if the date in the original `DemoCDMRequest` lies in the past, the estimated delivery
  date is set to two days from now.
- `andHandleResponse()` changes the response before it is returned to the original caller. In the
  example, it takes the response of the latest step and sets its message to "demo".

These hooks let you change the request and the response wherever the flow needs it. The
orchestration can also contain loops, as described in [Loops](#loops).

```java
@IntegrationScenario(
        scenarioId = DemoScenario.ID,
        requestModel = DemoCDMRequest.class,
        responseModel = DemoCDMResponse.class)
public class DemoScenario extends IntegrationScenarioBase {

    public static final String ID = "Demo scenario";

    @Override
    public Orchestrator<ScenarioOrchestrationInfo> getOrchestrator() {
        return ScenarioOrchestrator.forOrchestrationDslWithResponse(DemoCDMResponse.class,
                dsl -> dsl.forInboundConnectors(DemoConnector.class)
                        .ifCase(context -> context.getOriginalRequest(DemoCDMRequest.class).getItems().size() > 10)
                        .callOutboundConnector(FirstDemoOutboundConnector.class)
                        .andNoResponseHandling()
                        .callOutboundConnector(SecondDemoOutboundConnector.class)
                        .andNoResponseHandling()
                        .elseCase()
                        .callOutboundConnector(ThirdDemoOutboundConnector.class)
                        .withRequestPreparation(scenarioOrchestrationContext -> {
                            DemoCDMRequest demoCDMRequest = scenarioOrchestrationContext.getOriginalRequest(DemoCDMRequest.class);
                            if (demoCDMRequest.getDate().isBefore(Instant.now())) {
                                demoCDMRequest.setEstimatedDelivery(Instant.now().plus(Period.ofDays(2)));
                            }
                            return demoCDMRequest;
                        })
                        .andHandleResponse((demoCDMResponse, scenarioOrchestrationContext) -> {
                            scenarioOrchestrationContext.getResponseForLatestStep().ifPresent(demoCDMResponseOrchestrationStepResponse -> {
                                demoCDMResponseOrchestrationStepResponse.result().setMessage("demo");
                            });
                        })
                        .endCases());
    }
}
```

## Connector groups

To define a connector group:

1. Create a class that extends `ConnectorGroupBase`.
2. Annotate it with `@ConnectorGroup` and fill in its fields:

| Field | Required | Meaning |
|---|---|---|
| `groupId` | yes | Unique id of the connector group. |
| `pathToDocumentationResource` | no | Path to the group's documentation file. By default, the framework looks for _document/structure/connector-groups/{groupId}.md_. |

Defining a connector group class is optional. If a connector refers to a connector group that has no
class, the framework creates the group automatically with the id given in the connector.

```java
@ConnectorGroup(groupId = DemoConnectorGroup.ID)
public class DemoConnectorGroup extends ConnectorGroupBase {
    public static final String ID = "SIP1";
}
```

## Connectors

### Inbound connectors

Inbound connectors are the entry points of an adapter. To define one:

1. Create a class that extends `GenericInboundConnectorBase`, or one of the dedicated variants for
   REST and SOAP, and override the methods it needs.
2. Annotate it with `@InboundConnector` and fill in its fields:

| Field | Required | Meaning |
|---|---|---|
| `connectorId` | no | Unique id of the connector. Generated if missing. |
| `connectorGroup` | yes | Id of the connector group the connector belongs to. |
| `integrationScenario` | yes | Id of the integration scenario the connector provides data to. |
| `requestModel` | yes | The model the connector expects to receive at its endpoint. |
| `responseModel` | no | The model the connector returns to the caller. |
| `domains` | no | The domains the connector is part of. |
| `pathToDocumentationResource` | no | Path to the connector's documentation file. By default, the framework looks for _document/structure/connectors/{connectorId}.md_. |

#### Defining the endpoint

Override `defineInitiatingEndpoint()` to define the endpoint the connector receives data from. It
returns an `EndpointConsumerBuilder`.

The usual way to build one is the `StaticEndpointBuilders` class of Apache Camel, which covers a
long list of integration technologies. The options and dependencies of each technology are listed in
Camel's [component reference documentation](https://camel.apache.org/components/).

```java
@InboundConnector(
        connectorId = "appendStaticMessageProvider",
        connectorGroup = DemoConnectorGroup.ID,
        integrationScenario = DemoScenario.ID,
        requestModel = InboundConnectorRequest.class,
        responseModel = InboundConnectorResponse.class)
public class DemoConnector extends GenericInboundConnectorBase {

    @Override
    protected EndpointConsumerBuilder defineInitiatingEndpoint() {
        return StaticEndpointBuilders.file("/folder/to/watch");
    }

}
```

#### REST connector

For REST services, which are needed often, there is a dedicated base class for inbound connectors,
`RestInboundConnectorBase`.

- **Defining the service:** override `configureRest(RestDefinition)`. Its only parameter is the
  handle to Camel's [REST DSL](https://camel.apache.org/manual/rest-dsl.html).
- **Reading path and query parameters:** use the `ConnectorProcessor` extensions described in
  [Connector orchestration](#connector-orchestration). To make the intent clearer, use the alias
  annotations `@ParameterMapping` instead of `@RequestProcessor`, and `@QueryParameter` and
  `@PathParameter` instead of `@HeaderParameter`.
- **OpenAPI and Swagger UI:** SIP automatically exposes the OpenAPI specification of REST endpoints
  defined this way, and publishes a Swagger UI to test them.

```java
@InboundConnector(
        connectorGroup = DemoConnectorGroup.ID,
        integrationScenario = RestDSLScenario.ID,
        requestModel = User.class,
        responseModel = UserCreationResult.class)
public class RestConnectorTestBase extends RestInboundConnectorBase {

    @Override
    protected void configureRest(RestDefinition definition) {
        definition
                .post("/user/{userid}")
                .type(User.class)
                .outType(UserCreationResult.class)
                .consumes("application/json");
    }

    @ParameterMapping
    public void attachParameters(User user, @PathParameter("userid") String userId, @QueryParameter("overwriteIfExists") boolean allowOverwrite) {
        user.setId(userId);
    }

}
```

### Outbound connectors

Outbound connectors define the communication with external systems. To define one:

1. Create a class that extends `GenericOutboundConnectorBase` and override the methods it needs.
2. Annotate it with `@OutboundConnector`. Its fields are the same as those of
   [`@InboundConnector`](#inbound-connectors).
3. Override `defineOutgoingEndpoint()` to define the endpoint that calls the external system. It
   returns an `EndpointProducerBuilder`, which you usually build with `StaticEndpointBuilders`.

If the endpoint URI contains placeholders, the endpoint is automatically turned into a dynamic
endpoint (`toD`). Two placeholder formats are recognised:

- `${placeholder}` takes the value from the exchange.
- `{{placeholder}}` takes the value from the configuration.

Everything else works as for inbound connectors, described in
[Inbound connectors](#inbound-connectors).

### Header cleanup

Some external systems fail on headers they receive but do not understand. For example, Camel's REST
endpoint sets many headers with metadata about the incoming request, and these would cause an
error in an outbound connector that talks to IBM MQ.

Put the `@CleanupHeaders` annotation on an inbound or outbound connector to remove, temporarily,
every header that the annotation does not explicitly keep. Where the headers are removed depends on
the connector:

- **Inbound connector:** the headers are removed before the message passes from the connector to
  the integration scenario, and re-added to the response that comes back from the scenario. They
  are usable inside that connector only, and invisible to every other connector and orchestration
  in the flow.
- **Outbound connector:** the headers are removed just before the external endpoint is called, and
  re-added when its response arrives. They stay available for the whole flow inside the adapter
  and are only hidden from the external endpoint.

A removed header is only re-added if no header with the same name has been set in the meantime.
Existing headers are therefore never overwritten when the framework restores the removed ones.

The `keep` attribute of `@CleanupHeaders` takes any number of regular expressions. Headers whose
names match one of them are not removed. A pattern must match the whole header name, and the match
ignores case.

```java

@InboundConnector(
        connectorGroup = "rest-clients",
        integrationScenario = "api-bridge",
        requestModel = String.class)
@CleanupHeaders(keep = "^(?!api-secret$).*$")  // keeps any header except api-secret
public class CleanupRestInboundConnector extends RestInboundConnectorBase {
    
    @Override
    protected void configureRest(final RestDefinition definition) {
        definition
                .get("/api")             
                .param()
                    .name("api-secret")
                    .type(RestParamType.header)
                    .dataType("string")
                .endParam();
    }
    
}

@OutboundConnector(
        connectorGroup = "mq-backend",
        integrationScenario = "api-bridge",
        requestModel = String.class)
@CleanupHeaders(keep = { "token", "^mq-.+$" })  // removes any header except "token" and anything starting with "mq-"
public class CleanupMqOutboundConnector extends GenericOutboundConnectorBase {
    
    @Override
    protected EndpointProducerBuilder defineOutgoingEndpoint() {
        return StaticEndpointBuilders.jms("...");        
    }
    
}

```

## Connector orchestration

Connector orchestration defines processing steps that run within the scope of one connector.
Typical tasks are:

- mapping between data models, such as from the system-specific model to the CDM,
- copying data from the message headers into the model, such as query or path parameters, and
- verifying information that came with a request, such as authorization tokens.

### Attaching connector extensions

You can attach extensions to inbound and outbound connectors in several ways. Internally, every
extension is a `ConnectorExtension`, but you rarely have to implement that interface yourself.
Choose one of two variants:

- **Standard extensions** are attached with `@RequestExtension` or `@ResponseExtension`. They give
  you a Camel DSL handle to add steps to the request or response flow.
- **Processor extensions** are attached with `@RequestProcessor` or `@ResponseProcessor`. They add
  a processor to the request or response flow that runs on every individual call. Internally, they
  implement `ConnectorExtension` as well.

If a connector has several extensions, their order often matters. How to set it is described in
[Ordering connector extensions](#ordering-connector-extensions).

The following subsections show each way of attaching an extension.

#### Using model mappers

A `ModelMapper` transforms data from a source model to a target model, typically from a
system-specific model to the CDM of an integration scenario.

- Attach a mapper by annotating the connector class with `@UseRequestModelMapper` or
  `@UseResponseModelMapper`.
- Every `ModelMapper` is also a `ConnectorProcessor`, so you can
  [order it](#ordering-connector-extensions) together with the other extensions of the connector.

```java
public class SysUserMapper implements ModelMapper<SystemUser, User> {

    @Override
    public User mapToTargetModel(SystemUser sourceUser) {
        var user = new User();
        // do the mapping
        return user;
    }

}

@InboundConnector(
        connectorGroup = DemoConnectorGroup.ID,
        integrationScenario = UserScenario.ID,
        requestModel = SystemUser.class)
@UseRequestModelMapper(SysUserMapper.class)
public class SysUserInboundConnector extends GenericInboundConnectorBase {

    @Override
    protected EndpointConsumerBuilder defineInitiatingEndpoint() {
        return StaticEndpointBuilders.jms("queue:newuser");
    }

}
```

#### Attaching extensions via methods inside a connector class

Annotate any public method of a connector class with `@RequestExtension` or `@ResponseExtension`,
and the SIP Framework attaches it to the request or response flow of that connector.

The method returns `void` and takes the `RouteDefinition` DSL handle as its only parameter. Use the
handle in the method body to add the steps you need.

```java
@RequestExtension
public void writeToLogsExtension(RouteDefinition routeDef) {
  routeDef.log("New exchange received: ${exchangeId}");
}
```

#### Attaching processors via methods inside a connector class

Annotate any public method of a connector class with `@RequestProcessor` or `@ResponseProcessor`,
and the SIP Framework attaches it to the request or response flow of that connector. Three method
signatures are supported:

1. **No parameters, returns a `ConnectorProcessor`.** At startup, the SIP Framework calls the
   method once and attaches the processor it returns.
2. **Returns `void`, any number of parameters.** SIP wraps the method into a `ConnectorProcessor`
   and fills in its parameters:
    - A parameter of type `Message` or `Exchange` receives that instance.
    - A parameter annotated with `@HeaderParameter(String)` receives the content of the named
      header, in the declared type.
    - Any other parameter receives the current message body, in the declared type. Add `@Nullable`
      (`jakarta.annotation.Nullable`) if `null` is a legal value.
3. **Returns any other type, any number of parameters.** This works like variant 2, and the
   returned object becomes the new message body. The method is then a simple model mapper.

For variants 2 and 3, type conversions go through Camel's
[type converter API](https://camel.apache.org/manual/type-converter.html).

```java
@InboundConnector(
        connectorGroup = DemoConnectorGroup.ID,
        integrationScenario = UserScenario.ID,
        requestModel = UserRequest.class,
        responseModel = User.class)
public class UserRequestInboundConnector extends RestInboundConnectorBase {

    @Override
    protected void configureRest(RestDefinition definition) {
        definition
                .get("/user/{userid}")
                .outType(User.class);
    }

    // Variant 1
    @RequestProcessor
    public ConnectorProcessor authorizeRequest() {
        return TokenValidator.INSTANCE;
    }

    // Variant 2
    @ResponseProcessor
    public void obfuscateVipUserData(User retrievedUser) {
        if (retrievedUser.isVip()) {
            VipObfuscator.INSTANCE.obfuscatePersonalData(retrievedUser);
        }
    }

    // Variant 3
    @RequestProcessor
    public UserRequest mapPathIdToUserRequest(@HeaderParameter("userid") String id) {
      return UserRequest.builder().id(id).build();
    }

}
```

Instead of `@RequestProcessor` and `@HeaderParameter` for parameter mapping, as above, you can also
use `@ParameterMapping`, `@PathParameter` and `@QueryParameter`, as described in
[REST connector](#rest-connector).

#### Attaching an extension bean to a connector

You can attach a bean that implements `ConnectorExtension` to a connector by naming the connector's
id or class in `@RequestExtension` or `@ResponseExtension`. Use this when the connector cannot or
should not be changed.

```java
@Component
@ResponseExtension(ClosedSourceOutboundConnector.class)
class MessageSigner implements ConnectorExtension {

    @Override
    public void accept(final RouteDefinition routeDefinition) {
      routeDefinition.transform(simple("signed: ${body}"));
    }

}
```

#### Attaching a processor bean to a connector

You can attach a bean that implements `ConnectorProcessor` to a connector by naming the connector's
id or class in `@RequestProcessor` or `@ResponseProcessor`. Use this when the connector cannot or
should not be changed.

```java
@Component
@RequestProcessor(ClosedSourceInboundConnector.class)
class MessagePeek implements ConnectorProcessor {

    @Override
    public void process(final Exchange exchange) throws Exception {
        String body = exchange.getMessage().getBody(String.class);
        // do something useful
    }

}
```

### Ordering connector extensions

You set the order of connector extensions with dedicated annotations. They work together with every
annotation that attaches an extension: `@RequestExtension`, `@ResponseExtension`,
`@RequestProcessor`, `@ResponseProcessor`, `@ParameterMapping`, `@UseRequestModelMapper` and
`@UseResponseModelMapper`.

- **Absolute ordering** numbers the extensions.
- **Relative ordering** places extensions before or after each other.
- **Both combined:** the absolute orderings are applied first, then the relative ones.
- **No ordering annotation:** the position of the extension is non-deterministic.

#### Absolute ordering

The `@ExecutionOrder` annotation gives an extension an absolute position. It has three variants:

1. **An order number**, such as `@ExecutionOrder(2)`. Extensions run from the lowest to the highest
   number. The numbers need not be continuous. Extensions with the same number run in a
   non-deterministic order.
2. **`@ExecutionOrder(first = true)`.** The extension always runs before all others. Use it at most
   once per connector.
3. **`@ExecutionOrder(last = true)`.** The extension always runs after all others. Use it at most
   once per connector.

```java
@InboundConnector(
        connectorGroup = DemoConnectorGroup.ID,
        integrationScenario = DemoScenario.ID,
        requestModel = String.class)
@UseRequestModelMapper(StringToCdmMapper.class)
@ExecutionOrder(last = true)
public class StringManipulatingInboundProcessor extends GenericInboundConnectorBase {

    @Override
    protected EndpointConsumerBuilder defineInitiatingEndpoint() {
        return StaticEndpointBuilders.file("/folder/to/watch");
    }

    @RequestProcessor
    @ExecutionOrder(first = true)    
    public ConnectorProcessor authorizeRequest() { /* ... */ }

    @RequestProcessor
    @ExecutionOrder(2)
    public String fileToUpper(String fileContent) { return fileContent.toUpperCase(); }

    @RequestProcessor
    @ExecutionOrder(1)
    public void verifyReadable(File file) { if (!file.canRead()) throw new IllegalArgumentException();  }

}
```

In this example, _authorizeRequest_ runs first, followed by _verifyReadable_, _fileToUpper_ and
finally the attached `StringToCdmMapper`.

#### Relative ordering

The `@ExecuteBefore` and `@ExecuteAfter` annotations order extensions relative to each other. They
take either the class or the name of the extension to order against. For a method-based extension,
the name is the method name.

Here is the previous example, rewritten with relative ordering:

```java
@InboundConnector(
        connectorGroup = DemoConnectorGroup.ID,
        integrationScenario = DemoScenario.ID,
        requestModel = String.class)
@UseRequestModelMapper(StringToCdmMapper.class)
public class StringManipulatingInboundProcessor extends GenericInboundConnectorBase {

    @Override
    protected EndpointConsumerBuilder defineInitiatingEndpoint() {
        return StaticEndpointBuilders.file("/folder/to/watch");
    }

    @RequestProcessor
    @ExecuteBefore(extensionName = "verifyReadable")
    public ConnectorProcessor authorizeRequest() { /* ... */ }

    @RequestProcessor
    @ExecuteBefore(StringToCdmMapper.class)
    public String fileToUpper(String fileContent) { return fileContent.toUpperCase(); }

    @RequestProcessor
    @ExecuteBefore(extensionName = "fileToUpper")
    public void verifyReadable(File file) { if (!file.canRead()) throw new IllegalArgumentException();  }

}
```

### Deprecated: orchestration via defineTransformationOrchestrator()

> **WARNING**
>
> This variant of connector orchestration is deprecated since 3.4.0 and marked for removal: it will
> be removed in a future major release. Use [connector extensions](#attaching-connector-extensions)
> instead. It cannot be combined with them: a connector uses either one or the other.

Override `defineTransformationOrchestrator()` in the connector class to return a custom
`Orchestrator` for the connector. Typically, the method returns a `ConnectorOrchestrator` that
provides request and response transformers through Camel's `RouteDefinition` DSL.

```java
@OutboundConnector(
        connectorGroup = DemoConnectorGroup.ID,
        integrationScenario = StringScenario.ID,
        requestModel = String.class,
        responseModel = String.class)
public class StringAppendingOutboundConnector extends GenericOutboundConnectorBase {

    @Override
    protected EndpointProducerBuilder defineOutgoingEndpoint() {
        return StaticEndpointBuilders.https("example.com/rest/endpoint");
    }

    @Override
    protected Orchestrator<ConnectorOrchestrationInfo> defineTransformationOrchestrator() {
        return ConnectorOrchestrator.forConnector(this)
                .setRequestRouteTransformer(this::defineRequestRoute)
                .setResponseRouteTransformer(this::defineResponseRoute);
    }

    protected void defineRequestRoute(final RouteDefinition definition) {
        definition.setBody(exchange -> exchange.getIn().getBody() + "-REQUEST");
    }

    protected void defineResponseRoute(final RouteDefinition definition) {
        definition.setBody(exchange -> exchange.getIn().getBody() + "-RESPONSE");
    }

}
```

## Composite processes

### Defining a composite process

To define a composite process:

1. Create a class that extends `CompositeProcessBase`.
2. Annotate it with `@CompositeProcess` and fill in its fields:

| Field | Required | Meaning |
|---|---|---|
| `processId` | yes | Unique id of the process in the adapter. |
| `provider` | yes | The integration scenario that provides the data to the process. |
| `consumers` | yes | The integration scenarios that consume data from the process. |
| `pathToDocumentationResource` | no | Path to the process's documentation file. By default, the framework looks for _document/structure/processes/{processId}.md_. |

### Process orchestration

Override `getOrchestrator()` and build the orchestration with `ProcessOrchestrator.forOrchestrationDsl`.
For each consumer you call, you can define how its request and its response are handled.

**Request preparation** (`withRequestPreparation`) is optional.

- It receives the orchestration context, which holds the requests and responses of all previous
  steps and the current process response.
- It must return a value, which is forwarded to the consumer.

**Response handling** is required for every consumer, because it marks the end of that consumer's
step. Use one of:

- `withResponseHandling` to apply your own logic to the consumer's response, or
- `withNoResponseHandling` to skip response handling explicitly.

**The process response** is the final result of the orchestration, and it is always what the
process returns when the orchestration completes, whatever its structure. A common model for it is
recommended: it simplifies aggregating the responses, especially in loops.

```java
@CompositeProcess(processId = "demo-process", consumers = {DemoScenarioConsumer1.class, DemoScenarioConsumer2.class},
        provider = DemoScenario.class)
public class DemoProcess extends CompositeProcessBase {
    public static final String ID = "demo-process";

    @Override
    public Orchestrator<CompositeProcessOrchestrationInfo> getOrchestrator() {
        return ProcessOrchestrator.forOrchestrationDsl(
                dsl -> {
                    dsl.callConsumer(DemoScenarioConsumer1.class)
                            .withRequestPreparation(
                                    context -> {
                                        ResponseModel response = context.<ResponseModel>getLatestResponse()
                                                .orElseThrow(() -> new SIPAdapterException("Invalid response"));
                                        return ResponseModel2.builder()
                                                .field1(response.getValue1())
                                                .field2(response.getValue2())
                                                .build();
                                    })
                            .withResponseHandling(
                                    (latestResponse, context) -> {
                                        log.debug(String.valueOf(latestResponse));
                                    })
                            .callConsumer(DemoScenarioConsumer2.class)
                            .withNoResponseHandling();
                });
    }
}
```

Process orchestrations can also contain conditions and loops.

### Conditionals

- `ifCase` opens a conditional. It takes a predicate that is evaluated to a boolean from the given
  context. One or more consumer calls can follow it.
- `elseIfCase` may follow the statements of `ifCase`. It also takes a predicate.
- `elseCase` takes no parameter. It runs if none of the previous conditions of `ifCase` or
  `elseIfCase` are met.
- `endCases` closes the conditional and returns to the previous scope.

```java
public class DemoProcess extends CompositeProcessBase {

    @Override
    public Orchestrator<CompositeProcessOrchestrationInfo> getOrchestrator() {
        return ProcessOrchestrator.forOrchestrationDsl(
                dsl -> { dsl
                        .ifCase(hasHeader("headerName"))
                        .callConsumer(DemoScenarioConsumer1.class)
                        .withNoResponseHandling()
                        .elseIfCase(context -> context.getLatestResponse(ResponseModel.class).get().isOk())
                        .callConsumer(DemoScenarioConsumer2.class)
                        .withNoResponseHandling()
                        .elseCase()
                        .callConsumer(DemoScenarioConsumer3.class)
                        .withNoResponseHandling()
                        .endCases();
                });
    }

}
```

### Loops

- `doWhile` opens a loop that is equivalent to `while` in the DSL. It repeats as long as its
  predicate is true; the same predicates as in `ifCase` can be used. `endDoWhile` closes the loop
  and returns to the previous scope.
- `forLoop` opens a loop that is equivalent to `for` in the DSL. Its predicate is evaluated to an
  integer: the number of iterations. `endForLoop` closes the loop and returns to the previous scope.
- `split` opens a loop over the objects of a collection, and `parallelSplit` does the same but
  processes the objects in parallel. Its predicate is evaluated to a collection of objects, and the
  consumers process each object individually. `endSplit` closes the loop and returns to the previous
  scope.

```java
public class DemoProcess extends CompositeProcessBase {

    @Override
    public Orchestrator<CompositeProcessOrchestrationInfo> getOrchestrator() {
        return ProcessOrchestrator.forOrchestrationDsl(
                dsl -> { dsl
                        .doWhile(hasHeader("headerName"))
                        .callConsumer(DemoScenarioConsumer1.class)
                        .withNoResponseHandling()
                        .endDoWhile()
                        .forLoop(context -> context.getLatestResponse(ResponseModel.class).get().getIterationNumber())
                        .callConsumer(DemoScenarioConsumer2.class)
                        .withNoResponseHandling()
                        .endForLoop()
                        .split(context -> context.getLatestResponse(ResponseModel.class).get().getIdList())
                        .callConsumer(DemoScenarioConsumer3.class)
                        .withNoResponseHandling()
                        .endSplit();
                });
    }

}
```

## Configuration and exception handling

### Scenario and connector level handlers

You can configure handlers for a whole integration scenario or for a single connector. This builds
on the handlers of Apache Camel, but in a more structured way. It takes two steps.

**Step 1: write the handler.** Create a configuration class that implements
`ConfigurationDefinition`. Its method receives a `RouteConfigurationDefinition`, to which you add a
handler: `onException`, `onCompletion`, `intercept`, `interceptFrom` or `interceptSendToEndpoint`.
Define one handler per class, as the return type of the method suggests.

```java
@Configuration
public class SIPAdapterExceptionHandler implements ConfigurationDefinition {

    @Override
    public OutputDefinition define(RouteConfigurationDefinition routeConfigurationDefinition) {
        return routeConfigurationDefinition
                .onException(SIPAdapterException.class, IllegalArgumentException.class)
                .process(exchange -> {
                    String message = exchange
                            .getProperty(Exchange.EXCEPTION_CAUGHT, Exception.class)
                            .getMessage();
                    exchange.getMessage().setBody(message);
                    exchange.getMessage().setHeader(Exchange.HTTP_RESPONSE_CODE, 400);
                })
                .handled(true);
    }
}
```

**Step 2: attach the handler.** Annotate the integration scenario or the connector with
`@ConfigurationHandler`, and pass the handler classes as its parameters.

On an integration scenario, the handler applies to every connector of the scenario:

```java
@IntegrationScenario(
        scenarioId = "scenarioId",
        requestModel = String.class,
        responseModel = String.class)
@ConfigurationHandler(SIPAdapterExceptionHandler.class)
public class DemoScenario extends IntegrationScenarioBase {}
```

On a connector, inbound or outbound, the handler applies to that connector only:

```java
@InboundConnector(
        connectorGroup = "group1",
        integrationScenario = "scenarioId",
        requestModel = String.class,
        responseModel = String.class)
@ConfigurationHandler(SIPAdapterExceptionHandler.class)
public class DemoConnector extends GenericInboundConnectorBase {...}
```

Global handlers can still be created with Camel's standard `RouteConfigurationBuilder`.

### Connector level exception handlers

A connector can also have its own exception handler:

- Create a public method in the connector that returns `ConnectorOnExceptionDefinition`, a hook
  into Apache Camel's `OnExceptionDefinition`.
- Annotate the method with `@ConnectorExceptionHandler` and declare the exception types it handles.
- Define several such methods to handle different exceptions in different ways.

```java
@ConnectorExceptionHandler(RuntimeException.class)
public ConnectorOnExceptionDefinition define() {
    return onException ->
            onException
                    .process(doProcessing())
                    .handled(true);
}
```

These exception handlers take priority over all others: if a scenario or connector level handler
handles the same exception type, the connector's own handler wins.

## Development tips

### Endpoint configuration

Use property placeholders for endpoint URIs, so that the routes are configurable. Name the
properties after the following convention:

```yaml
endpoint:
  <in/out>:
    <external-system>:
      <endpoint>: # optional - if more endpoints on single external-system are involved in integration
        uri: 0.0.0.0
```

- `<in/out>` is `in` for consumers, which receive messages through `from`, and `out` for
  producers, which send messages through `to`.
- `<external-system>` is the name of the system or client the adapter communicates with.
- `<endpoint>` is needed only if the adapter uses several endpoints of the same external system, to
  tell them apart.

For example:

```yaml
endpoint:
  in:
    my-assurance-co:
      uri: 0.0.0.0
  out:
    their-assurance-co:
      uri: 0.0.0.0
```

In a connector, refer to these properties with Camel's placeholder syntax. The example above looks
like this in the connectors:

```java
// inbound connector
protected EndpointConsumerBuilder defineInitiatingEndpoint() {
    return StaticEndpointBuilders.ftp("{{endpoint.in.my-assurance-co.uri}}");
}
// outbound connector
protected EndpointProducerBuilder defineOutgoingEndpoint() {
    return StaticEndpointBuilders.http("{{endpoint.out.their-assurance-co.uri}}");
}
```

If every adapter follows this convention, you can see at a glance which systems an adapter talks to
and which technologies it uses. It also makes the routes more descriptive and the adapters easier
to maintain.

### Adding additional Camel starters

The dependency management of the SIP archetype makes it easy to add further
[Apache Camel components](https://camel.apache.org/components/latest/) to an adapter: add the
component's Spring Boot starter without a version number. The version is managed by the parent
Maven module of the adapter.

For instance, to add the ArangoDB Camel component, add this dependency:

```xml
<dependency>
    <groupId>org.apache.camel.springboot</groupId>
    <artifactId>camel-arangodb-starter</artifactId>
</dependency>
```

The same holds for Spring Boot starters: their versions are managed in the parent Maven module as
well, so you can add them without a version number. The complete dependency management of Spring
Boot applies to adapters too.

### Building a Docker image

To package an adapter as a Docker image, with or without pushing it to a registry, see
[Docker images](./docker.md).
