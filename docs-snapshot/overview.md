# Why SIP

This page is for decision-makers and architects. It explains which problem SIP solves, how it
works, what it is and is not, and who uses it. It then describes what the products of the SIP
family do, where they run and how they are licensed. The developer pages start at the
[installation guide](./getting-started/installation.md).

[TOC]

## The problem SIP solves

Large organisations run many systems, and many integrations between them. When each integration is
custom-built, the same problems keep appearing:

- **Inconsistent code structures.** Every developer and every team builds integrations in their
  own way. Two integrations that do similar things can look entirely different inside, so knowledge
  of one does not help with the next.
- **Tight coupling between systems.** The code of a hand-built integration often mixes the details
  of both systems it connects. A change in one system then ripples into the integration and, from
  there, into the way the other system is called.
- **Limited visibility.** It is hard to see which integrations exist, what they connect and whether
  they are healthy. Problems are often noticed only when a business process fails.
- **High maintenance and handover costs.** Custom integrations are expensive to keep running, and
  expensive to hand over when their author moves on, because each one has to be understood from
  scratch.

SIP addresses these problems with one coherent approach that the framework enforces, instead of
leaving it to conventions that each project may or may not follow. The rest of this section shows
the idea with the simplest case.

Companies often run two systems that work on the same business domain, such as partners, policies
or billing, but were never designed to work together. When they suddenly need to exchange data,
their interfaces do not fit: they differ in their data model, in their communication technology, or
in both.

The following diagram shows two such systems, each with its own interface.

```plantuml
@startuml
left to right direction
rectangle "System A\n(its own data model\nand technology)" as A
rectangle "System B\n(another data model\nand technology)" as B
A .. B : no common interface
@enduml
```

A SIP adapter is a small, standalone application that sits between the systems and connects them.
Each system keeps its interface. On each side, a connector speaks the language of its system, and an
integration scenario links the connectors into one flow. A change on one side therefore rarely
forces a change on the other.

The next diagram shows the same two systems, connected by a SIP adapter.

```plantuml
@startuml
left to right direction
rectangle "System A" as A
rectangle "SIP adapter" as adapter {
  rectangle "Connector\nfor System A" as CA
  rectangle "Integration\nscenario" as IS
  rectangle "Connector\nfor System B" as CB
}
rectangle "System B" as B
A --> CA
CA --> IS
IS --> CB
CB --> B
@enduml
```

Every adapter built with SIP has the same structure, whoever builds it. An integration landscape
with many adapters is therefore easier to understand, maintain and monitor than one where every
integration is built differently. The same holds for integrations with more than two systems.

## How it works

Two ideas are at the heart of SIP. Neither needs any programming knowledge to understand.

### Describe the integration, don't just code it

In SIP, developers describe an integration instead of wiring it together by hand. They declare:

- which **systems** take part, each represented by a connector,
- which **operations** the integration performs, each represented by an integration scenario, and
- in which **order** the steps run, including conditions and repetitions where they are needed.

SIP then takes care of the technical wiring: it builds the routes that carry the messages between
the parts when the adapter starts. Developers write only what is specific to their systems, such as
addresses, data mappings and business rules.

Because every adapter is described in the same terms, its integration logic is easier to
understand, to maintain and to hand over to another developer. Someone who knows one SIP adapter
finds their way around the next one.

### A shared data language is the integration contract

Every integration scenario defines a shared data model: a neutral vocabulary for the data that the
systems in that scenario exchange, such as "partner", "contract" or "address". No system has to
speak the language of another system. Each one only has to be translated to and from the shared
vocabulary.

Think of a meeting with an interpreter for each participant. Every participant speaks their own
language to their interpreter, and the interpreters talk to each other in one common language. In
SIP, the connectors are the interpreters, and the shared data model is the common language.

This has two consequences that matter for the long-term cost of an integration landscape:

- **Changes stay where they happen.** If one system changes its interface, only its own connector
  has to change. The shared vocabulary stays the same, and so do the connectors of the other
  systems.
