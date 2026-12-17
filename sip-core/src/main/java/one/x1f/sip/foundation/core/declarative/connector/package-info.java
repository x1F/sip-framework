/**
 * Base classes and interfaces for connectors.
 *
 * <p>A connector connects an integration scenario to an external system. Inbound connectors receive
 * requests and pass them to the integration scenario, outbound connectors forward them to an
 * external system. Adapter developers extend one of the base classes, e.g. {@link
 * GenericInboundConnectorBase}, {@link RestInboundConnectorBase} or {@link
 * GenericOutboundConnectorBase}, and annotate it with @{@link
 * one.x1f.sip.foundation.core.declarative.annotation.InboundConnector} or @{@link
 * one.x1f.sip.foundation.core.declarative.annotation.OutboundConnector}.
 *
 * <p>Additional processing steps are attached as {@link ConnectorProcessor}s or {@link
 * ConnectorExtension}s.
 *
 * @see one.x1f.sip.foundation.core.declarative.annotation.connector.extension
 */
package one.x1f.sip.foundation.core.declarative.connector;
