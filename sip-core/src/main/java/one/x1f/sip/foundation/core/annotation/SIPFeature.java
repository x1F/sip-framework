package one.x1f.sip.foundation.core.annotation;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/** Annotation which marks, names and provides version of all framework features */
@Target({ElementType.TYPE, ElementType.METHOD})
@Retention(RetentionPolicy.RUNTIME)
public @interface SIPFeature {

  /**
   * @return Name of the feature, see {@link one.x1f.sip.foundation.core.util.FoundationFeature}
   */
  String name();

  /**
   * @return Versions of the feature provided by the annotated element
   */
  int[] versions();
}
