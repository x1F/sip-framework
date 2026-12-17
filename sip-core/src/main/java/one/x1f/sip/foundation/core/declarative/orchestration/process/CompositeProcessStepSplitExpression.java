package one.x1f.sip.foundation.core.declarative.orchestration.process;

import java.util.Collection;

/**
 * Interface to determine the collection to split from the orchestration context.
 *
 * <p>Used by split statements of a composite process orchestration. Each element of the returned
 * collection is processed separately and is placed as the request on the consumer calls of the
 * split branch, unless a request preparation is defined for the call.
 *
 * @param <T> Type of the elements of the collection
 */
@FunctionalInterface
public interface CompositeProcessStepSplitExpression<T> {

  /**
   * @param context Orchestration context from which the collection will be determined
   * @return Collection whose elements are processed one by one in the split branch
   */
  Collection<T> determinePayload(CompositeProcessOrchestrationContext context);
}
