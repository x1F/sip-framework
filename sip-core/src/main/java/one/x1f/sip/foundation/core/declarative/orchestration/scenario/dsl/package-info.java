/**
 * DSL for the orchestration of integration scenarios.
 *
 * <p>The DSL starts with {@link ScenarioOrchestrationDefinition}, which is provided by {@link
 * one.x1f.sip.foundation.core.declarative.orchestration.scenario.ScenarioOrchestrator}. For each
 * provider of the scenario, it defines which consumers are called, optionally within conditions or
 * loops, and how their responses are handled. Common conditions are available in {@link
 * ScenarioContextPredicates}.
 */
package one.x1f.sip.foundation.core.declarative.orchestration.scenario.dsl;
