/**
 * Annotations for attaching processors and extensions to the request or response flow of a
 * connector.
 *
 * <p>{@link RequestProcessor} and {@link ResponseProcessor} mark processors that work with the
 * message of each integration call, {@link RequestExtension} and {@link ResponseExtension} mark
 * extensions that append to the connector's Camel route. They can be placed on methods of the
 * connector class or on separate classes. Parameters of processor methods can receive a header via
 * {@link HeaderParameter}. The order of multiple processors and extensions is controlled with
 * {@link ExecutionOrder}, {@link ExecuteBefore} and {@link ExecuteAfter}.
 *
 * @see one.x1f.sip.foundation.core.declarative.connector.ConnectorProcessor
 * @see one.x1f.sip.foundation.core.declarative.connector.ConnectorExtension
 */
package one.x1f.sip.foundation.core.declarative.annotation.connector.extension;
