package one.x1f.sip.foundation.core.actuator.routes;

import java.io.Serial;

/** Exception thrown when operation is incompatible to ones in {@link RouteOperation} */
public class IncompatibleOperationException extends RuntimeException {
  @Serial private static final long serialVersionUID = 1L;

  /**
   * Creates new instance of IncompatibleOperationException
   *
   * @param message Exception message
   */
  public IncompatibleOperationException(String message) {
    super(message);
  }
}
