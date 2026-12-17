package one.x1f.sip.foundation.testkit;

import static org.assertj.core.api.AssertionsForClassTypes.assertThat;
import static org.assertj.core.api.Assumptions.assumeThat;

import lombok.Getter;
import one.x1f.sip.foundation.testkit.util.SIPBatchTestArgumentSource;
import one.x1f.sip.foundation.testkit.workflow.TestCase;
import one.x1f.sip.foundation.testkit.workflow.TestCaseCollector;
import one.x1f.sip.foundation.testkit.workflow.TestExecutionStatus;
import one.x1f.sip.foundation.testkit.workflow.TestRunner;
import one.x1f.sip.foundation.testkit.workflow.givenphase.ReportActivityProxyExtension;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.TestInstance;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ArgumentsSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

/**
 * JUnit entry point for running the test cases of the Test Kit.
 *
 * <p>Runs all test cases of the test case definition file as a parameterized batch test, one test
 * per test case. The file is configured via <code>sip.testkit.test-cases-path</code> and defaults
 * to <code>test-case-definition.yml</code> on the classpath.
 *
 * <p>To use it, create a test class in the adapter that extends this class. Test cases that don't
 * define any expectation are skipped.
 */
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
@SpringBootTest(
    properties = "sip.testkit.batch-test=true",
    webEnvironment = SpringBootTest.WebEnvironment.DEFINED_PORT)
@SuppressWarnings("java:S6813")
public abstract class SIPBatchTest {

  @Autowired @Getter private TestCaseCollector testCaseCollector;
  @Autowired private TestRunner testRunner;
  @Autowired private ReportActivityProxyExtension reportActivityProxyExtension;

  @BeforeAll
  void setup() {
    reportActivityProxyExtension.setTestCases(testCaseCollector.getTestCases());
  }

  @ArgumentsSource(SIPBatchTestArgumentSource.class)
  @DisplayName("Batch Tests")
  @ParameterizedTest(name = "{index}: {0}")
  void testCaseArguments(TestCase testCase) {
    assumeThat(isValid(testCase)).withFailMessage("No validation defined in then-expect").isTrue();
    assertThat(testRunner.run(testCase)).isTrue();
  }

  private boolean isValid(TestCase testCase) {
    TestExecutionStatus testExecutionStatus = testCase.getTestExecutionStatus();
    return !testExecutionStatus.getMockReports().isEmpty()
        || testExecutionStatus.getAdapterReport().getExpectedResponse() != null;
  }
}
