package one.x1f.sip.foundation.testkit.workflow.thenphase.validator.impl.comparators;

import java.io.Serial;

/**
 * Thrown by a {@link StringComparator} if it can not handle the given content. The comparator is
 * then ignored for the validation.
 */
public class IncompatibleStringComparator extends RuntimeException {
  @Serial private static final long serialVersionUID = 1L;
}
