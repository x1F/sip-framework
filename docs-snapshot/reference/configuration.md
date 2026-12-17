# Configuration reference

This page lists the configuration keys of the SIP Framework with their defaults. It is built from
the default configuration files that the modules ship (`sip-core-default-config.yaml`,
`sip-security-default-config.yaml`, `sip-soap-default-config.yaml` and
`sip-testkit-default-config.yaml`) and from the framework's `@ConfigurationProperties` classes.

## How the defaults work

Each module loads its default configuration file as a property source with the lowest precedence.
Any value you set in your adapter's `application.yml`, in a profile or as an environment variable
overrides the default. You only need to set the keys you want to change.

Keys are written here as the framework binds them: dot-separated and in kebab-case. Spring Boot's
relaxed binding also accepts other forms, such as camelCase, but keep the spelling used here so that
your configuration matches the documentation.

The `sip-core`, `sip-security` and `sip-test-kit` jars contain Spring Boot configuration metadata
(`META-INF/spring-configuration-metadata.json`). IDEs with Spring Boot support, such as IntelliJ IDEA
and VS Code with the Spring Boot Tools, use it to complete these keys in `application.yml` and to show
their description and default.

In YAML, nest the parts of a key. For example, `sip.core.tracing.enabled: true` becomes:

```yaml
sip:
  core:
    tracing:
      enabled: true
```

A complete sample file with the SIP keys is available as
[`sip-config-properties.yaml`](./sip-config-properties.yaml).

The shipped default files also contain a few keys that are internal to the framework. They are not
listed here. Do not set them in an adapter.

## sip-core

These keys apply to every adapter, because every adapter depends on `sip-core`.

### Tracing

