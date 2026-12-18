package one.x1f.sip.foundation.testkit.workflow.thenphase.validator.impl;

import static one.x1f.sip.foundation.testkit.util.TestKitHelper.EVAL_PREFIX;
import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import one.x1f.sip.foundation.testkit.workflow.thenphase.result.ValidationResult;
import org.apache.camel.CamelContext;
import org.apache.camel.Exchange;
import org.apache.camel.impl.DefaultCamelContext;
import org.apache.camel.support.DefaultExchange;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class CamelBodyScriptValidatorTest {

  private static final String SCRIPT = EVAL_PREFIX + "input === 'expected'";

  private CamelBodyScriptValidator subject;
  private CamelContext camelContext;

  @BeforeEach
  void setUp() {
    subject = new CamelBodyScriptValidator();
    camelContext = new DefaultCamelContext();
  }

  @Test
  void When_isApplicable_With_ScriptBody_Expect_True() {
    assertThat(subject.isApplicable(exchangeWithBody("actual"), exchangeWithBody(SCRIPT))).isTrue();
  }

  @Test
  void When_isApplicable_With_PlainBody_Expect_False() {
    assertThat(subject.isApplicable(exchangeWithBody("actual"), exchangeWithBody("expected")))
        .isFalse();
  }

  @Test
  void When_isApplicable_With_NoBody_Expect_False() {
    assertThat(subject.isApplicable(exchangeWithBody("actual"), exchangeWithBody(null))).isFalse();
  }

  @Test
  void When_isApplicable_With_NoExpectedResponse_Expect_False() {
    assertThat(subject.isApplicable(exchangeWithBody("actual"), null)).isFalse();
  }

  @ParameterizedTest(name = "Actual body {0} validates as {1}")
  @CsvSource({"expected, true", "other, false"})
  void When_execute_With_ScriptBody_Expect_ScriptResult(String actualBody, boolean expected) {
    List<ValidationResult> result =
        subject.execute(exchangeWithBody(actualBody), exchangeWithBody(SCRIPT));

    assertThat(result.get(0).isSuccess()).isEqualTo(expected);
  }

  private Exchange exchangeWithBody(String body) {
    Exchange exchange = new DefaultExchange(camelContext);
    exchange.getMessage().setBody(body);
    return exchange;
  }
}
