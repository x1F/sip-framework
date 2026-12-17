package one.x1f.sip.foundation.core.apps.declarative;

import java.util.Optional;
import one.x1f.sip.foundation.core.annotation.SIPIntegrationAdapter;
import one.x1f.sip.foundation.core.declarative.annotation.CompositeProcess;
import one.x1f.sip.foundation.core.declarative.annotation.InboundConnector;
import one.x1f.sip.foundation.core.declarative.annotation.IntegrationScenario;
import one.x1f.sip.foundation.core.declarative.annotation.OutboundConnector;
import one.x1f.sip.foundation.core.declarative.annotation.connector.extension.ResponseExtension;
import one.x1f.sip.foundation.core.declarative.connector.GenericInboundConnectorBase;
import one.x1f.sip.foundation.core.declarative.connector.GenericOutboundConnectorBase;
import one.x1f.sip.foundation.core.declarative.orchestration.Orchestrator;
import one.x1f.sip.foundation.core.declarative.orchestration.process.CompositeProcessOrchestrationInfo;
import one.x1f.sip.foundation.core.declarative.orchestration.process.ProcessOrchestrator;
import one.x1f.sip.foundation.core.declarative.orchestration.scenario.ScenarioOrchestrationInfo;
import one.x1f.sip.foundation.core.declarative.orchestration.scenario.ScenarioOrchestrator;
import one.x1f.sip.foundation.core.declarative.process.CompositeProcessBase;
import one.x1f.sip.foundation.core.declarative.scenario.IntegrationScenarioBase;
import org.apache.camel.builder.EndpointConsumerBuilder;
import org.apache.camel.builder.EndpointProducerBuilder;
import org.apache.camel.builder.endpoint.StaticEndpointBuilders;
import org.apache.camel.model.RouteDefinition;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.ComponentScan.Filter;

/**
 * Adapter for SIPX-428: a provider scenario whose orchestration calls a composite process, which
 * calls a consumer scenario that sets an aggregated response in its own orchestration. Provider and
 * consumer scenario have different response types.
 */
@SIPIntegrationAdapter
@ComponentScan(excludeFilters = @Filter(SIPIntegrationAdapter.class))
public class ProcessOrchestrationContextAdapter {

  public static final String PROVIDER_ENDPOINT = "sipx428-provider";
  private static final String GROUP_ID = "sipx428";

  public record ProviderResult(String value) {}

  public record ConsumerResult(String value) {}

  @IntegrationScenario(
      scenarioId = ProviderScenario.ID,
      requestModel = String.class,
      responseModel = ProviderResult.class)
  public class ProviderScenario extends IntegrationScenarioBase {

    public static final String ID = "sipx428ProviderScenario";

    @Override
    public Orchestrator<ScenarioOrchestrationInfo> getOrchestrator() {
      return ScenarioOrchestrator.forOrchestrationDslWithResponse(
          ProviderResult.class,
          dsl ->
              dsl.forAnyUnspecifiedScenarioProvider()
                  .callScenarioConsumer(ContextProcess.class)
                  .andNoResponseHandling());
    }
  }

  @IntegrationScenario(
      scenarioId = ConsumerScenario.ID,
      requestModel = String.class,
      responseModel = ConsumerResult.class)
  public class ConsumerScenario extends IntegrationScenarioBase {

    public static final String ID = "sipx428ConsumerScenario";

    @Override
    public Orchestrator<ScenarioOrchestrationInfo> getOrchestrator() {
      return ScenarioOrchestrator.forOrchestrationDslWithResponse(
          ConsumerResult.class,
          dsl ->
              dsl.forScenarioProviders(ContextProcess.class)
                  .callOutboundConnector(ConsumerOutConnector.class)
                  .andHandleResponse(
                      (latestResponse, context) ->
                          context.setAggregatedResponse(
                              new ConsumerResult("aggregated:" + latestResponse.value()),
                              Optional.empty())));
    }
  }

  @CompositeProcess(
      processId = ContextProcess.ID,
      provider = ProviderScenario.class,
      consumers = {ConsumerScenario.class})
  public class ContextProcess extends CompositeProcessBase {

    private static final String ID = "sipx428ContextProcess";

    @Override
    public Orchestrator<CompositeProcessOrchestrationInfo> getOrchestrator() {
      return ProcessOrchestrator.forOrchestrationDsl(
          dsl ->
              dsl.callConsumer(ConsumerScenario.class)
                  .withResponseHandling(
                      (latestResponse, context) ->
                          context.setProcessResponse(
                              new ProviderResult(
                                  "process:" + ((ConsumerResult) latestResponse).value()),
                              Optional.empty())));
    }
  }

  @InboundConnector(
      connectorId = ProviderInConnector.ID,
      connectorGroup = GROUP_ID,
      integrationScenario = ProviderScenario.ID,
      requestModel = String.class,
      responseModel = ProviderResult.class)
  public class ProviderInConnector extends GenericInboundConnectorBase {

    public static final String ID = "sipx428ProviderInConnector";

    @Override
    protected EndpointConsumerBuilder defineInitiatingEndpoint() {
      return StaticEndpointBuilders.direct(PROVIDER_ENDPOINT);
    }
  }

  @OutboundConnector(
      connectorId = ConsumerOutConnector.ID,
      connectorGroup = GROUP_ID,
      integrationScenario = ConsumerScenario.ID,
      requestModel = String.class,
      responseModel = ConsumerResult.class)
  public class ConsumerOutConnector extends GenericOutboundConnectorBase {

    public static final String ID = "sipx428ConsumerOutConnector";

    @Override
    protected EndpointProducerBuilder defineOutgoingEndpoint() {
      return StaticEndpointBuilders.log("sipx428ConsumerOutConnector").plain(true);
    }

    @ResponseExtension
    public void createConsumerResult(RouteDefinition routeDefinition) {
      routeDefinition.setBody(exchange -> new ConsumerResult("consumer"));
    }
  }
}
