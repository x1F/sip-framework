package one.x1f.sip.foundation.core.util.exception;

import java.io.Serial;
import lombok.experimental.StandardException;

/** Base exception class for exception that are thrown by the adapter */
@StandardException
public class SIPAdapterException extends RuntimeException {
  @Serial private static final long serialVersionUID = 1L;
}
