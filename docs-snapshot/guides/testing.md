# SIP Test Kit

[TOC]

## Description

SIP Test Kit is a testing system designed to work with SIP integration adapters. 
It's main purpose is to test how an adapter works internally, by mocking all external communication. 
It executes a test workflow that is defined in a specific file format, 
providing a possibility to create tests without code change. 
This file format is referred to as <i><b>TestCaseDefinition</i></b>. 
The flow itself and thus the TestCaseDefinition file is split into three phases (sections)

- when-execute - The test is executed by triggering one of adapter's endpoints
- with-mocks - External calls which are to be replaced with defined mock behaviour
- then-expect - The test outcome that should be compared with a defined expected outcome

## Features

### External endpoint mocking

This feature is active whenever a test is executed via Test Kit.
It will provide default behavior (forwarding the request without processing it) and mock all external endpoints.
Adding specific behavior for each endpoint can be done in test case definition in 'with-mocks' section.

### Validation

Validation is one of key properties to any testing system. SIP Test Kit supports validation for batch testing.
Validation is configured trough `then-expect` section of test case definition, by setting expected properties of endpoint
we want to validate. It could be the entering endpoint of the adapter, for example we want to validate HTTP response of the
adapter, or it could be any external system (mocked) endpoint, where we can validate the input that mocked endpoint has received;
this way we could validate, for instance, if a properly transformed file reached the outgoing FTP endpoint.  
Validation is performed on two levels, _*body*_ - where the data is validated and _*headers*_ - where metadata is validated. Body 
validation is performed as plain text comparison, XML comparison and JSON comparison. Binary payload is not yet supported.
Headers comparison is comparing textual key value maps. Both body and header validation support regex pattern as expected value
(see [Regex validation](#regex-validation)) and JavaScript validators
(see [JavaScript in test case definitions](#javascript-in-test-case-definitions)).
Given that all SIP mocks are internal, meaning that the actual endpoint is replaced with the mock, any URI options defined 
on the mock will not apply and behavior produced by them is not possible to verify. 


### Reports

Each test case will be executed as its own unit test, so for each a test report will be generated
and printed in console.
First section of report shows the response. It will display the validated body and headers, as well as expected ones.
The following `endpoints` section is for mocked endpoint reports, with similar data as in the first section.

### Endpoint reports

Reports for all mocked endpoints will be provided, both with default (set by Test Kit) and user defined behavior.
For each test report in the `endpoints` section there will be an overview of request that each received.

## How to use

Test kit is enabled by default when the adapter is generated from SIP archetype.

A test class needs to be created inside test package of the adapter, which extends SIPBatchTest. 
Running this class would execute the test, but also it will be executed in the testing step during build time.

_Note:_ It is recommended to add `@DirtiesContext` to ensure a clean application context.

```java
@DirtiesContext
public class TFWTest extends SIPBatchTest { }
```

Configuring Spring profile is needed. Make sure that the following configuration property inside your test resources
is defined. The `src/test/resources/application.yaml` that the SIP archetype generates already contains it:
```yaml
spring:
  profiles:
    active: test
```

The next step is to provide the TestCaseDefinition file in yaml format in the `test/resources` package
(detailed description in next section):
```yaml
test-case-definitions:
- TITLE: "Title of individual test"
  WHEN-execute:
    connectorId: "id of the inbound connector that receives the test request"
    with:
      body:
        value: "Content that will be sent as request body to the inbound connector (plain text, JSON String)"
      headers:
        header-key:
          value: "Value of the header"
        another-header-key:
          value: "Another value"
  WITH-mocks:
  - connectorId: "id of an outbound connector whose external endpoint is mocked"
    returning:
      body:
        value: "Response message that the external system is expected to return"
      headers:
        header-key:
          value: "Value of the header"
  THEN-expect:
  - connectorId: "id of the mocked outbound connector"
    having:
      body:
        value: "Regex expression (java) which will be compared to the request the outbound connector sent"
      headers:
        header-key:
          value: "Regex expression (java) which will be compared to the value of this header key"
```

The body and every header are objects, not plain strings. Each has the key `value` or the key `eval`:

- `value` holds the content as it is: the payload or header value in `WHEN-execute` and `WITH-mocks`, and the
  expected content in `THEN-expect`.
- `eval` holds a JavaScript script instead. Test Kit runs the script and uses its result, or, in `THEN-expect`,
  uses the script to check the actual message. See [JavaScript in test case definitions](#javascript-in-test-case-definitions).

If both keys are set, `eval` is used and `value` is ignored.

The adapter's own response can be checked as well; see [THEN-expect](#then-expect).

Given that body can vary in length, it can be set as a reference to a file where the content resides. For example:
```yaml
  WHEN-execute:
    connectorId: "id of the inbound connector"
    with:
      body:
        value: "classpath:payloads/filename.ext"
```
This approach is possible in all three phases of test: WHEN-execute, WITH-mocks and THEN-expect, for the body
and for header values, and for `value` as well as `eval`. The path after `classpath:` is resolved on the classpath,
so put the files under `src/test/resources`.

The default file for placing your test case definitions is `test-case-definition.yml` in `src/test/resources`.
The SIP archetype does not create this file, so add it yourself. When using default file, you can avoid any
additional setting.

If filename or location needs to be customized, location of the TestCaseDefinition file can be provided to the Test Kit 
by setting the following property inside adapter configuration:
`sip.testkit.test-cases-path: myTests.yml`

Each test case definition will execute as a separate unit test with its own name and report displayed.

![alt-text](../img/ConsoleReport.png)

To disable SIP Test Kit, use the following configuration:
```yaml
sip:
  testkit:
    enabled: false
```

## Defining a Test Case

The TestCaseDefinition file starts with `test-case-definitions` property, which consists of a list of test cases.
An entry in any of the three sections names the connector it refers to with `connectorId`, which is the
`connectorId` of its `@InboundConnector` or `@OutboundConnector` annotation. `endpointId` is needed only to send
the test request through the inbound connector's Camel consumer component, as described below.

The following diagram shows how Test Kit runs one test case through the three phases for an
adapter with one inbound and one outbound connector.

```plantuml
@startuml
hide footbox
participant "Test Kit" as TK
participant "Inbound connector" as IC
participant "Integration scenario" as IS
participant "Outbound connector" as OC
participant "Mocked external\nendpoint" as M
== when-execute ==
TK -> IC : test request
IC -> IS : request
IS -> OC : request
== with-mocks ==
OC -> M : request to the external system
M --> OC : mocked response
OC --> IS : response
IS --> IC : response
IC --> TK : adapter response
== then-expect ==
TK -> TK : compare the adapter response and the\nrequests the mocks received with the expectations
@enduml
```

### WHEN-execute

In this section the request that Test Kit sends to the adapter is defined.

`connectorId` names the inbound connector that receives the test request. Test Kit skips the connector's Camel
consumer component, so no real REST call, file or message is needed: the payload is passed directly to the first
processor of the inbound connector's request flow. In most cases the payload is therefore a JSON String matching the
connector's `requestModel` (see [Payloads and connector models](#payloads-and-connector-models)).
In `with` part you define content of the request you wish to send, meaning body and headers are added here.

```yaml
    WHEN-execute:
      connectorId: "say-hello-in"
      with:
        body:
          value: "body of request"
```

To send the payload through the connector's Camel consumer component instead, for example to test how REST or File
headers are handled, use `endpointId` with the id of the inbound connector's endpoint route. The framework generates
it from the connector id as `sip-connector_<connectorId>_externalEndpoint`. In that case the payload must be in the
raw format the Camel component expects.

### WITH-mocks

This section contains a list of outbound connectors for which we wish to have a specific mocked response.
`connectorId` names the outbound connector whose external endpoint is mocked.
`returning` should have body and headers, that we expect as the response from real call of external endpoint.
Every external endpoint without an entry here is mocked with the default behaviour.

```yaml
    WITH-mocks:
      - connectorId: "hello-service-out"
        returning:
          body:
            value: "response message from service"
```

### THEN-expect

Validation of the requests which the external systems received from the adapter is defined by setting `connectorId`
to the id of the mocked outbound connector and defining the expected body or headers.

Validation of the adapter's response is defined by an entry that names the inbound connector of the `WHEN-execute`
entry with the same `connectorId`. Alternatively, the entry can use the `endpointId` the `WHEN-execute` entry
refers to. When `WHEN-execute` uses `connectorId`, this id is
`sip-connector_<connectorId>_requestOrchestration_processor`, built from the inbound connector's id. When it uses
`endpointId`, repeat that value.

Body and header validation is possible by either defining regex (Java) expression or matching exact String content
in `value`. How the expressions are applied, with examples, is described in [Regex validation](#regex-validation).
For checks that a regex cannot express, use a JavaScript validator in `eval` instead (see
[JavaScript as a validator](#javascript-as-a-validator)).

```yaml
    THEN-expect:
      - connectorId: "say-hello-in"                     # the adapter's response
        having:
          body:
            value: "response .* from service"
      - connectorId: "hello-service-out"                # the mocked outbound connector
        having:
          body:
            value: "body of request now looks better"
          headers:
            Authorization:
              value: "Basic .*"
```

Each entry names its connector or endpoint with either `connectorId` or `endpointId`, never with both. Test Kit
rejects a test case definition in which an entry has both or neither.

### Regex validation

Test Kit reads `having.body.value` and the `value` of every header under `having.headers` as a Java regular
expression. It applies the expression in a particular way, and some of the rules differ from Java regex as you may
know it from elsewhere. A body or header that uses `eval` instead is checked by its script alone, and none of the
rules below apply to it (see [JavaScript as a validator](#javascript-as-a-validator)).

**How the body is compared.** Test Kit compares the expected body with the actual one in three ways at once: as JSON,
as XML and as a regex. The body passes if any one of these comparisons succeeds. JSON and XML comparison only take
part when both sides can be parsed as JSON or XML. A regex pattern normally is not valid JSON or XML, so it is checked
by the regex comparison alone. To check a complete JSON body regardless of key order and formatting, give the whole
expected JSON instead of a pattern, and it is compared structurally. Headers are always compared as regex, and every
header listed under `headers` must be present on the message.

**How the regex is applied.**

- **A pattern only has to be found, not match the whole body.** The body passes if the pattern occurs anywhere in it.
  Test Kit uses Java's `Matcher.find()`, not `matches()`. `value: "partner"` therefore passes for every body that
  contains `partner`. Use `^` to anchor at the start of the body and `\z` to anchor at the end.
- **`.` also matches line breaks.** The pattern is compiled with the `DOTALL` flag, so `.*` reaches across lines of
  a multi-line body.
- **Carriage returns are removed** from both the pattern and the body before comparison, so Windows and Unix line
  endings compare equal. Nothing else is normalised: spaces, indentation and line feeds in the body stay as they are.
- **`[`, `]`, `{`, `}` and `$` are always literal.** Test Kit escapes these five characters itself before compiling the
  pattern, so that JSON can be written as it is. As a consequence:
    - `["string"]` and `{"id":1}` match that exact text. Do not escape these characters yourself: `\[` never matches,
      and `\{` makes the pattern invalid.
    - Character classes like `[0-9]`, counted repetition like `\d{5}`, `\p{...}` and `$` as an end anchor are not
      available. Use `\d`, `\w`, `\s`, `+`, `*`, `?`, groups and alternatives like `(partner|customer)` instead. For a
      fixed count, repeat the token (`\d\d\d\d\d`). For the end of the body, use `\z`.
- **All other regex metacharacters behave as usual.** To match one of them literally, escape it with a backslash:
  `.` `+` `*` `?` `(` `)` `|` `^` and `\`.

**Example: check a single field.**

```yaml
        having:
          body:
            value: '"status":"ACCEPTED"'
```

The expression is in single quotes. YAML leaves backslashes in single-quoted strings alone, but it treats them as
escape characters in double-quoted strings. In double quotes, `"\d"` is a YAML error and must be written as `"\\d"`.

**Example: escape special characters.**

```yaml
        having:
          body:
            value: '"version":"1\.2\.0".*"amount":"\d+\.\d\d $"'
          headers:
            Content-Type:
              value: 'application/json(;\s*charset=UTF-8)?'
            Authorization:
              value: 'Basic .+'
```

`1\.2\.0` matches exactly `1.2.0`. An unescaped `1.2.0` would also accept `1x2y0`. The `$` needs no backslash, since
Test Kit already treats it as a literal. The `?` after the group makes the charset part of the header optional.

**Example: check several fields of a JSON request.**

```yaml
    THEN-expect:
      - endpointId: sip-connector_ContractOutConnector_externalEndpoint_processor
        having:
          body:
            value: >-
              (?x)
              .*"contractNumber":"12345677"
              .*"policyNumber":"01"
              .*"type":"partner"
              .*"data":["string"]
              .*
```

The endpoint id here is the one Test Kit derives for the outbound connector `ContractOutConnector`, so the entry is
equivalent to `connectorId: "ContractOutConnector"`. The pattern works as follows:

- **`>-`** is a YAML folded block scalar. YAML joins its lines with single spaces, and the `-` drops the final line
  break. Test Kit therefore receives the pattern as a single line:
  `(?x) .*"contractNumber":"12345677" .*"policyNumber":"01" .*"type":"partner" .*"data":["string"] .*`.
- **`(?x)`** switches on Java's comments mode, in which whitespace inside the pattern is ignored and `#` starts a
  comment. This makes folding safe, because the spaces YAML inserted between the lines are not part of the match.
  Without `(?x)`, the pattern would require a space before each `.*"policyNumber"` and would not match a compact JSON
  body.
- **The `.*` between the fields** allows any content between them, so the fields do not have to be adjacent. They do
  have to appear **in the order written**: this pattern does not match a body in which `policyNumber` comes before
  `contractNumber`. Take the order from the actual body, as shown in the test report.
- **The leading and trailing `.*`** are optional. Because the pattern only has to be found somewhere in the body,
  `.*` at the very start or end adds nothing, but it does no harm either.
- **`["string"]`** matches the literal JSON array, because Test Kit escapes `[` and `]` automatically (see above).
- **The pattern assumes compact JSON**, with no spaces around the `:`. If the body is pretty-printed, allow for
  whitespace explicitly. In comments mode you can space the pattern out for readability:
  `"policyNumber" \s* : \s* "01"`.

**Pitfalls.**

- **In `(?x)` mode, spaces and `#` are not literal.** A space in the pattern is ignored, so `"John Doe"` matches
  `"JohnDoe"` but not `"John Doe"`. Write a literal space as `\ ` or `\s`. An unescaped `#` turns the rest of the
  pattern into a comment. Since `>-` folds everything into one line, that silently drops every condition after the
  `#` and makes the check weaker without failing it. Write a literal `#` as `\#`.
- **Do not escape `[`, `]`, `{`, `}` or `$`.** Test Kit already treats them as literal. Escaping them yourself makes
  the comparison fail, or makes the test end with a `PatternSyntaxException` instead of a validation report.
- **A bare `.` matches any character.** `"1.2"` also matches `"1x2"`. Escape it as `\.` when you mean a dot.
- **A short pattern matches more than you expect.** Because the pattern only has to be found, `value: "OK"` also passes
  for `NOT OK`. Anchor it with `^` and `\z` where that matters.
- **A regex does not understand JSON structure.** `.*"type":"partner"` also matches a `type` field in a nested object.
  If structure matters, compare the complete JSON body instead.
- **Watch YAML quoting.** In double-quoted YAML strings, every backslash must be doubled. Prefer single quotes or a
  `>-` block for patterns.

### JavaScript in test case definitions

Instead of a fixed `value`, a body or header can have an `eval` key with a JavaScript script. Test Kit runs it with
GraalJS. What the script does depends on the section:

- In `WHEN-execute` and `WITH-mocks`, the result of the script is the body or header value.
- In `THEN-expect`, the script is a validator that checks the actual body or header value.

The script can span several lines. Its result is the value of the last expression in it.

#### Generating payloads and headers

Use `eval` in `WHEN-execute` or `WITH-mocks` for content that has to be computed, such as a timestamp or a date
relative to today:

```yaml
    WHEN-execute:
      connectorId: "create-order-in"
      with:
        body:
          eval: |
            const due = new Date();
            due.setDate(due.getDate() + 30);
            JSON.stringify({ orderId: "A-4711", dueDate: due.toISOString().substring(0, 10) })
        headers:
          requestTimestamp:
            eval: 'Date.now()'
```

Test Kit converts the result to a string:

- A string is used as it is. A JSON body that is built with `JSON.stringify(...)` is then converted to the
  connector's model like any other JSON payload (see [Payloads and connector models](#payloads-and-connector-models)).
- Numbers and booleans become their text, for example `1767225600000` or `true`.
- `null` and `undefined` leave the body or header empty.
- For other objects and arrays the result is their string representation, not JSON. Use `JSON.stringify(...)`.

Test Kit runs these scripts once, when it builds the test cases while the adapter starts, not each time the request
is sent or the mock is called.

#### JavaScript as a validator

In `THEN-expect`, an `eval` script replaces the regex, JSON and XML comparison for that body or header. The actual
body or header value is available in the script as the variable `input`, always as a string. If the actual value is
missing or empty, `input` is not declared at all, so reading it throws a `ReferenceError` and fails the check; test
for that case with `typeof input === "undefined"`. The script returns a boolean: `true` passes the check and `false`
fails it.

```yaml
    THEN-expect:
      - connectorId: "create-order-out"
        having:
          body:
            eval: 'JSON.parse(input).orderId === "A-4711"'
          headers:
            requestTimestamp:
              eval: '/^\d+$/.test(input)'
```

Return a boolean from a validator. If the script returns a string instead, the check counts as passed, and for a body
the string is shown in the validation details of the report. Any other result fails the check, for example a number,
an object or `undefined`, which a script returns if its last statement is a declaration such as
`const ok = input === "A";`. In the report, the expected value of a script check is
shown as `eval:` followed by the script.

#### Loading scripts from files

Like a `value`, an `eval` that starts with `classpath:` is read from that classpath file. The file content is the
script:

```yaml
        having:
          body:
            eval: "classpath:scripts/check-order.js"
```

Put the files under `src/test/resources`. Test Kit reads them as files, so they cannot be inside a JAR.

#### Sandbox and errors

Each script runs in its own new GraalJS context that is created with `allowAllAccess(false)`. A script therefore has
no access to the host: it cannot use Java classes, read or write files, start processes or read environment variables.
Only the standard JavaScript built-ins, such as `JSON`, `Math`, `Date` and regular expressions, are available. Scripts
do not share state, so a variable defined in one script is not visible in another.

Errors are reported as follows:

- **`WHEN-execute` and `WITH-mocks`:** if a script throws an error or has a syntax error, Test Kit throws a
  `SIPFrameworkException` with the message `Script threw an exception [<error>]: <script>`. Because the scripts run
  while the adapter starts, the application context does not start and every test of the test class fails.
- **`THEN-expect`:** a script that throws an error or has a syntax error fails the check. For a body, the error
  message is shown in the validation details of the report. For a header, the report shows
  `Header validation unsuccessful`.

### Payloads and connector models

A JSON String payload in an entry that uses `connectorId` is converted automatically to the connector's data model.
It is expected that correct format of JSON and correct payload are provided. The models are:

1. In `WHEN-execute`, the inbound connector's `requestModel`.
2. In `WITH-mocks`, the outbound connector's `responseModel`.
3. In `THEN-expect`, the outbound connector's `requestModel` when validating the request it sent, or the inbound
   connector's `responseModel` when validating the adapter's response.

## Supported Camel components

Following Camel components are supported for testing with Test Kit:

- REST
- SOAP (by using CXF)
- File
- FTP, FTPS, SFTP
- JMS
- Mail (imap, imaps, pop3, pop3s, smtp, smtps)
- Kafka

Please check the special notes for these components in following chapters, since there are some special conditions
which must be met. The notes on the `when-execute` phase, including the headers Test Kit sets automatically, apply
when the test request is sent through the inbound connector's Camel consumer component with `endpointId`. With
`connectorId` the consumer component is skipped (see [WHEN-execute](#when-execute)).

### REST

Running Test Kit tests with REST component is straightforward. Keep in mind that REST headers could be provided in 
<i>when-execute</i> phase. There are no special considerations and our general [example](#complete-example) is shown 
with REST component. 

### SOAP

Testing SOAP requests is possible if the adapter is using Camel CXF component. When writing body payloads within TestCaseDefinition file,
it is required for all three phases (<i>when-execute</i>, <i>with-mocks</i>, <i>then-expect</i>) to provide soap xml
content as a String in one line and to do String escape. Be sure that you meet these requirements, otherwise tests 
could fail.

### File

File content should be provided as body in <i>when-execute</i> phase. 

Outside of testing, the File component will read the actual file from a specified location. 
In that case Exchange within the route will have File component specific exchange headers (for example `CamelFileName`, `CamelFileLength`, 
`CamelFileLastModified`... ). These headers are listed and explained in Camel File component docs.
If these headers are needed in tests for route processing, they can be provided in <i>when-execute</i> configuration 
part, under <i>headers</i> field. Header keys must be specified exactly the same as they are specified in Camel docs.

When specifying some File headers, Test Kit will automatically set a few other headers which are populated under same conditions and 
calculations as it is done in Camel File component:

1) `CamelFileLength` - calculated and set automatically according to body length.
2) `CamelFileName` - you can provide this header, and we will set `CamelFileNameConsumed` and `CamelFileNameOnly` 
additionally.
3) `CamelFileLastModified` - by providing this header, `CamelMessageTimestamp` will be set additionally.

Any of these automatically set headers can be overridden by setting the header explicitly.
All other File component headers, which are not mentioned here, can be provided by setting them explicitly.

### FTP, FTPS, SFTP

FTP, FTPS and SFTP have same behavior and testing approach in Test Kit. Security differences between them are not
relevant for testing and all three components are equally supported.

FTP component behaves mostly the same as File component. For better understanding, check the File component chapter.

On top of File component headers, FTP components have few more. However, benefits that we provide in setting 
headers automatically are different, and they are not the same as for File headers:

1) `CamelFileLength` - calculated and set automatically according to body length.
2) `CamelFileAbsolute` - calculated automatically based on component `directoryName` endpoint option.
3) `CamelFileParent` - calculated automatically based on component `directoryName` endpoint option.
4) `CamelFileHost` - calculated automatically based on component `host` endpoint option.
5) `CamelRemoteFileInputStream` - calculated automatically if endpoint option `streamDownload` is set.
6) `CamelFileName` - by providing this header, we set automatically headers `CamelFileNameConsumed`,
`CamelFileNameOnly`, `CamelFileRelativePath`, `CamelFileAbsolutePath` and `CamelFilePath`.
7) `CamelFileLastModified` - by providing this header, `CamelMessageTimestamp` will be set additionally.

Same rules as in File chapter for overriding and providing other headers apply here as well.

### JMS

When testing JMS component, there are a few limitations.

Original JMS `Message` and JMS `Session` are not provided within the exchange. That means if there is some logic within 
the route which is based on these elements, tests for that kind of route could not be created. Instead of original JMS
Message, we provide our custom implementation `SIPJmsTextMessage` which is there to support Test Kit testing purpose.

When providing camel JMS specified headers within test case definition, there are 3 following headers which could not 
be provided with simple String value, hence we skip adding these values and keep default ones (`JMSDestination`, 
`JMSReplyTo`, `JMSCorrelationIDAsBytes`).

If the logic of a route leans on JMS component type converters or custom type converter option, tests can not be 
created. Currently, type converters are not supported and only possible values are simple String or JSON String. 
But in case of json, type conversion should be done somewhere in the route and outside JMS component.

### Mail

All mail protocols are supported in Test Kit as well as their security variants.

Its usage is quite straightforward, the content of an email is set as body of the `when-execute` phase,
while `To`, `From`, `Subject`, etc. are defined as headers.

Attachments are not supported.

### Kafka

As for some of previous components, our support of Test Kit Camel Kafka component provides automatically setting Camel 
Kafka specific headers. Few automatically configured headers for each test are listed here:

1) `kafka.TOPIC` - has the same value as topic name in URI endpoint format
2) `kafka.TIMESTAMP` - generated current timestamp
3) `CamelMessageTimestamp` - generated current timestamp

