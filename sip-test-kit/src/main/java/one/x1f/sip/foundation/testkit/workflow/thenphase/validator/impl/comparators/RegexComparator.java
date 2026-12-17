package one.x1f.sip.foundation.testkit.workflow.thenphase.validator.impl.comparators;

import one.x1f.sip.foundation.testkit.util.RegexUtil;
import org.springframework.stereotype.Component;

/**
 * {@link StringComparator} that interprets the expected body as regular expression and checks if it
 * is found in the actual body.
 */
@Component
public class RegexComparator implements StringComparator {
  @Override
  public ComparatorResult compare(String expected, String actual) {
    boolean matches = RegexUtil.compare(expected, actual);
    return new ComparatorResult(matches, null);
  }
}
