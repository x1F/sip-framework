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

  /**
   * Invokes compare header content
   *
   * @param executionResult Result of test execution
   * @param expectedResponse Expected result of test execution
   * @return {@link ValidationResult}
   */
  @Override
  public ValidationResult execute(Exchange executionResult, Exchange expectedResponse) {
    int passed = 0;
    List<String> failedHeaders = new ArrayList<>();

    for (String key : expectedResponse.getMessage().getHeaders().keySet()) {
      String expectedHeaderValue = expectedResponse.getMessage().getHeader(key, String.class);
      String actualHeaderValue = executionResult.getMessage().getHeader(key, String.class);

      boolean headerPassed;
      if (expectedHeaderValue == null) {
        headerPassed = false;
      } else if (expectedHeaderValue.startsWith(EVAL_PREFIX)) {
        headerPassed =
            evaluateValidationScript(
                    expectedHeaderValue.substring(EVAL_PREFIX.length()), actualHeaderValue)
                .isSuccess();
      } else {
        headerPassed = RegexUtil.compare(expectedHeaderValue, actualHeaderValue);
      }

      if (headerPassed) {
        passed++;
      } else {
        failedHeaders.add(key);
      }
    }

    boolean success = failedHeaders.isEmpty();
    String message =
        String.format(
            "Header validation %s: %d passed, %d failed",
            success ? "successful" : "unsuccessful", passed, failedHeaders.size());
    return new ValidationResult(success, message);
  }

  @Override
  public boolean isApplicable(Exchange executionResult, Exchange expectedResponse) {
    return expectedResponse != null && !expectedResponse.getMessage().getHeaders().isEmpty();
  }
}