Keep in mind that other specific headers from Camel Kafka API should be provided under double quotes and squared 
parenthesis. This is necessary because of Camel Kafka headers API which is using header keys with dot in between and
yaml format for <i><b>TestCaseDefinition</i></b> file will process dots as complex object with subfields. If you want 
this to be ignored, you need to specify these headers by using mentioned special format.

Examples: `"[kafka.TOPIC]"`, `"[kafka.OFFSET]"`, etc. The header value is given with `value` as usual:

```yaml
      with:
        headers:
          "[kafka.KEY]":
            value: "order-4711"
```

Another limitation is in data type conversions which same as for JMS component. Only String and JSON String are 
supported.

## Complete example

The example adapter has one integration scenario. A REST inbound connector receives a greeting, and an outbound
connector forwards it to an external HTTP service after adding a header and changing the text. The test replaces the
external service with a mock, then checks both the adapter's response and the request the external service received.

**Sample integration scenario and connectors**

```java
@IntegrationScenario(
        scenarioId = SayHello.ID,
        requestModel = String.class,
        responseModel = String.class)
public class SayHello extends IntegrationScenarioBase {
    public static final String ID = "say-hello";
}

@InboundConnector(
        connectorId = "say-hello-in",
        connectorGroup = "frontend",
        integrationScenario = SayHello.ID,
        requestModel = String.class,
        responseModel = String.class)
public class SayHelloInConnector extends RestInboundConnectorBase {

    // Endpoint under test
    @Override
    protected void configureRest(RestDefinition definition) {
        definition.post("/say/hello").type(String.class).outType(String.class);
    }
}

@OutboundConnector(
        connectorId = "hello-service-out",
        connectorGroup = "backend",
        integrationScenario = SayHello.ID,
        requestModel = String.class,
        responseModel = String.class)
public class HelloServiceOutConnector extends GenericOutboundConnectorBase {

    // External endpoint, mocked by Test Kit
    @Override
    protected EndpointProducerBuilder defineOutgoingEndpoint() {
        return StaticEndpointBuilders.http("localhost:8081/hello").bridgeEndpoint(true);
    }

    @RequestProcessor
    public void prepareRequest(Message message) {
        message.setHeader("Authorization", "Basic am9obkBleGFtcGxlLmNvbTphYmMxMjM=");
        message.setBody(message.getBody(String.class) + " now looks better");
    }
}
```

**Sample test case definition**

```yaml
test-case-definitions:
  - TITLE: "Test case 1"
    WHEN-execute:
      connectorId: "say-hello-in"
      with:
        body:
          value: "body of request"
    WITH-mocks:
      - connectorId: "hello-service-out"
        returning:
          body:
            value: "response message from service"
    THEN-expect:
      - connectorId: "say-hello-in"                     # the adapter's response
        having:
          body:
            value: "response .* from service"
      - connectorId: "hello-service-out"                # the mocked outbound connector
        having:
          body:
            value: "body of request now looks better"
          headers:
            Authorization:
              value: "Basic .*"
```

Running the test class prints a report for this test case, as shown in [How to use](#how-to-use).
