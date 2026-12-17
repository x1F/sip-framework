package ${package}.connectorgroups.${connectorGroup2}.connectors;

import ${package}.scenarios.definitions.GetNobelPrizeByYearAndCategory;
import ${package}.scenarios.models.NobelPrizeRequest;
import ${package}.scenarios.models.nobelprize.NobelPrize;
import one.x1f.sip.foundation.core.declarative.annotation.OutboundConnector;
import one.x1f.sip.foundation.core.declarative.annotation.connector.extension.RequestExtension;
import one.x1f.sip.foundation.core.declarative.connector.GenericOutboundConnectorBase;
import one.x1f.sip.foundation.core.declarative.model.UnmarshallerDefinition;
import org.apache.camel.builder.EndpointProducerBuilder;
import org.apache.camel.builder.endpoint.StaticEndpointBuilders;
import org.apache.camel.model.RouteDefinition;

import java.util.Optional;

import static org.apache.camel.Exchange.HTTP_PATH;
import static org.apache.camel.builder.Builder.constant;

/**
 * Outbound connector which calls the public Nobel Prize API:
 * GET https://api.nobelprize.org/2.0/nobelPrize/{category}/{year}
 * It fetches the data of a Nobel Prize by the category and year.
 */
@OutboundConnector(
    connectorGroup = "be",
    integrationScenario = GetNobelPrizeByYearAndCategory.ID,
    requestModel = NobelPrizeRequest.class,
    responseModel = NobelPrize[].class,
    connectorId = "GetNobelPrizeByYearAndCategoryOutConnector")
public class GetNobelPrizeByYearAndCategoryOutConnector extends GenericOutboundConnectorBase {
  // Define external endpoint
  @Override
  protected EndpointProducerBuilder defineOutgoingEndpoint() {
    return StaticEndpointBuilders.http("https", "api.nobelprize.org/2.0/nobelPrize/${body.category}/${body.year}")
        .bridgeEndpoint(true);
  }

  // Prepare the request before it is sent to the external endpoint
  @RequestExtension
  public void setRequestHeaders(RouteDefinition routeDefinition) {
    routeDefinition
        .setHeader("Accept-Charset", constant("UTF-8"))
        .process(
            exchange -> {
                // Due to Apache Camel restrictions the old http path should be removed,
                // otherwise it will be appended in the next request
                exchange.getMessage().removeHeader(HTTP_PATH);
                // Required by Nobel Prize API, otherwise the response is compressed and cannot be processed
                exchange.getMessage().setHeader("Accept-Encoding", "deflate");
            });
  }

  @Override
  protected Optional<UnmarshallerDefinition> defineResponseUnmarshalling() {
    return Optional.of(
        UnmarshallerDefinition.forClause(unmarshaller -> unmarshaller.json(NobelPrize[].class)));
  }
}
