package one.x1f.sip.foundation.core.util.exception;

import java.io.Serial;
import lombok.experimental.StandardException;

/** Exception which occurs when the model is invalid */
@StandardException
public class ModelValidationException extends SIPAdapterException {
  @Serial private static final long serialVersionUID = 1L;
}
