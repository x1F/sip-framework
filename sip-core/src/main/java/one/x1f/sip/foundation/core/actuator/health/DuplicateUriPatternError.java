package one.x1f.sip.foundation.core.actuator.health;

import java.io.Serial;
import one.x1f.sip.foundation.core.util.exception.SIPFrameworkException;

/**
 * Exception duplicated uri patterns (health indicator matchers) used in {@link HealthMonitorSetup}
 */
public class DuplicateUriPatternError extends SIPFrameworkException {
  @Serial private static final long serialVersionUID = 1L;

  /**
   * Creates new instance of DuplicateUriPatternError
   *
   * @param message message to be shown
   */
  public DuplicateUriPatternError(String message) {
    super(message);
  }

  @Override
  public synchronized Throwable fillInStackTrace() {
    return this;
  }
}
