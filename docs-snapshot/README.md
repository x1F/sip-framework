# System Integration Platform (SIP)

[![Quality Gate Status](https://sonarcloud.io/api/project_badges/measure?project=IKOR-GmbH_sip-framework&metric=alert_status)](https://sonarcloud.io/summary/new_code?id=IKOR-GmbH_sip-framework)
[![Impressum](https://img.shields.io/badge/Imprint-x1f.one-blue)](https://www.x1f.one/impressum/)

SIP is an open-source Java foundation for building standardised integration adapters on Apache
Camel and Spring Boot. x1F actively develops it as open source (Apache License 2.0).

Product page: [x1F SIP Integrationsplattform](https://www.x1f.one/product/sip-integrationsplattform)

## What SIP is for

Organisations connect their systems to each other all the time: a CRM to an ERP, a portal to a
back-office system, an old platform to its replacement. Each such connection is an integration,
and SIP is a framework for building them as small, standalone applications called adapters.

### The challenges it addresses

Integrations that are built by hand tend to run into the same problems:

- **Every integration looks different.** Each developer and team structures the code in their own
  way, so a new colleague has to learn every integration from scratch.
- **Systems are tightly coupled.** When one system changes its interface, the code that connects it
  to other systems has to change as well.
- **Integrations are hard to see.** It is difficult to know which integrations exist, what they
  connect, and whether they are healthy.
- **Maintenance and handover are expensive.** Custom code is costly to keep running and to hand
  over to someone else.

SIP answers these problems with one structure that every adapter follows, and the framework
enforces it.

### The key concepts

- **Adapter:** a standalone Spring Boot application that connects two or more systems.
- **Connector:** one side of an integration. Each connector talks to one external system, inbound
  or outbound, and translates between that system's data and the shared data model.
- **Integration scenario:** links connectors into one flow, usually one concrete operation, and
  defines the shared data model that its connectors exchange.
- **Declared, not wired:** you describe these parts as annotated Java classes, and the framework
  builds the Apache Camel routes that connect them when the adapter starts.

[Why SIP](./overview.md) explains these ideas without code, and
[Building adapters](./guides/building-adapters.md) describes each part in detail.

### Who it is for

- **Developers** who build and maintain integrations in Java.
- **Requirements engineers** who specify what an integration has to do.
- **Architects and platform teams** who want integrations that look alike across projects.
- **Operations teams** who run adapters and need health checks, tracing and metrics.
- **Decision-makers** who want to know what SIP offers and how it is licensed.

## The SIP family

| Component | What it is | Availability |
|---|---|---|
| SIP Framework | The foundation these pages describe | Open source |
| SIP Cloud Framework | Addition that lets adapters communicate with the SIP Cockpit, plus further features | Licensed |
| SIP Cockpit | Overview of all adapters: status, history, early warning; runs on-premise or in your cloud stack | Licensed |
| SIP IntelliJ Plugin | Shows the adapter structure, flags errors against the SIP concepts, creates components | Licensed |
| SIP as a Service | x1F hosts and manages your adapters and the Cockpit for you | Managed service by x1F |

Each product is described in more detail in [Why SIP](./overview.md).

## Support from x1F

x1F develops and maintains SIP adapters for customers, from small projects to large ones.
Contact: [sip@x1f.one](mailto:sip@x1f.one).

## Where to start

- **Decision-makers:** read [Why SIP](./overview.md).
- **Developers:** follow [Installation](./getting-started/installation.md), then
  [Create an adapter](./getting-started/create-an-adapter.md) and
  [Building adapters](./guides/building-adapters.md).
- **Upgrading from SIP 4:** SIP 5 requires Java 21 and moves to Spring Boot 4, Apache Camel 4.22 and
  Jackson 3. Follow [Upgrade from 4.5.x to 5.0.0](./operations/upgrading.md#upgrade-from-45x-to-500).
- **Running adapters:** see [Core features](./operations/core-features.md),
  [Upgrading](./operations/upgrading.md) and [Security notes](./operations/security-notes.md).
- **Reference:** [Configuration](./reference/configuration.md) and [Modules](./reference/modules.md).
- **Working with an LLM:** load [LLM context](./reference/llm-context.md) into the model's context
  before you ask it to build or change an adapter.
