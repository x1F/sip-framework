/**
 * Orchestration of integration scenarios.
 *
 * <p>The orchestration of a scenario defines which consumers are called for a request from a
 * provider and how their responses are combined. Default orchestrators are provided by {@link
 * StandardScenarioOrchestrators}, custom ones are created via {@link ScenarioOrchestrator}. During
 * an integration call, the {@link ScenarioOrchestrationContext} gives access to the request and the
 * responses received so far.
 *
 * @see one.x1f.sip.foundation.core.declarative.orchestration.scenario.dsl
 */
package one.x1f.sip.foundation.core.declarative.orchestration.scenario;
