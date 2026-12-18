package one.x1f.sip.foundation.testkit.workflow.thenphase.validator.impl;

import static one.x1f.sip.foundation.testkit.util.TestKitHelper.*;
import static org.apache.camel.support.MessageHelper.extractBodyAsString;
import static org.apache.camel.support.MessageHelper.resetStreamCache;

import java.util.List;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import one.x1f.sip.foundation.testkit.workflow.thenphase.result.ValidationResult;
import one.x1f.sip.foundation.testkit.workflow.thenphase.validator.ExchangeValidator;
import org.apache.camel.Exchange;
import org.springframework.stereotype.Component;

/**
 * Validator for the body of a message in Camel using a JavaScript expression.
 *
 * <p>Applicable if the expected body starts with {@link
 * one.x1f.sip.foundation.testkit.util.TestKitHelper#EVAL_PREFIX}. The rest of the expected body is
 * evaluated as JavaScript, with the actual body bound as <code>input</code>.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class CamelBodyScriptValidator implements ExchangeValidator {
  /**
   * Validates the actual body with the script from the expected body
   *
   * @param actualResult Result of test execution
   * @param expectedResponse Expected result of test execution
   * @return {@link ValidationResult}
   */
  @Override
  public List<ValidationResult> execute(Exchange actualResult, Exchange expectedResponse) {
    resetStreamCache(actualResult.getMessage());
    String expected = extractBodyAsString(expectedResponse.getMessage());
    String actual = extractBodyAsString(actualResult.getMessage());
    return List.of(evaluateValidationScript(expected.substring(EVAL_PREFIX.length()), actual));
  }

  @Override
  public boolean isApplicable(Exchange executionResult, Exchange expectedResponse) {
    if (expectedResponse == null) return false;
    String bodyAsString = extractBodyAsString(expectedResponse.getMessage());
    return bodyAsString != null && bodyAsString.startsWith(EVAL_PREFIX);
  }
}
