package one.x1f.sip.foundation.core.declarative.orchestration.process.dsl;

import java.util.ArrayList;
import java.util.List;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.experimental.Delegate;
import one.x1f.sip.foundation.core.declarative.orchestration.process.CompositeProcessStepIterations;
import one.x1f.sip.foundation.core.declarative.process.CompositeProcessDefinition;

/**
 * DSL class used for construction of for loop statements and ending them
 *
 * @param <R> DSL handle for the return DSL Verb/type.
 */
public final class CallForLoopStatement<R> extends ProcessDslBase<CallForLoopStatement<R>, R>
    implements CallableWithinProcessDefinition {

  @Getter(AccessLevel.PACKAGE)
  private final List<ProcessBranchStatements> loopProcess = new ArrayList<>();

  private final CompositeProcessDefinition processDefinition;

  CallForLoopStatement(R dslReturnDefinition, CompositeProcessDefinition compositeProcess) {
    super(dslReturnDefinition, compositeProcess);
    this.processDefinition = compositeProcess;
  }

  ProcessBranch<CallForLoopStatement<R>> forLoop(final CompositeProcessStepIterations interations) {
    final var branch = new ProcessBranchStatements(interations, new ArrayList<>());
    loopProcess.add(branch);
    return new ProcessBranch<>(branch.statements, self(), processDefinition);
  }

  R endLoop() {
    return getDslReturnDefinition();
  }

  /**
   * Holds the iterations expression and the statements of a for loop.
   *
   * <p><em>For internal use only</em>
   *
   * @param iterations Expression determining the number of iterations
   * @param statements Statements to be executed in each iteration
   */
  public record ProcessBranchStatements(
      CompositeProcessStepIterations iterations,
      List<CallableWithinProcessDefinition> statements) {}

  /**
   * DSL handle for the statements within a for loop. Consumers are called via {@link
   * #callConsumer(Class)}.
   *
   * @param <I> DSL handle that is returned when the loop is ended
   */
  public final class ProcessBranch<I> extends ProcessDslBase<ProcessBranch<I>, I>
      implements ProcessConsumerCalls<ProcessBranch<I>, I> {

    @Delegate private final ForProcessProvidersDelegate<ProcessBranch<I>, I> delegate;

    ProcessBranch(
        final List<CallableWithinProcessDefinition> statementsList,
        final I dslReturnDefinition,
        final CompositeProcessDefinition processDefinition) {
      super(dslReturnDefinition, processDefinition);
      delegate =
          new ForProcessProvidersDelegate<>(statementsList, self(), getDslReturnDefinition());
    }

    /**
     * End current for loop statement and return to previous process building DSL
     *
     * @return previous process building DSL
     */
    public R endForLoop() {
      return CallForLoopStatement.this.endLoop();
    }
  }
}
