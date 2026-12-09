package one.x1f.sip.foundation.core.declarative;

import static org.apache.camel.builder.endpoint.StaticEndpointBuilders.direct;
import static org.assertj.core.api.Assertions.assertThat;

import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.AppenderBase;
import java.time.Duration;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;
import one.x1f.sip.foundation.core.apps.declarative.CDMValidationAdapter;
import one.x1f.sip.foundation.core.apps.declarative.CDMValidationAdapter.CDMRequest;
import one.x1f.sip.foundation.core.apps.declarative.CDMValidationAdapter.CDMResponse;
import org.apache.camel.Exchange;
import org.apache.camel.FluentProducerTemplate;
import org.apache.camel.test.spring.junit5.CamelSpringBootTest;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

@CamelSpringBootTest
@SpringBootTest(classes = CDMValidationAdapter.class)
class CDMValidationTest {

  private static final Duration LOG_WAIT_TIME = Duration.ofMillis(250);

  @Autowired
  private FluentProducerTemplate template;

  private Logger rootLogger;
  private CapturingLogAppender logAppender;

  @BeforeEach
  void setUp() {
    rootLogger = (Logger) LoggerFactory.getLogger(org.slf4j.Logger.ROOT_LOGGER_NAME);

    logAppender = new CapturingLogAppender();
    logAppender.start();

    rootLogger.addAppender(logAppender);
  }

  @AfterEach
  void tearDown() {
    if (rootLogger != null && logAppender != null) {
      rootLogger.detachAppender(logAppender);
      logAppender.stop();
    }
  }

  @Test
  void when_CDMIsValid_then_ResponseIsReturned() {
    CDMRequest request = new CDMRequest(1000);
    CDMResponse expectedResponse = new CDMResponse("ID: 1000");

    Exchange target =
        template
            .withBody(request)
            .to(direct("cdm-validator"))
            .send();

    assertThat(target.getException()).isNull();
    assertThat(target.getMessage().getBody()).isEqualTo(expectedResponse);
  }

  @Test
  void when_CDMRequestIsNotValid_then_DataTypeMismatchIsLogged() throws InterruptedException {
    String expectedLogMessage =
        "Data type mismatch in Connector 'in-CDMValidation-SIP1'. Message Type was 'java.lang.String', but the integration scenario 'CDMValidation' requires Type '" + CDMRequest.class.getName() + "'";

    template
        .withBody("String")
        .to(direct("cdm-validator"))
        .asyncSend();

    assertThat(logAppender.awaitMessageContaining(expectedLogMessage, LOG_WAIT_TIME))
        .as("Die erwartete Validierungsfehlermeldung muss geloggt werden")
        .isTrue();
  }

  @Test
  void when_CDMResponseIsNotValid_then_DataTypeMismatchIsLogged() throws InterruptedException {
    String expectedLogMessage = "Data type mismatch in Connector 'out-CDMValidation-SIP2'. Message Type was 'java.lang.String', but the integration scenario 'CDMValidation' requires Type '" + CDMResponse.class.getName() + "'";

    template
        .withBody(new CDMRequest(1001))
        .to(direct("cdm-validator"))
        .asyncSend();

    assertThat(logAppender.awaitMessageContaining(expectedLogMessage, LOG_WAIT_TIME))
        .as("Die erwartete Validierungsfehlermeldung muss geloggt werden")
        .isTrue();
  }

  private static final class CapturingLogAppender extends AppenderBase<ILoggingEvent> {

    private final LinkedBlockingQueue<ILoggingEvent> events = new LinkedBlockingQueue<>();

    @Override
    protected void append(ILoggingEvent event) {
      events.offer(event);
    }

    boolean awaitMessageContaining(String expectedMessage, Duration timeout)
        throws InterruptedException {

      long deadline = System.nanoTime() + timeout.toNanos();

      while (System.nanoTime() < deadline) {
        long remainingNanos = deadline - System.nanoTime();

        ILoggingEvent event =
            events.poll(Math.max(remainingNanos, 0), TimeUnit.NANOSECONDS);

        if (event == null) {
          return false;
        }

        if (event.getFormattedMessage().contains(expectedMessage)) {
          return true;
        }
      }

      return false;
    }
  }
}