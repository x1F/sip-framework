package one.x1f.sip.foundation.core.declarative.orchestration.scenario.dsl;

import java.util.ArrayList;
import java.util.List;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.experimental.Delegate;
import one.x1f.sip.foundation.core.declarative.orchestration.process.routebuilding.ScenarioStepIterations;
import one.x1f.sip.foundation.core.declarative.scenario.IntegrationScenarioDefinition;

/** Class specifying consumer calls that are executed in a for loop */
public final class ForLoopCallScenarioConsumerDefinition<R, M>
    extends ScenarioDslDefinitionBase<ForLoopCallScenarioConsumerDefinition<R, M>, R, M>
    implements CallableWithinProviderDefinition {

  @Getter(AccessLevel.PACKAGE)
  private final List<BranchStatements<M>> loopStatements = new ArrayList<>();

  ForLoopCallScenarioConsumerDefinition(
      final R dslReturnDefinition, final IntegrationScenarioDefinition integrationScenario) {
    super(dslReturnDefinition, integrationScenario);
  }

  Branch<ForLoopCallScenarioConsumerDefinition<R, M>> forLoop(
      final ScenarioStepIterations<M> predicate) {
    final var branch = new BranchStatements<>(predicate, new ArrayList<>());
    loopStatements.add(branch);
    return new Branch<>(branch.statements, self(), getIntegrationScenario());
  }

  R endLoop() {
    return getDslReturnDefinition();
  }

  record BranchStatements<M>(
      ScenarioStepIterations<M> predicate, List<CallableWithinProviderDefinition> statements) {}

  /**
   * Class representing the body of a for loop. Allows to add consumer-calls that are executed in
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
     * Ends the loop and returns to the previous scope.
     *
     * @return Previous scope of the orchestration definition
     */
    public R endForLoop() {
      return ForLoopCallScenarioConsumerDefinition.this.endLoop();
    }
  }
}
