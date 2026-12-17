package one.x1f.sip.foundation.core.declarative.connector;

import one.x1f.sip.foundation.core.declarative.annotation.connector.extension.RequestProcessor;
import one.x1f.sip.foundation.core.declarative.annotation.connector.extension.ResponseProcessor;
import org.apache.camel.Processor;
import org.apache.camel.model.RouteDefinition;

/**
 * Interface that marks extensions that can be placed within the integration flow of a connector.
 *
 * <p>Connector processors are a more specific type of {@link ConnectorExtension}s that are geared
 * to work with the payload on each integration call.
 *
 * @see RequestProcessor
 * @see ResponseProcessor
 */
@FunctionalInterface
public interface ConnectorProcessor extends ConnectorExtension, Processor {

  /**
   * Default implementation that attaches this processor into the route. Should not usually be
   * modified / overriden.
   */
  @Override
  default void accept(RouteDefinition routeDefinition) {
    routeDefinition.process(this);
  }

  /**
   * Returns the name of this processor.
   *
   * @return the simple class name
   * @deprecated Override {@link #getExtensionName()} instead where necessary. This method will be
   *     removed in a future major release.
   */
  @Deprecated(since = "4.0.0", forRemoval = true)
  @SuppressWarnings("java:S1133")
  default String getProcessorName() {
    return getClass().getSimpleName();
  }

  @Override
  @SuppressWarnings("java:S1874")
  default String getExtensionName() {
    return getProcessorName();
  }
}
