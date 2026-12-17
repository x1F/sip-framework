package one.x1f.sip.foundation.core.declarative.annotation.connector.extension;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Indicates that a parameter of a method-based connector processor receives the value of a message
 * header.
 *
 * <p>Can be used on parameters of methods annotated with @{@link RequestProcessor} or @{@link
 * ResponseProcessor} inside a connector class. When the processor is invoked, the parameter is
 * assigned the value of the header with the given name, converted to the declared parameter type.
 * If the header does not exist, <code>null</code> is passed.
 *
 * <p>Example:
 *
 * <pre>{@code
 * @RequestProcessor
 * public void addTenant(MyRequest request, @HeaderParameter("tenant") String tenant) {
 *   request.setTenant(tenant);
 * }
 * }</pre>
 *
 * @see RequestProcessor
 * @see ResponseProcessor
 * @see one.x1f.sip.foundation.core.declarative.annotation.rest.PathParameter
 * @see one.x1f.sip.foundation.core.declarative.annotation.rest.QueryParameter
 */
@Target(ElementType.PARAMETER)
@Retention(RetentionPolicy.RUNTIME)
public @interface HeaderParameter {

  /**
   * @return Name of the header
   */
  String value();
}
