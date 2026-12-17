package one.x1f.sip.foundation.core.declarative.model;

import java.util.function.Consumer;
import org.apache.camel.model.RouteDefinition;

/**
 * Consumer that appends steps to a Camel {@link RouteDefinition}.
 *
 * @see MarshallerDefinition
 * @see UnmarshallerDefinition
 */
@FunctionalInterface
public interface RouteDefinitionConsumer extends Consumer<RouteDefinition> {}
