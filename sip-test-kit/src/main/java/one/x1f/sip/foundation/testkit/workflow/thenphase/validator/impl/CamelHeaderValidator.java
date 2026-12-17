package one.x1f.sip.foundation.testkit.workflow.thenphase.validator.impl;

import static one.x1f.sip.foundation.testkit.util.TestKitHelper.EVAL_PREFIX;
import static one.x1f.sip.foundation.testkit.util.TestKitHelper.evaluateValidationScript;

import java.util.ArrayList;
import java.util.List;
import lombok.AllArgsConstructor;
import one.x1f.sip.foundation.testkit.util.RegexUtil;
import one.x1f.sip.foundation.testkit.workflow.thenphase.result.ValidationResult;
import one.x1f.sip.foundation.testkit.workflow.thenphase.validator.ExchangeValidator;
import org.apache.camel.Exchange;
import org.springframework.stereotype.Component;

/** Validator for headers of a request in Camel */
@Component
@AllArgsConstructor
public class CamelHeaderValidator implements ExchangeValidator {

  public static final String HEADER_MESSAGE_PREFIX = "Header '";

  /**
   * Invokes compare header content
   *
   * @param executionResult Result of test execution
   * @param expectedResponse Expected result of test execution
   * @return {@link ValidationResult}
   */
  @Override
  public List<ValidationResult> execute(Exchange executionResult, Exchange expectedResponse) {
    List<ValidationResult> results = new ArrayList<>();

    for (String key : expectedResponse.getMessage().getHeaders().keySet()) {
      String expectedHeaderValue = expectedResponse.getMessage().getHeader(key, String.class);
      String actualHeaderValue = executionResult.getMessage().getHeader(key, String.class);
      results.add(validateHeader(key, expectedHeaderValue, actualHeaderValue));
    }

    return results;
  }

  private static ValidationResult validateHeader(String key, String expected, String actual) {
    if (expected == null) {
      return new ValidationResult(false, HEADER_MESSAGE_PREFIX + key + "' has no expected value");
    }
    if (expected.startsWith(EVAL_PREFIX)) {
      ValidationResult scriptResult =
          evaluateValidationScript(expected.substring(EVAL_PREFIX.length()), actual);
      return new ValidationResult(
          scriptResult.isSuccess(),
          HEADER_MESSAGE_PREFIX + key + "': " + scriptResult.getMessage());
    }
    if (RegexUtil.compare(expected, actual)) {
      return new ValidationResult(true, HEADER_MESSAGE_PREFIX + key + "' matches");
    }
    if (actual == null) {
      return new ValidationResult(
          false, HEADER_MESSAGE_PREFIX + key + "' is missing, expected '" + expected + "'");
    }
    return new ValidationResult(
        false,
        HEADER_MESSAGE_PREFIX + key + "': '" + actual + "' does not match '" + expected + "'");
  }

  @Override
  public boolean isApplicable(Exchange executionResult, Exchange expectedResponse) {
    return expectedResponse != null && !expectedResponse.getMessage().getHeaders().isEmpty();
  }
}
