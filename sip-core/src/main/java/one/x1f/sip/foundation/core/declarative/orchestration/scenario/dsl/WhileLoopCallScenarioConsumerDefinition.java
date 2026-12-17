package one.x1f.sip.foundation.core.declarative.orchestration.scenario.dsl;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.experimental.Delegate;
import one.x1f.sip.foundation.core.declarative.orchestration.scenario.ScenarioOrchestrationContext;
import one.x1f.sip.foundation.core.declarative.scenario.IntegrationScenarioDefinition;

/** Class specifying consumer calls that are executed in a while loop */
public final class WhileLoopCallScenarioConsumerDefinition<R, M>
    extends ScenarioDslDefinitionBase<WhileLoopCallScenarioConsumerDefinition<R, M>, R, M>
    implements CallableWithinProviderDefinition {

  @Getter(AccessLevel.PACKAGE)
  private final List<BranchStatements<M>> loopStatements = new ArrayList<>();

  WhileLoopCallScenarioConsumerDefinition(
      final R dslReturnDefinition, final IntegrationScenarioDefinition integrationScenario) {
    super(dslReturnDefinition, integrationScenario);
  }

  /**
   * Adds a loop body that is executed as long as the given predicate matches.
   *
   * @param predicate Predicate to test for execution of the loop body
   * @return The loop body
   */
  protected Branch<WhileLoopCallScenarioConsumerDefinition<R, M>> doWhile(
      final Predicate<ScenarioOrchestrationContext<M>> predicate) {
    final var branch = new BranchStatements<>(predicate, new ArrayList<>());
    loopStatements.add(branch);
    return new Branch<>(branch.statements, self(), getIntegrationScenario());
  }

  R endLoop() {
    return getDslReturnDefinition();
  }

  record BranchStatements<M>(
      Predicate<ScenarioOrchestrationContext<M>> predicate,
      List<CallableWithinProviderDefinition> statements) {}

  /**
   * Class representing the body of a while loop. Allows to add consumer-calls that are executed in
   * each iteration using the statements defined in {@link ScenarioConsumerCalls}.
   *
   * @param <I> DSL handle that is returned when the loop is ended
   */
  public final class Branch<I> extends ScenarioDslDefinitionBase<Branch<I>, I, M>
      implements ScenarioConsumerCalls<Branch<I>, I, M> {

    @Delegate private final ScenarioConsumerCallsDelegate<Branch<I>, I, M> delegate;

    Branch(
        final List<CallableWithinProviderDefinition> statementsList,
        final I dslReturnDefinition,
        final IntegrationScenarioDefinition integrationScenario) {
      super(dslReturnDefinition, integrationScenario);
      delegate =
          new ScenarioConsumerCallsDelegate<>(
              statementsList, self(), getDslReturnDefinition(), getIntegrationScenario());
    }

    /**
     * Adds another loop to this statement, which is executed after the previous one as long as the
     * given predicate matches.
     *
     * @param predicate Predicate to test for execution of the loop body
     * @return The loop body
     */
    protected Branch<WhileLoopCallScenarioConsumerDefinition<R, M>> doWhile(
        final Predicate<ScenarioOrchestrationContext<M>> predicate) {
      return WhileLoopCallScenarioConsumerDefinition.this.doWhile(predicate);
    }

    /**
     * Ends the loop and returns to the previous scope.
     *
     * @return Previous scope of the orchestration definition
     */
    public R endDoWhile() {
      return WhileLoopCallScenarioConsumerDefinition.this.endLoop();
    }
  }
}
