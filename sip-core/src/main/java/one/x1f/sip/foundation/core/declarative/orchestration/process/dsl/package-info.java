/**
 * DSL for the orchestration of composite processes.
 *
 * <p>The DSL starts with {@link ProcessOrchestrationDefinition}, which is provided by {@link
 * one.x1f.sip.foundation.core.declarative.orchestration.process.ProcessOrchestrator#forOrchestrationDsl(java.util.function.Consumer)
 * ProcessOrchestrator.forOrchestrationDsl(...)}. It defines which consumers are called in which
 * order, optionally within conditions, loops or splits, and how the requests and responses are
 * handled.
 */
package one.x1f.sip.foundation.core.declarative.orchestration.process.dsl;
