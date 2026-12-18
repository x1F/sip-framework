package one.x1f.sip.foundation.testkit.workflow.thenphase.validator.impl;

import static one.x1f.sip.foundation.testkit.util.TestKitHelper.EVAL_PREFIX;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.*;

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import one.x1f.sip.foundation.testkit.workflow.thenphase.result.ValidationResult;
import org.apache.camel.Exchange;
import org.apache.camel.Message;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class CamelHeaderValidatorTest {

  private static final String HEADER_VALUE = "value";
  private static final String HEADER_KEY = "key";

  CamelHeaderValidator headerValidator;
  Exchange result;
  Exchange expected;
  Map<String, Object> expectedHeaders;
  Map<String, Object> actualHeaders;

  @BeforeEach
  void setUp() {
    expectedHeaders = new HashMap<>();
    actualHeaders = new HashMap<>();
    expectedHeaders.put(HEADER_KEY, HEADER_VALUE);
    actualHeaders.put(HEADER_KEY, HEADER_VALUE);
    headerValidator = new CamelHeaderValidator();
    result = mock(Exchange.class, RETURNS_DEEP_STUBS);
    expected = mock(Exchange.class, RETURNS_DEEP_STUBS);
  }

  @Test
  void When_execute_With_Matching_Expect_Success() {
    Message resultMessage = mock(Message.class);
    Message expectedMessage = mock(Message.class);
    when(result.getMessage()).thenReturn(resultMessage);
    when(expected.getMessage()).thenReturn(expectedMessage);
    when(resultMessage.getHeader(HEADER_KEY)).thenReturn(HEADER_VALUE);
    when(resultMessage.getHeader(HEADER_KEY, String.class)).thenReturn(HEADER_VALUE);
    when(expectedMessage.getHeaders()).thenReturn(expectedHeaders);
    when(expectedMessage.getHeader(HEADER_KEY, String.class)).thenReturn(HEADER_VALUE);
    ValidationResult validationResultSuccessful =
        new ValidationResult(true, "Header 'key' matches");

    List<ValidationResult> validationResultSubject = headerValidator.execute(result, expected);

    assertThat(validationResultSubject).contains(validationResultSuccessful);
  }

  @Test
  void When_execute_With_NotMatching_Expect_Fail() {
    Message resultMessage = mock(Message.class);
    Message expectedMessage = mock(Message.class);
    when(result.getMessage()).thenReturn(resultMessage);
    when(expected.getMessage()).thenReturn(expectedMessage);
    when(resultMessage.getHeader(HEADER_KEY, String.class)).thenReturn("none");
    when(expectedMessage.getHeaders()).thenReturn(expectedHeaders);
    ValidationResult validationResult =
        new ValidationResult(false, "Header 'key' has no expected value");

    List<ValidationResult> validationResultSubject = headerValidator.execute(result, expected);

    assertThat(validationResultSubject).contains(validationResult);
  }

  @ParameterizedTest(name = "Actual header {0} validates as {1}")
  @CsvSource({"value, true", "other, false"})
  void When_execute_With_ScriptHeader_Expect_ScriptResult(
      String actualValue, boolean expectedSuccess) {
    String script = EVAL_PREFIX + "input === '" + HEADER_VALUE + "'";
    Message resultMessage = mock(Message.class);
    Message expectedMessage = mock(Message.class);
    when(result.getMessage()).thenReturn(resultMessage);
    when(expected.getMessage()).thenReturn(expectedMessage);
    when(expectedMessage.getHeaders()).thenReturn(Map.of(HEADER_KEY, script));
    when(expectedMessage.getHeader(HEADER_KEY, String.class)).thenReturn(script);
    when(resultMessage.getHeader(HEADER_KEY, String.class)).thenReturn(actualValue);

    List<ValidationResult> validationResultSubject = headerValidator.execute(result, expected);

    assertThat(validationResultSubject.get(0).isSuccess()).isEqualTo(expectedSuccess);
  }

  @Test
  void When_execute_With_FailingHeaderBeforePassingScriptHeader_Expect_Fail() {
    String script = EVAL_PREFIX + "input === 'other-value'";
    Map<String, Object> headers = new LinkedHashMap<>();
    headers.put(HEADER_KEY, HEADER_VALUE);
    headers.put("scriptKey", script);
    Message resultMessage = mock(Message.class);
    Message expectedMessage = mock(Message.class);
    when(result.getMessage()).thenReturn(resultMessage);
    when(expected.getMessage()).thenReturn(expectedMessage);
    when(expectedMessage.getHeaders()).thenReturn(headers);
    when(expectedMessage.getHeader(HEADER_KEY, String.class)).thenReturn(HEADER_VALUE);
    when(expectedMessage.getHeader("scriptKey", String.class)).thenReturn(script);
    when(resultMessage.getHeader(HEADER_KEY, String.class)).thenReturn("not matching");
    when(resultMessage.getHeader("scriptKey", String.class)).thenReturn("other-value");

    var validationResultSubject = headerValidator.execute(result, expected);

    assertThat(validationResultSubject)
        .contains(
            new ValidationResult(false, "Header 'key': 'not matching' does not match 'value'"))
        .contains(
            new ValidationResult(true, "Header 'scriptKey': Validation script returned true"));
  }

  @Test
  void When_execute_With_MissingExpectedHeaderValue_Expect_Fail() {
    Message resultMessage = mock(Message.class);
    Message expectedMessage = mock(Message.class);
    when(result.getMessage()).thenReturn(resultMessage);
    when(expected.getMessage()).thenReturn(expectedMessage);
    when(expectedMessage.getHeaders()).thenReturn(expectedHeaders);
    when(expectedMessage.getHeader(HEADER_KEY, String.class)).thenReturn(null);

    List<ValidationResult> validationResultSubject = headerValidator.execute(result, expected);

    assertThat(validationResultSubject)
        .contains(new ValidationResult(false, "Header 'key' has no expected value"));
  }

  @Test
  void When_isApplicable_Expect_Success() {
    when(expected.getMessage().getHeaders()).thenReturn(expectedHeaders);

    assertThat(headerValidator.isApplicable(result, expected)).isTrue();
  }

  @Test
  void When_isNotApplicable_Expect_Fail() {
    when(expected.getMessage().getHeaders()).thenReturn(new HashMap<>());

    assertThat(headerValidator.isApplicable(result, expected)).isFalse();
  }
}