- **New systems are added, not woven in.** Connecting another system to an existing scenario means
  adding a connector that translates between that system and the shared vocabulary. The existing
  connectors keep working as they are.

## What SIP is and isn't

SIP has a deliberately clear scope.

**SIP is:**

- a development framework for building integrations,
- a set of rules, tools and reusable building blocks for them,
- a productivity multiplier that reduces repetitive code and enforces consistency, and
- built on the established open-source projects Apache Camel and Spring Boot.

**SIP is not:**

- a no-code or point-and-click integration tool: adapters are written by developers, in Java,
- a replacement for an ERP, CRM or any other core business system: it connects such systems,
- a message broker or an enterprise service bus: each adapter is a standalone application that
  uses the brokers and protocols your systems already have, and
- a cloud deployment platform or DevOps toolchain: you build, deploy and run adapters with your
  existing tools. If you prefer not to run them yourself, x1F offers that separately as
  [SIP as a Service](#sip-as-a-service).

## Who uses SIP

SIP serves several groups in an organisation, each in a different way:

- **Development teams** get a fixed structure for every adapter, conventions that answer most
  design questions before they arise, and a Test Kit that tests an adapter without its external
  systems. The result is code that the next developer can maintain.
- **Requirements engineers** work with predictable integration patterns. Because every integration
  consists of the same parts, systems, operations and their order, requirements can be written in
  those terms and are clearer for everyone involved.
- **Platform and architecture teams** get consistency across projects. Adapters built by different
  teams follow the same structure, which makes governance and reviews across the integration
  landscape far easier.
- **Operations teams** get health checks, metrics and tracing that are available in every adapter,
  so they can see the state of an integration and follow a message through it. Using them is
  a matter of configuration, not of extra development.

## The SIP family

### SIP Framework

The SIP Framework is the open-source foundation that every SIP adapter is built with. It builds on
Apache Camel and Spring Boot and adds the shared structure and features that make adapters alike.
It is published under the Apache License 2.0, and x1F keeps developing it in the open.

### SIP Cloud Framework

The SIP Cloud Framework is a licensed addition to the SIP Framework. An adapter needs it so that it
can communicate with the SIP Cockpit, and it adds a few further features on top.

### SIP Cockpit

The SIP Cockpit is a licensed management application. It gives you an overview of the adapters in
your integration landscape and helps you detect issues early, before they cause problems. Its
dashboard lists every adapter instance with its name, status, environment and version, and it
highlights important notifications, such as status changes of adapters or comments from other
users. A history view shows every processed message, and you can run integration tests at runtime.
The SIP Cockpit does not replace your existing monitoring tools; it complements them with deeper
insight into your integration solutions. It does not ensure that adapters work perfectly, but it
shows you when something is not working as it should.

### SIP IntelliJ Plugin

The SIP IntelliJ Plugin is a licensed plugin for the IntelliJ IDEA development environment. It
visualises the structure of an adapter during development, so that developers see whether the
structure makes sense and follows the SIP principles. It points out warnings and errors in the code
with regard to the SIP concepts. It creates new parts of an adapter, such as connectors and
integration scenarios, and it can even create a complete adapter from scratch, without the Maven
archetype.

### SIP as a Service

SIP as a Service is the managed-service offer of x1F. Instead of running SIP yourself, you leave
both your SIP adapters and the SIP Cockpit to x1F, which hosts and manages them for you.

## Where it runs

You can host the SIP Cockpit yourself, either on-premise or in your own cloud stack. If you prefer
not to operate it, x1F takes over hosting and management of your SIP adapters and the SIP Cockpit
as SIP as a Service.

## Licensing and support

The SIP Framework is open source and free to use. The SIP Cloud Framework, the SIP Cockpit and the
SIP IntelliJ Plugin are licensed additions to it, and SIP as a Service is a managed service. For
licensing questions, write to [sip@x1f.one](mailto:sip@x1f.one).

x1F is primarily a consulting company. Besides the products, it offers full support in developing
and maintaining SIP adapters for your projects, whether small or big.

More about SIP and x1F is on the
[SIP product page](https://www.x1f.one/product/sip-integrationsplattform).
