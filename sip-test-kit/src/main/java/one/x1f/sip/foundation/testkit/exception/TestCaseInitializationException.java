package one.x1f.sip.foundation.testkit.exception;

import java.io.Serial;
import lombok.extern.slf4j.Slf4j;
import one.x1f.sip.foundation.testkit.workflow.TestCase;

/** General exception for {@link TestCase} initialization */
@Slf4j
public class TestCaseInitializationException extends RuntimeException {
  @Serial private static final long serialVersionUID = 1L;

  /**
   * Defines exception message and type of exception
   *
   * @param message exception message
   * @param exceptionType type of exception {@link ExceptionType}
   */
  public TestCaseInitializationException(String message, ExceptionType exceptionType) {
    super("Error occurred while initializing " + exceptionType + ", message received: " + message);
  }
}
