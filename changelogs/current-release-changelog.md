## 5.0.0 - 2026-12-18

### 🚀 Major Changes
- The framework uses Jackson 3 throughout. sip-integration-starter no longer brings jackson-datatype-jsr310 and sip-core no longer brings jackson-module-jsonSchema (both Jackson 2). [#373](https://github.com/x1F/sip-framework/pull/373) by [MartinBuchheim](https://github.com/MartinBuchheim)
- Moved from Java 17 to Java 21 [#371](https://github.com/x1F/sip-framework/pull/371) by [MartinBuchheim](https://github.com/MartinBuchheim)
- Moved to new major Spring Boot v.4 platform [#371](https://github.com/x1F/sip-framework/pull/371) by [MartinBuchheim](https://github.com/MartinBuchheim)
- Change test case definition to allow usage of JS scripts for defining payloads and mock or validating results. [#357](https://github.com/x1F/sip-framework/pull/357) by [Nemikor](https://github.com/Nemikor)

### ⭐ Features
- Detailed adapter info, status, and structure logged on adapter startup [#375](https://github.com/x1F/sip-framework/pull/375) by [MartinBuchheim](https://github.com/MartinBuchheim)
- The framework jars contain Spring Boot configuration metadata, so IDEs complete the sip.* configuration keys and show their description and default. [#351](https://github.com/x1F/sip-framework/pull/351) by [Nemikor](https://github.com/Nemikor)
- ConnectorBase.defineTransformationOrchestrator(), ConnectorOrchestrator and ConnectorProcessor.getProcessorName() are marked for removal. The archetype's demo connectors use connector extensions instead. [#373](https://github.com/x1F/sip-framework/pull/373) by [MartinBuchheim](https://github.com/MartinBuchheim)
- Remove translation support functionality for log output [#370](https://github.com/x1F/sip-framework/pull/370) by [malte-westendorf-ikor](https://github.com/malte-westendorf-ikor)
- Released artifacts are also signed with Sigstore in addition to PGP signatures [#375](https://github.com/x1F/sip-framework/pull/375) by [MartinBuchheim](https://github.com/MartinBuchheim)
- Trace output leaves out the message body by default (sip.core.tracing.exchange-formatter.show-body: false), for Camel's trace log and the SIP connector tracers alike. [#373](https://github.com/x1F/sip-framework/pull/373) by [MartinBuchheim](https://github.com/MartinBuchheim)

### 🐞 Bugfixes
- The demo adapter of the archetype (createDemoAdapter=y) compiles again: it imports JacksonDataFormat from camel-jackson3. [#373](https://github.com/x1F/sip-framework/pull/373) by [MartinBuchheim](https://github.com/MartinBuchheim)
- The archetype removes the demo adapter and the SIP Cloud config also when the adapter is generated into another directory (-DoutputDirectory). [#373](https://github.com/x1F/sip-framework/pull/373) by [MartinBuchheim](https://github.com/MartinBuchheim)
- Update Spring Boot to 4.2.1 and pinned other dependencies to mitigate known CVEs [#376](https://github.com/x1F/sip-framework/pull/376) by [MartinBuchheim](https://github.com/MartinBuchheim)
- Add a mechanism that clears scenario orchestration context after execution and resets it to previous. [#319](https://github.com/x1F/sip-framework/pull/319) by [Nemikor](https://github.com/Nemikor)
- Markdown images with a title are embedded in the actuator info instead of failing, and the image pattern no longer backtracks catastrophically on unclosed image links. [#373](https://github.com/x1F/sip-framework/pull/373) by [MartinBuchheim](https://github.com/MartinBuchheim)
- Framework log messages are plain text again instead of untranslated message keys; the unused translation bundles are removed. [#373](https://github.com/x1F/sip-framework/pull/373) by [MartinBuchheim](https://github.com/MartinBuchheim)
- sip-starter-parent no longer downgrades snakeyaml to 2.4; adapters use the version managed by Spring Boot. [#373](https://github.com/x1F/sip-framework/pull/373) by [MartinBuchheim](https://github.com/MartinBuchheim)
- Fix header validation in test kit. [#374](https://github.com/x1F/sip-framework/pull/374) by [Nemikor](https://github.com/Nemikor)
- Test Kit: a passing eval header no longer hides a failed header check, and a validation script that returns neither a boolean nor a string fails the check instead of passing or erroring. [#373](https://github.com/x1F/sip-framework/pull/373) by [MartinBuchheim](https://github.com/MartinBuchheim)

### 📔 Documentation
- The 5.0 upgrade guide covers Lombok @Jacksonized, the moved Spring Boot health API, the Spring Boot 4 test modules, Spring Security 7 request matchers and logback-test.xml. [#373](https://github.com/x1F/sip-framework/pull/373) by [MartinBuchheim](https://github.com/MartinBuchheim)

