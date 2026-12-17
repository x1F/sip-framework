package one.x1f.sip.foundation.core.declarative.connector;

import static one.x1f.sip.foundation.core.declarative.AdapterBuilder.*;
import static one.x1f.sip.foundation.core.declarative.RoutesRegistry.SIP_ENDPOINT_PROCESSOR_SUFFIX;
import static one.x1f.sip.foundation.core.declarative.utils.DeclarativeHelper.doesUriContainPlaceholders;
import static one.x1f.sip.foundation.core.declarative.utils.DeclarativeHelper.formatConnectorId;

import java.util.Optional;
import java.util.concurrent.atomic.AtomicInteger;
import one.x1f.sip.foundation.core.declarative.ConnectorRegistry;
import one.x1f.sip.foundation.core.declarative.annotation.OutboundConnector;
import one.x1f.sip.foundation.core.declarative.dto.ProcessorType;
import one.x1f.sip.foundation.core.declarative.model.MarshallerDefinition;
import one.x1f.sip.foundation.core.declarative.model.UnmarshallerDefinition;
import one.x1f.sip.foundation.core.declarative.utils.DeclarativeReflectionUtils;
import org.apache.camel.builder.EndpointProducerBuilder;
import org.apache.camel.model.RouteDefinition;
import org.apache.commons.lang3.StringUtils;

/**
 * Base class for defining generic outbound connectors.
 *
 * <p>Adapter developers should extend this class and annotate it with @{@link OutboundConnector} to
 * specify the connector. The configuration of the outbound endpoint is done by overriding {@link
 * #defineOutgoingEndpoint()}.
 *
 * @see one.x1f.sip.foundation.core.declarative.annotation.connector.extension.RequestExtension
 *     Attaching steps to the request or response flow
 * @see one.x1f.sip.foundation.core.declarative.annotation.connector.extension.RequestProcessor
 *     Attaching processors, such as transformations between the domain models of connector and
 *     integration scenario
 * @see OutboundConnector
 */
public abstract class GenericOutboundConnectorBase extends ConnectorBase
    implements OutboundConnectorDefinition {

  private final OutboundConnector outboundConnectorAnnotation =
      DeclarativeReflectionUtils.getAnnotationOrThrow(OutboundConnector.class, this);

  private final String connectorId =
      StringUtils.defaultIfEmpty(
          outboundConnectorAnnotation.connectorId(),
          formatConnectorId(getConnectorType(), getScenarioId(), getConnectorGroupId()));

  @Override
  public final void defineOutboundEndpoints(
      final RouteDefinition routeDefinition, final ConnectorRegistry connectorRegistry) {
    AtomicInteger order = new AtomicInteger();
    String routeId = routeDefinition.getRouteId();
    defineRequestMarshalling()
        .ifPresent(
            marshaller -> {
              connectorRegistry.registerProcessorExtension(
                  routeId,
                  getId() + MARSHALLING_SUFFIX,
                  order.get(),
                  MARSHALLING_LABEL,
                  "marshal",
                  ProcessorType.MARSHALLER);
              marshaller.accept(routeDefinition);
              order.getAndIncrement();
            });
    EndpointProducerBuilder endpoint = defineOutgoingEndpoint();

    if (doesUriContainPlaceholders(endpoint.getRawUri())) {
      routeDefinition.toD(endpoint).id(routeId + SIP_ENDPOINT_PROCESSOR_SUFFIX);
    } else {
      routeDefinition.to(endpoint).id(routeId + SIP_ENDPOINT_PROCESSOR_SUFFIX);
    }
    connectorRegistry.registerProcessorExtension(
        routeId,
        getId() + "_outbound_exit",
        order.get(),
        endpoint.getRawUri(),
        endpoint.getRawUri(),
        ProcessorType.EXIT);
    order.getAndIncrement();
    defineResponseUnmarshalling()
        .ifPresent(
            unmarshaller -> {
              connectorRegistry.registerProcessorExtension(
                  routeId,
                  getId() + UNMARSHALLING_SUFFIX,
                  order.get(),
                  UNMARSHALLING_LABEL,
                  "unmarshal",
                  ProcessorType.UNMARSHALLER);
              unmarshaller.accept(routeDefinition);
            });
  }

  /**
   * Handle meant to be overloaded if the definition of a marshaller for the request type is needed.
   *
   * @return Marshaller for the request type
   */
  protected Optional<MarshallerDefinition> defineRequestMarshalling() {
    return Optional.empty();
  }

  /**
   * Handle meant to be overloaded if the definition of an unmarshaller for the response type is
   * needed.
   *
   * @return Unmarshaller for the response type
   */
  protected Optional<UnmarshallerDefinition> defineResponseUnmarshalling() {
    return Optional.empty();
  }

  /**
   * Defines the outgoing endpoint for this connector.
   *
   * @return the outgoing endpoint
   * @see org.apache.camel.builder.endpoint.StaticEndpointBuilders
   * @see org.apache.camel.builder.endpoint.dsl.FileEndpointBuilderFactory.FileEndpointBuilder
   */
  protected abstract EndpointProducerBuilder defineOutgoingEndpoint();

  @Override
  public final String getId() {
    return connectorId;
  }

  @Override
  public final ConnectorType getConnectorType() {
    return OutboundConnectorDefinition.super.getConnectorType();
  }

  @Override
  public final String getConnectorGroupId() {
    return outboundConnectorAnnotation.connectorGroup();
  }

  @Override
  public final Class<?> getRequestModelClass() {
    return outboundConnectorAnnotation.requestModel();
  }

  @Override
  public final Optional<Class<?>> getResponseModelClass() {
    var clazz = outboundConnectorAnnotation.responseModel();
    return clazz.equals(Void.class) ? Optional.empty() : Optional.of(clazz);
  }

  @Override
  public String getPathToDocumentationResource() {
    return outboundConnectorAnnotation.pathToDocumentationResource();
  }

  @Override
  public final String getScenarioId() {
    return outboundConnectorAnnotation.integrationScenario();
  }
}
