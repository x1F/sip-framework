package one.x1f.sip.foundation.core.declarative.orchestration.scenario.dsl;

import java.util.Objects;
import java.util.Set;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import one.x1f.sip.foundation.core.declarative.orchestration.process.routebuilding.ScenarioStepIterations;
import one.x1f.sip.foundation.core.declarative.orchestration.scenario.ScenarioOrchestrationContext;
import one.x1f.sip.foundation.core.declarative.orchestration.scenario.ScenarioOrchestrationHelper;
import one.x1f.sip.foundation.core.declarative.orchestration.scenario.ScenarioOrchestrationInfo;
import one.x1f.sip.foundation.core.declarative.scenario.IntegrationScenarioConsumerDefinition;
import one.x1f.sip.foundation.core.util.exception.SIPFrameworkInitializationException;
import org.apache.camel.Exchange;
import org.apache.camel.Handler;
import org.apache.camel.model.ProcessorDefinition;
import org.apache.camel.support.ExpressionAdapter;

@SuppressWarnings("rawtypes")
@Slf4j
final class RouteGeneratorForForLoopCallScenarioConsumerDefinition<M> extends RouteGeneratorBase {
  private final ForLoopCallScenarioConsumerDefinition<?, M> loopDefinition;

  private final Set<IntegrationScenarioConsumerDefinition> overallUnhandledConsumers;

  RouteGeneratorForForLoopCallScenarioConsumerDefinition(
      final ScenarioOrchestrationInfo orchestrationInfo,
      final ForLoopCallScenarioConsumerDefinition<?, M> loopDefinition,
      final Set<IntegrationScenarioConsumerDefinition> overallUnhandledConsumers) {
    super(orchestrationInfo);
    this.loopDefinition = loopDefinition;
    this.overallUnhandledConsumers = overallUnhandledConsumers;
  }

  <T extends ProcessorDefinition<T>> void generateRoute(final T routeDefinition) {
    if (loopDefinition.getLoopStatements().isEmpty()) {
      throw SIPFrameworkInitializationException.init(
          "Empty forLoop statement attached in orchestration for integration-scenario %s",
          getIntegrationScenarioId());
    }

    loopDefinition
        .getLoopStatements()
        .forEach(
            withCounter(
                (i, branchStatements) -> {
                  if (branchStatements.statements().isEmpty()) {
                    log.warn(
                        "Orchestration for integration-scenario {} contains a forLoop-statement that does not specify any actions in branch #{}",
                        getIntegrationScenarioId(),
                        i + 1);
                  }

                  final var loopDef =
                      routeDefinition.loop(
                          new ForLoopIterationsExpression<>(branchStatements.predicate()));
                  branchStatements
                      .statements()
                      .forEach(statement -> buildRouteForStatement(loopDef, statement));
                  loopDef.end();
                }));
  }

  private static <T> Consumer<T> withCounter(BiConsumer<Integer, T> consumer) {
    AtomicInteger counter = new AtomicInteger(0);
    return item -> consumer.accept(counter.getAndIncrement(), item);
  }

  @RequiredArgsConstructor
  static class ForLoopIterationsExpression<M> extends ExpressionAdapter {
    private final ScenarioStepIterations<M> predicate;

    @Override
    public Object evaluate(Exchange exchange) {
      return handleIterations(exchange, predicate);
    }

    private int handleIterations(
        final Exchange exchange, final ScenarioStepIterations<M> iterations) {
      return new IterationsHandler<>(iterations).executeIterations(exchange);
    }
  }

  @RequiredArgsConstructor(access = AccessLevel.PRIVATE)
  static class IterationsHandler<M> {
    private final ScenarioStepIterations<M> iterations;

    @Handler
    public int executeIterations(final Exchange exchange) {
      final ScenarioOrchestrationContext<M> context = retrieveOrchestrationContext(exchange);
      return iterations.determineIterations(context);
    }

    @SuppressWarnings("unchecked") // the exchange property holds the context of this scenario
    private ScenarioOrchestrationContext<M> retrieveOrchestrationContext(final Exchange exchange) {
      final var context =
          Objects.requireNonNull(
              exchange.getProperty(
                  ScenarioOrchestrationContext.PROPERTY_NAME, ScenarioOrchestrationContext.class),
              "Orchestration context for scenario-orchestration could not be retrieved from exchange");
      ScenarioOrchestrationHelper.setExchangeInContext(context, exchange);
      return context;
    }
  }

  @SuppressWarnings("unchecked")
  private <T extends ProcessorDefinition<T>> void buildRouteForStatement(
      final T routeDefinition, final CallableWithinProviderDefinition statement) {
    if (statement instanceof CallScenarioConsumerBaseDefinition callDef) {
      new RouteGeneratorForCallScenarioConsumerDefinition<>(
              getOrchestrationInfo(), callDef, overallUnhandledConsumers)
          .generateRoute(routeDefinition);
    } else {
      throw SIPFrameworkInitializationException.init(
          "Unhandled statement type '%s' used in forLoop-branch of orchestration for integration-scenario %s",
          statement.getClass().getName(), getIntegrationScenarioId());
    }
  }
}
