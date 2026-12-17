package one.x1f.sip.foundation.core.declarative.orchestration.scenario.dsl;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;

import one.x1f.sip.foundation.core.declarative.annotation.IntegrationScenario;
import one.x1f.sip.foundation.core.declarative.connector.GenericOutboundConnectorBase;
import one.x1f.sip.foundation.core.declarative.scenario.IntegrationScenarioBase;
import one.x1f.sip.foundation.core.util.exception.SIPFrameworkInitializationException;
import org.junit.jupiter.api.Test;

@SuppressWarnings({"rawtypes", "unchecked"}) // generic framework types used raw or mocked in tests
class ScenarioConsumerCallsDelegateTest {

  @IntegrationScenario(scenarioId = "test", requestModel = String.class)
  class TestScenario extends IntegrationScenarioBase {}

  @Test
  void
      When_NoResponseInScenario_With_ResponseHandlerInOrchestration_Then_ThrowInitializationException() {
    var s =
        new CallScenarioConsumerBaseNoResponseDefinition(
            mock(), new TestScenario(), GenericOutboundConnectorBase.class);

    assertThatThrownBy(() -> s.andHandleResponse((a, b) -> {}))
        .isInstanceOf(SIPFrameworkInitializationException.class)
        .hasMessageContaining(
            "Integration Scenario test does not have a response model defined, using response handler is not intended.");
  }

  @Test
  void
      When_NoResponseInScenario_With_AggregationInOrchestration_Then_ThrowInitializationException() {
    var s =
        new CallScenarioConsumerBaseNoResponseDefinition(
            mock(), new TestScenario(), GenericOutboundConnectorBase.class);

    assertThatThrownBy(() -> s.andAggregateResponse((a, b) -> a))
        .isInstanceOf(SIPFrameworkInitializationException.class)
        .hasMessageContaining(
            "Integration Scenario test does not have a response model defined, using aggregate response is not intended.");
  }
}
