package one.x1f.sip.foundation.testkit.workflow.thenphase.validator.impl.comparators;

import one.x1f.sip.foundation.testkit.workflow.thenphase.validator.impl.CamelBodyValidator;

/**
 * SIP abstraction used by Test Kit. Used to implement different comparators in order to provide
 * more powerful body validation process. Any implementation of StringComparator should be
 * instantiated in {@link CamelBodyValidator} in order to take part in body validation process.
 */
public interface StringComparator {

  /**
   * Compares the expected with the actual body.
   *
   * @param expected Expected body
   * @param actual Actual body
   * @return Result of the comparison
   * @throws IncompatibleStringComparator if the comparator can not handle the given content, e.g.
   *     because it is not in the format the comparator expects
   */
  ComparatorResult compare(String expected, String actual);
}
