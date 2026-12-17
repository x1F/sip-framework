package one.x1f.sip.foundation.testkit.workflow.thenphase.validator.impl.comparators;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
/** Result of a {@link StringComparator} */
public class ComparatorResult {

  /** Whether the comparison was successful, <code>null</code> if no comparison took place */
  private Boolean status;

  /** Optional description of the difference if the comparison failed */
  private String failureDescription;
}
