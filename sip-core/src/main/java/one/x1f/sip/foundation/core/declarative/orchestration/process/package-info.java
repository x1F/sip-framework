/**
 * Orchestration of composite processes.
 *
 * <p>A composite process is orchestrated by a {@link ProcessOrchestrator}. During an integration
 * call, the {@link CompositeProcessOrchestrationContext} gives access to the original request and
 * the results of the consumer calls. The functional interfaces in this package are used in the
 * orchestration DSL to prepare requests, handle responses and evaluate conditions.
 *
 * @see one.x1f.sip.foundation.core.declarative.orchestration.process.dsl
 */
package one.x1f.sip.foundation.core.declarative.orchestration.process;
