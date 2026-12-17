package one.x1f.sip.foundation.core.declarative.connector;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import lombok.Getter;
import lombok.SneakyThrows;
import lombok.ToString;
import lombok.extern.slf4j.Slf4j;
import one.x1f.sip.foundation.core.util.exception.SIPFrameworkException;
import org.apache.camel.model.RouteDefinition;

/**
 * {@link ConnectorExtension} that invokes a method of a connector class annotated with @{@link
 * one.x1f.sip.foundation.core.declarative.annotation.connector.extension.RequestExtension} or
 * {@literal @}{@link
 * one.x1f.sip.foundation.core.declarative.annotation.connector.extension.ResponseExtension}.
 *
 * <p>The method is called with the {@link RouteDefinition} of the connector's request or response
 * route, so it can append to that route.
 *
 * <p>Instances are created by the framework, adapter developers do not need to use this class
 * directly.
 */
@ToString
@Slf4j
public class MethodBasedConnectorExtension implements ConnectorExtension {

  /** Connector instance the extension method is invoked on */
  @Getter protected final ConnectorDefinition connector;

  /** Extension method that is invoked */
  @Getter protected final Method extensionMethod;

  /**
   * Creates an extension for the given connector method.
   *
   * @param connector Connector instance the method is invoked on
   * @param extensionMethod Method to invoke, must take a single {@link RouteDefinition} parameter
   */
  public MethodBasedConnectorExtension(
      final ConnectorDefinition connector, final Method extensionMethod) {
    this.connector = connector;
    this.extensionMethod = extensionMethod;
  }

  @Override
  public String getExtensionName() {
    return extensionMethod.getName();
  }

  @Override
  @SneakyThrows
  public void accept(RouteDefinition routeDefinition) {
    try {
      extensionMethod.invoke(connector, routeDefinition);
    } catch (InvocationTargetException e) {
      if (e.getCause() instanceof Exception exception) throw exception;
      throw SIPFrameworkException.init(
          e.getCause(),
          "An error occurred while running connector extension method '%s' in connector-class %s: %s",
          extensionMethod.getName(),
          connector.getClass().getName(),
          e.getCause().getMessage());
    } catch (IllegalAccessException e) {
      throw SIPFrameworkException.init(
          e,
          "Failed to run connector extension method '%s' in connector-class %s",
          extensionMethod.getName(),
          connector.getClass().getName());
    }
  }
}