Exchange tracing, described in [Tracing](../operations/core-features.md#tracing). The keys are
bound by `SIPTraceConfig` and `SIPExchangeFormatter`. All keys except `enabled` only take effect
when tracing is enabled.

| Key | Type | Default | Description |
|---|---|---|---|
| `sip.core.tracing.enabled` | boolean | `false` | Turns on Camel tracing with the SIP tracers, and adds the `traceSet` header to exchanges. |
| `sip.core.tracing.log` | boolean | `true` | Writes every traced step to the log through Camel's default tracer. |
| `sip.core.tracing.logging.basic` | boolean | `true` | Bound by `SIPTraceConfig`, but no part of the framework reads it in this release. Setting it has no effect. |
| `sip.core.tracing.logging.connector` | boolean | `false` | Logs one line when a message enters and when it leaves a connector, with the integration scenario id and connector id. |
| `sip.core.tracing.logging.connector-extension` | boolean | `false` | Logs one line when a message enters and when it leaves a connector processor, with the integration scenario id, connector id, extension name and the method's annotations. |
| `sip.core.tracing.exchange-formatter.show-body` | boolean | `false` | Includes the message body in trace output. Bodies can contain personal data and can be large, so turn this on only where the logs may hold them. |
| `sip.core.tracing.exchange-formatter.show-headers` | boolean | `true` | Includes the message headers in trace output. |
| `sip.core.tracing.exchange-formatter.show-exchange-id` | boolean | `true` | Includes the exchange id in trace output. |
| `sip.core.tracing.exchange-formatter.{property}` | — | Camel's default | Sets any other property of Camel's [`DefaultExchangeFormatter`](https://www.javadoc.io/doc/org.apache.camel/camel-support/latest/org/apache/camel/support/processor/DefaultExchangeFormatter.html), for example `multiline`, `show-properties` or `max-chars`. Write the property names of that class in kebab-case. |

The connector and connector processor log lines also include the exchange id, body and headers when
`show-exchange-id`, `show-body` and `show-headers` are `true`.

### Actuator

SIP extensions to Spring Boot Actuator, described in
[Actuator health check and metrics](../operations/core-features.md#actuator-health-check-and-metrics),
[Adapter lifecycle manipulation in runtime](../operations/core-features.md#adapter-lifecycle-manipulation-in-runtime)
and [SIP Details in actuator info endpoint](../operations/core-features.md#sip-details-in-actuator-info-endpoint).

| Key | Type | Default | Description |
|---|---|---|---|
| `sip.core.actuator.endpoints` | string | `adapterroutes` | Actuator endpoint ids that SIP appends to `management.endpoints.web.exposure.include`, unless that key is `*`. SIP reads this value from its shipped default file only, so setting it in your adapter has no effect. |
| `sip.core.actuator.adapter-routes.enabled` | boolean | `true` | Registers the `/actuator/adapterroutes` endpoint, which lists the routes and starts, stops, suspends, resumes or resets them. |
| `sip.core.actuator.extensions.health.enabled` | boolean | `true` | Registers the SIP health indicators for external endpoints (HTTP(S), JMS, FTP, SFTP and FTPS). Requires the Actuator health endpoint to be available. |
| `sip.core.actuator.extensions.info.enabled` | boolean | `true` | Adds the adapter name, adapter version, SIP Framework version and the adapter's Markdown files to `/actuator/info`. Requires the Actuator info endpoint to be available. |

### Startup info

The adapter info logged once the adapter has started, described in
[Adapter startup info](../operations/core-features.md#adapter-startup-info).

| Key | Type | Default | Description |
|---|---|---|---|
| `sip.core.startup-info.enabled` | boolean | `true` | Logs the adapter, build and runtime details, the active SIP modules and the structure of connector groups, integration scenarios, composite processes and connectors once the adapter has started. If `false`, only the line `SIP Framework - Adapter <name> <version> started and ready` is logged. |

### Health checks and metrics

The scheduled health check of external endpoints and its gauge, described in
[Actuator health check and metrics](../operations/core-features.md#actuator-health-check-and-metrics).
They require `sip.core.actuator.extensions.health.enabled`.

| Key | Type | Default | Description |
|---|---|---|---|
| `sip.core.metrics.external-endpoint-health-check.enabled` | boolean | `true` | Runs the health checks of external endpoints on a schedule. |
| `sip.core.metrics.external-endpoint-health-check.scheduler.fixed-delay` | integer | `900000` | Time between the end of one scheduled check and the start of the next, in milliseconds (15 minutes). |
| `sip.core.metrics.external-endpoint-health-check.scheduler.initial-delay` | integer | `5000` | Time from startup to the first scheduled check, in milliseconds. |
| `sip.core.metrics.gauge.name` | string | `sip.core.metrics.health` | Name of the health status gauge in `/actuator/metrics`. Bound by `HealthGaugeConfiguration`; the default is set there, not in the default file. |

### Spring Boot, springdoc and Camel defaults

`sip-core` also sets these keys of other libraries. They keep their usual meaning; the table shows
the value SIP ships and why it matters for an adapter.

| Key | Type | Default | Description |
|---|---|---|---|
| `server.servlet.context-path` | string | empty | Spring Boot servlet context path. Part of `sip.adapter.camel-endpoint-context-path` (see [sip-test-kit](#sip-test-kit)). |
| `camel.servlet.mapping.context-path` | string | `/adapter/*` | Path under which the Camel servlet serves the adapter's REST endpoints. |
| `management.info.camel.enabled` | boolean | `false` | Leaves Camel's own details out of `/actuator/info`. |
| `management.endpoints.web.exposure.include` | string | `health,info,metrics,loggers,prometheus` | Actuator endpoints exposed over HTTP. SIP appends `sip.core.actuator.endpoints` to this list unless you set it to `*`. |
| `management.endpoint.health.show-details` | string | `always` | Shows the details of every health indicator in `/actuator/health`. |
| `management.endpoint.health.status.http-mapping.down` | integer | `200` | HTTP status that `/actuator/health` returns when the adapter is `DOWN`. Spring Boot's own default is `503`. |
| `springdoc.show-actuator` | boolean | `true` | Includes the Actuator endpoints in the OpenAPI description. |
| `springdoc.api-docs.path` | string | `/api-docs` | Path of the OpenAPI description. |
| `springdoc.swagger-ui.url` | string | `/adapter/api-docs` | API description that Swagger UI opens by default: the adapter's own, described in [OpenAPI Descriptor](../operations/core-features.md#openapi-descriptor). |
| `springdoc.swagger-ui.path` | string | `/swagger-ui.html` | Path of Swagger UI. |
| `springdoc.swagger-ui.disable-swagger-default-url` | boolean | `true` | Stops Swagger UI from loading its built-in example API. |

## sip-security

These keys apply when the adapter depends on `sip-security`. See [SIP Security](../guides/security.md)
for how to use them.

### Authentication

Bound by `SecurityConfigProperties`. The defaults are set in that class, except where noted.
Authentication is only active when at least one authentication provider is configured.

| Key | Type | Default | Description |
|---|---|---|---|
| `sip.security.authentication.matcher-patterns` | list | `/**` | Patterns of the request paths that the SIP security filter chain handles, in Spring's `PathPattern` syntax (matched with `PathPatternRequestMatcher`). They are matched against the path after `server.servlet.context-path`, so include the Camel servlet path, for example `/adapter/hello/**`, not `/hello/**`. `**` is allowed only at the end of a pattern. See [Common properties](../guides/security.md#common-properties). |
| `sip.security.authentication.order` | integer | `1` | Order of the SIP security filter chain. If Spring Boot's default filter chain is also created, this value must be lower than its order. |
| `sip.security.authentication.ignored-endpoints` | list | empty | Paths that no authentication provider checks. Same syntax and matching as `matcher-patterns`: Spring `PathPattern`, matched against the path after `server.servlet.context-path`, including the Camel servlet path. |
| `sip.security.authentication.disable-csrf` | boolean | `true` | Turns off CSRF protection, because SIP adapters usually serve other servers rather than browsers. `sip-soap-starter` also sets it to `true` in its default file. |
| `sip.security.authentication.auth-providers` | list | empty | The authentication providers. Each entry has the keys below. See [Authentication](../guides/security.md#authentication). |
| `sip.security.authentication.auth-providers[n].classname` | class name | — | Fully qualified class name of the provider, for example `one.x1f.sip.foundation.security.authentication.basic.SIPBasicAuthAuthenticationProvider`. |
| `sip.security.authentication.auth-providers[n].ignored-endpoints` | list | empty | Paths that this provider does not check. Ignored if `included-endpoints` is set. Ant-style patterns (`AntPathMatcher`), matched against the full request URI, which includes `server.servlet.context-path` and the Camel servlet path. |
| `sip.security.authentication.auth-providers[n].included-endpoints` | list | empty | Paths that this provider checks. If set, the provider checks only these paths. Same matching as the provider's `ignored-endpoints`. |
| `sip.security.authentication.auth-providers[n].validation.classname` | class name | `one.x1f.sip.foundation.security.authentication.common.validators.SIPAlwaysAllowValidator` | Fully qualified class name of the validator. The default lets every request through, so set a real validator to enforce authentication. |
| `sip.security.authentication.auth-providers[n].validation.file-path` | resource | — | File the validator reads, as a Spring resource string such as `classpath:basic-auth-users.json`. |

### SSL

Server and client SSL, described in [SSL](../guides/security.md#ssl).

| Key | Type | Default | Description |
|---|---|---|---|
| `sip.security.ssl.enabled` | boolean | `false` | Turns on SSL for the adapter's HTTP server. |
| `sip.security.ssl.server.client-auth` | string | `none` | Whether the server asks for client certificates: `none`, `want` or `need`. |
| `sip.security.ssl.server.key-store` | resource | empty | Location of the server keystore. |
| `sip.security.ssl.server.key-store-password` | string | empty | Password of the server keystore. |
| `sip.security.ssl.server.key-store-type` | string | empty | Type of the server keystore, for example `PKCS12` or `JKS`. |
| `sip.security.ssl.server.key-alias` | string | empty | Alias of the key in the server keystore. |
| `sip.security.ssl.server.key-password` | string | empty | Password of the key in the server keystore. |
| `sip.security.ssl.client.enabled` | boolean | `false` | Makes Camel's `https` component use the client keystore below for outgoing calls. When `false`, SIP leaves the SSL settings of that component alone. |
| `sip.security.ssl.client.key-store` | resource | `${sip.security.ssl.server.key-store}` | Location of the client keystore. Also used as the truststore for outgoing calls. |
| `sip.security.ssl.client.key-store-password` | string | `${sip.security.ssl.server.key-store-password}` | Password of the client keystore. |
| `sip.security.ssl.client.key-store-type` | string | `${sip.security.ssl.server.key-store-type}` | Type of the client keystore. |
| `sip.security.ssl.client.key-alias` | string | `${sip.security.ssl.server.key-alias}` | Alias of the key in the client keystore. |
| `sip.security.ssl.client.key-password` | string | `${sip.security.ssl.server.key-password}` | Password of the key in the client keystore. |

The client keys default to the matching server keys, so one keystore serves both directions unless
you set them.

### Keys derived from the SSL settings

`sip-security` maps the SSL keys above onto the keys that Spring Boot and Camel read. Set the
`sip.security.ssl` keys, not these.

| Key | Set from |
|---|---|
| `server.ssl.enabled` | `sip.security.ssl.enabled` |
| `server.ssl.client-auth` | `sip.security.ssl.server.client-auth` |
| `server.ssl.key-store` | `sip.security.ssl.server.key-store` |
| `server.ssl.key-store-password` | `sip.security.ssl.server.key-store-password` |
| `server.ssl.key-store-type` | `sip.security.ssl.server.key-store-type` |
| `server.ssl.key-alias` | `sip.security.ssl.server.key-alias` |
| `server.ssl.key-password` | `sip.security.ssl.server.key-password` |
| `camel.ssl.config.key-managers.key-password` | `sip.security.ssl.client.key-password` |
| `camel.ssl.config.key-managers.key-store.resource` | `sip.security.ssl.client.key-store` |
| `camel.ssl.config.key-managers.key-store.password` | `sip.security.ssl.client.key-store-password` |
| `camel.ssl.config.key-managers.key-store.type` | `sip.security.ssl.client.key-store-type` |
| `camel.ssl.config.trust-managers.key-store.resource` | `sip.security.ssl.client.key-store` |
| `camel.ssl.config.trust-managers.key-store.password` | `sip.security.ssl.client.key-store-password` |
| `camel.ssl.config.trust-managers.key-store.type` | `sip.security.ssl.client.key-store-type` |

## sip-soap-starter

These keys apply when the adapter depends on `sip-soap-starter`. See
[SIP SOAP Starter](../guides/soap.md).

| Key | Type | Default | Description |
|---|---|---|---|
| `cxf.servlet.enabled` | boolean | `true` | Registers the Apache CXF servlet that serves the adapter's SOAP services. |
| `cxf.path` | string | `/soap-ws/` | Path under which the CXF servlet serves SOAP services. Part of `sip.adapter.camel-cxf-endpoint-context-path`. |
| `sip.security.authentication.disable-csrf` | boolean | `true` | See [Authentication](#authentication). |

## sip-test-kit

These keys apply when the adapter depends on `sip-test-kit`. See [SIP Test Kit](../guides/testing.md).

| Key | Type | Default | Description |
|---|---|---|---|
| `sip.testkit.enabled` | boolean | `true` | Turns the Test Kit on or off. |
| `sip.testkit.test-cases-path` | string | `test-case-definition.yml` | Classpath location of the file with the test case definitions that a batch test runs. |
| `sip.adapter.camel-endpoint-context-path` | string | `${server.servlet.context-path}${camel.servlet.mapping.context-path}` | Base path the Test Kit uses to call the adapter's REST endpoints. It follows the two keys it is built from, so you normally do not set it. |
| `sip.adapter.camel-cxf-endpoint-context-path` | string | `${server.servlet.context-path}${cxf.path:"/services"}` | Base path the Test Kit uses to call the adapter's SOAP services. It follows the two keys it is built from, so you normally do not set it. |
