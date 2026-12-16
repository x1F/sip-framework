# Installation guide

[TOC]

## Software requirements

Before getting started to develop a first adapter with SIP the following requirements should be fulfilled:

### Java Virtual Machine

- Java 21 or higher, for building and for running adapters, for example <https://adoptium.net/temurin/releases/?version=21>

### Maven

- Maven downloaded from <https://maven.apache.org/download.cgi>
- For the Maven documentation see <https://maven.apache.org/guides/>

### IDE

Both IntelliJ IDEA and Eclipse are supported.

- IntelliJ - Download from <https://www.jetbrains.com/idea/download/>
- Eclipse - Download from <https://www.eclipse.org/downloads/>

### Plugins

- Lombok with IntelliJ <https://projectlombok.org/setup/intellij>
- Lombok with Eclipse <https://projectlombok.org/setup/eclipse>
- Apache Camel with IntelliJ (recommendation) <https://plugins.jetbrains.com/plugin/9371-apache-camel>
- SIP IntelliJ Plugin (licensed option) - shows the structure of your adapter, flags errors against
  the SIP concepts and creates new components. See [Why SIP](../overview.md#sip-intellij-plugin);
  for licensing, contact [sip@x1f.one](mailto:sip@x1f.one)

## Create a SIP Adapter using SIP Archetype

Guide for creating a new SIP Adapter from archetype can be found [here](./create-an-adapter.md).



