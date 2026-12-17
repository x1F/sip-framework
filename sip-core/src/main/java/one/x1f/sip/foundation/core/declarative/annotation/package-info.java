/**
 * Annotations for declaring the elements of a SIP adapter.
 *
 * <p>Adapter classes are marked with @{@link IntegrationScenario}, @{@link
 * InboundConnector}, @{@link OutboundConnector}, @{@link ConnectorGroup} or @{@link
 * CompositeProcess} and are picked up by the framework as Spring components. Further annotations
 * attach model mappers to a connector ({@link UseRequestModelMapper}, {@link
 * UseResponseModelMapper}), apply route configurations ({@link ConfigurationHandler}), mark
 * exception handlers of a connector ({@link ConnectorExceptionHandler}) or disable an element
 * ({@link Disabled}).
 *
 * @see one.x1f.sip.foundation.core.declarative.connector
 * @see one.x1f.sip.foundation.core.declarative.scenario
 */
package one.x1f.sip.foundation.core.declarative.annotation;
