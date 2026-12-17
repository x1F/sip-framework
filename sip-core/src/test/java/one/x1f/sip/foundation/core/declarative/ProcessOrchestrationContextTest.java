package one.x1f.sip.foundation.core.declarative;

import static org.assertj.core.api.Assertions.assertThat;

import one.x1f.sip.foundation.core.apps.declarative.ProcessOrchestrationContextAdapter;
import one.x1f.sip.foundation.core.apps.declarative.ProcessOrchestrationContextAdapter.ProviderResult;
import org.apache.camel.FluentProducerTemplate;
import org.apache.camel.test.spring.junit5.CamelSpringBootTest;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.annotation.DirtiesContext;

/**
 * SIPX-428: the orchestration context of a consumer scenario that a composite process calls must
 * not leak into the orchestration of the provider scenario.
 */
@CamelSpringBootTest
@SpringBootTest(classes = {ProcessOrchestrationContextAdapter.class})
@DirtiesContext
class ProcessOrchestrationContextTest {

  @Autowired private FluentProducerTemplate template;

  @Test
  void WHEN_consumerScenarioSetsAggregatedResponse_THEN_providerReturnsProcessResponse() {
    // act
    Object response =
        template
            .to("direct:" + ProcessOrchestrationContextAdapter.PROVIDER_ENDPOINT)
            .withBody("request")
            .request();

    // assert: without restoring the provider's context, the consumer scenario's aggregated
    // response (a ConsumerResult) is returned instead of the process response
    assertThat(response).isEqualTo(new ProviderResult("process:aggregated:consumer"));
  }
}
