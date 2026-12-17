package one.x1f.sip.foundation.core.declarative;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import one.x1f.sip.foundation.core.apps.declarative.HeaderCleanupAdapter;
import org.apache.camel.EndpointInject;
import org.apache.camel.component.mock.MockEndpoint;
import org.apache.camel.test.spring.junit5.CamelSpringBootTest;
import org.apache.camel.test.spring.junit5.DisableJmx;
import org.apache.camel.test.spring.junit5.MockEndpoints;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.resttestclient.autoconfigure.AutoConfigureRestTestClient;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.http.HttpHeaders;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.web.servlet.client.RestTestClient;

@AutoConfigureRestTestClient
@CamelSpringBootTest
@SpringBootTest(
    classes = {HeaderCleanupAdapter.class},
    properties = {"camel.rest.binding-mode=auto", "camel.openapi.enabled=false"},
    webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@DisableJmx(false)
@MockEndpoints("stub:*")
@DirtiesContext
class HeaderCleanupTest {

  @Autowired private RestTestClient restTestClient;

  @EndpointInject("mock:stub:http://somehost.here/header-test")
  private MockEndpoint mockedOutbound;

  @LocalServerPort private int localServerPort;

  @Test
  void
      GIVEN_request_with_headers_WHEN_calling_connector_with_header_cleaning_VERIFY_headers_are_reinstated()
          throws InterruptedException {

    HttpHeaders headers = new HttpHeaders();
    headers.add("firstHeader", "first");
    headers.add("secondHeader", "second");
    headers.add("secondary", "third");
    headers.add("firstHiddenKey", "hidden1");
    headers.add("secondHiddenKey", "hidden2");

    mockedOutbound.whenAnyExchangeReceived(
        exchange -> {
          assertThat(exchange.getMessage().getHeaders()).doesNotContainKey("firstHeader");
          assertThat(exchange.getMessage().getHeaders()).doesNotContainKey("firstHiddenKey");
          assertThat(exchange.getMessage().getHeaders()).containsEntry("secondHeader", "second");
          assertThat(exchange.getMessage().getHeaders()).containsEntry("secondary", "third");
          assertThat(exchange.getMessage().getHeaders())
              .containsEntry("secondHiddenKey", "hidden2");
          exchange.getMessage().setHeader("firstHeader", "firstModified");
        });

    final var responseHeaders =
        restTestClient
            .get()
            .uri("/adapter/test")
            .headers(requestHeaders -> requestHeaders.addAll(headers))
            .exchange()
            .expectStatus()
            .is2xxSuccessful()
            .returnResult()
            .getResponseHeaders();

    assertThat(responseHeaders.get("firstHeader")).isEqualTo(List.of("firstModified"));
    assertThat(responseHeaders.get("secondHeader")).isEqualTo(List.of("second"));
    assertThat(responseHeaders.get("secondary")).isEqualTo(List.of("third"));
    assertThat(responseHeaders.get("firstHiddenKey")).isEqualTo(List.of("hidden1"));
    assertThat(responseHeaders.get("secondHiddenKey")).isEqualTo(List.of("hidden2"));

    mockedOutbound.assertIsSatisfied();
  }
}
