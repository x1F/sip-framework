package one.x1f.sip.foundation.core.declarative;

import static org.assertj.core.api.Assertions.assertThat;

import one.x1f.sip.foundation.core.apps.declarative.RestParamMappingAdapter;
import org.apache.camel.EndpointInject;
import org.apache.camel.component.mock.MockEndpoint;
import org.apache.camel.test.spring.junit5.CamelSpringBootTest;
import org.apache.camel.test.spring.junit5.DisableJmx;
import org.apache.camel.test.spring.junit5.MockEndpoints;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.resttestclient.autoconfigure.AutoConfigureRestTestClient;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.web.servlet.client.RestTestClient;

@AutoConfigureRestTestClient
@CamelSpringBootTest
@SpringBootTest(
    classes = {RestParamMappingAdapter.class},
    properties = {"camel.rest.binding-mode=auto", "camel.openapi.enabled=false"},
    webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@DisableJmx(false)
@MockEndpoints("log:message*")
@DirtiesContext
class RestParamMappingTest {

  @EndpointInject("mock:log:message")
  private MockEndpoint mockedLogger;

  @Autowired private RestTestClient restTestClient;

  @LocalServerPort private int localServerPort;

  @BeforeEach
  void setup() {
    mockedLogger.reset();
  }

  @Test
  void GIVEN_valid_request_WHEN_calling_rest_with_param_mappings_VERIFY_result_object_is_mapped() {

    final var response =
        restTestClient
            .get()
            .uri("/adapter/mapper/42/test?query=query-test")
            .exchange()
            .expectStatus()
            .is2xxSuccessful()
            .expectBody(RestParamMappingAdapter.RestMappedData.class)
            .returnResult()
            .getResponseBody();

    assertThat(response).isNotNull();
    assertThat(response.getPathParamFirst()).isEqualTo(42);
    assertThat(response.getPathParamSecond()).isEqualTo("test");
    assertThat(response.getQueryParam()).isEqualTo("query-test");
    assertThat(response.getBody()).isBlank();
  }

  @Test
  void GIVEN_invalid_request_WHEN_calling_rest_with_param_mappings_VERIFY_exception_is_triggered() {
    restTestClient
        .get()
        .uri("/adapter/mapper/shouldBeANumber/test?query=query-test")
        .exchange()
        .expectStatus()
        .is5xxServerError();
  }
}
