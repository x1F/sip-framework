package one.x1f.sip.foundation.core.declarative.orchestration.process.dsl;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.experimental.Delegate;
import one.x1f.sip.foundation.core.declarative.orchestration.common.dsl.StepResultCloner;
import one.x1f.sip.foundation.core.declarative.orchestration.process.CompositeProcessStepConditional;
import one.x1f.sip.foundation.core.declarative.process.CompositeProcessDefinition;

/**
 * DSL class used for construction while loop statements
 *
 * @param <R> DSL handle for the return DSL Verb/type.
 */
public final class CallWhileLoopStatement<R> extends ProcessDslBase<CallWhileLoopStatement<R>, R>
    implements CallableWithinProcessDefinition {

  @Getter(AccessLevel.PACKAGE)
  private List<ProcessBranchStatements> loopProcess = new ArrayList<>();

  private final CompositeProcessDefinition processDefinition;

  @Getter(AccessLevel.PACKAGE)
  private Optional<StepResultCloner<Object>> stepResultCloner = Optional.empty();

  CallWhileLoopStatement(R dslReturnDefinition, CompositeProcessDefinition compositeProcess) {
    super(dslReturnDefinition, compositeProcess);
    this.processDefinition = compositeProcess;
  }

  ProcessBranch<CallWhileLoopStatement<R>> doWhile(
      final CompositeProcessStepConditional predicate) {
    final var branch = new ProcessBranchStatements(predicate, new ArrayList<>());
    loopProcess.add(branch);
    return new ProcessBranch<>(branch.statements, self(), processDefinition);
  }

  R endLoop() {
    return getDslReturnDefinition();
  }

  /**
   * Holds the loop condition and the statements of a while loop.
   *
   * <p><em>For internal use only</em>
   *
   * @param predicate Condition that is checked to decide whether to continue the loop
   * @param statements Statements to be executed in each iteration
   */
  public record ProcessBranchStatements(
      CompositeProcessStepConditional predicate,
      List<CallableWithinProcessDefinition> statements) {}

  /**
   * DSL handle for the statements within a while loop. Consumers are called via {@link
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
     * Ends current loop and returns to previous process building DSL
     *
     * @return previous process building DSL
     */
    public R endDoWhile() {
      return CallWhileLoopStatement.this.endLoop();
    }
  }
}
