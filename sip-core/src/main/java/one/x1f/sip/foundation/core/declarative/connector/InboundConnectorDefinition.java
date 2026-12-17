package one.x1f.sip.foundation.core.declarative.connector;

import one.x1f.sip.foundation.core.declarative.ConnectorRegistry;
import one.x1f.sip.foundation.core.declarative.DeclarationsRegistry;
import one.x1f.sip.foundation.core.declarative.RoutesRegistry;
import one.x1f.sip.foundation.core.declarative.annotation.InboundConnector;
import one.x1f.sip.foundation.core.declarative.scenario.IntegrationScenarioProviderDefinition;
import org.apache.camel.builder.EndpointProducerBuilder;
import org.apache.camel.model.OptionalIdentifiedDefinition;

/**
 * Definition of an <em>inbound</em> connector, which is a specialization of a {@link
 * ConnectorDefinition} that initiates an integration call for the integration scenario the
 * connector belongs to.
 *
 * <p>The inbound connector is responsible for defining the endpoint that initiates the integration
 * call. The endpoint is defined by the {@link #defineInboundEndpoints(OptionalIdentifiedDefinition,
 * String, RoutesRegistry, DeclarationsRegistry, ConnectorRegistry)} method.
 *
 * <p>Adapter developers should not implement this interface directly, but rather extend one of the
 * inbound {@link ConnectorBase} subclasses and annotate it with @{@link InboundConnector}.
 *
 * @param <T> Type that is required by the inbound connector to define the endpoint. This is usually
 *     a {@link org.apache.camel.model.RoutesDefinition}.
 * @see ConnectorDefinition
 * @see GenericInboundConnectorBase
 * @see RestInboundConnectorBase
 * @see InboundConnector
 */
public non-sealed interface InboundConnectorDefinition<T extends OptionalIdentifiedDefinition<T>>
    extends ConnectorDefinition, IntegrationScenarioProviderDefinition {

  /**
   * Defines the inbound endpoint(s) for the integration scenario the connector belongs to.
   *
   * @param definition Type that is required to initiate the endpoint.
   * @param targetToBase Target that the inbound endpoint should be connected to (e.g. the final
   *     {@link org.apache.camel.model.ProcessorDefinition#to(EndpointProducerBuilder)} in a {@link
   *     org.apache.camel.model.RouteDefinition}).
   * @param routeRegistry Route registry that must be used to register routeIds for the inbound
   *     endpoint(s).
   * @param declarationsRegistry Declarations registry, e.g. used to register the connector's
   *     exception handlers
   * @param connectorRegistry Registry containing processors and extensions from connectors
   */
  void defineInboundEndpoints(
      T definition,
      String targetToBase,
      RoutesRegistry routeRegistry,
      DeclarationsRegistry declarationsRegistry,
      ConnectorRegistry connectorRegistry);

  @Override
  default ConnectorType getConnectorType() {
    return ConnectorType.IN;
  }

  String getScenarioId();

  /**
   * Returns the class of the type that is required to define the inbound endpoint(s).
   *
   * @return Class of the type that is required to define the inbound endpoint(s).
   */
  Class<? extends T> getEndpointDefinitionTypeClass();
}
