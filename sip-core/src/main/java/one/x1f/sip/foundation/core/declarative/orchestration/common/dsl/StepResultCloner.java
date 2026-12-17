package one.x1f.sip.foundation.core.declarative.orchestration.common.dsl;

import java.io.Serializable;
import java.util.function.Function;
import one.x1f.sip.foundation.core.declarative.utils.DeclarativeReflectionUtils;
import org.apache.commons.lang3.SerializationUtils;

/**
 * Interface for cloning a step-result (response) during an orchestration process.
 *
 * <p>Default implementations for common use-cases are provided via {@link #forCloneable()}, {@link
 * #forSerializable()}, and {@link #forCopyConstructor()}.
 *
 * @param <T> Type of the element to be cloned
 */
@FunctionalInterface
public interface StepResultCloner<T> extends Function<T, T> {

  /**
   * Creates a cloner that invokes the public <code>clone()</code> method of the element.
   *
   * @param <T> Type of the element to be cloned
   * @return Cloner for {@link Cloneable} elements
   */
  static <T extends Cloneable> StepResultCloner<T> forCloneable() {
    return element -> DeclarativeReflectionUtils.invokeMethod(element, "clone");
  }

  /**
   * Creates a cloner that creates a deep copy of the element by serializing and deserializing it.
   *
   * @param <T> Type of the element to be cloned
   * @return Cloner for {@link Serializable} elements
   */
  static <T extends Serializable> StepResultCloner<T> forSerializable() {
    return SerializationUtils::clone;
  }

  /**
   * Creates a cloner that invokes the public copy constructor of the element's class, i.e. a
   * constructor taking a single argument of the element's own class.
   *
   * @param <T> Type of the element to be cloned
   * @return Cloner for elements providing a copy constructor
   */
  @SuppressWarnings("unchecked")
  static <T> StepResultCloner<T> forCopyConstructor() {
    return element -> (T) DeclarativeReflectionUtils.invokeConstructor(element.getClass(), element);
  }
}
