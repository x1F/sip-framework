package one.x1f.sip.foundation.testkit.configurationproperties.models;

import lombok.Data;

/**
 * Payload of a message body or header in a test case definition.
 *
 * <p>The payload is either given as a literal or file reference via <code>value</code>, or as a
 * JavaScript expression via <code>eval</code>. If both are set, <code>eval</code> takes precedence.
 *
 * <p>For requests and mock responses, the result of the <code>eval</code> script is used as
 * payload. For expectations, the script validates the actual payload, which is bound as {@code
 * input}.
 */
@Data
public class PayloadProperties {

  /**
   * Literal payload, or a reference to a file on the classpath if prefixed with {@code classpath:}
   */
  private String value;

  /**
   * JavaScript expression evaluated by the GraalVM polyglot engine, or a reference to a file on the
   * classpath containing the script if prefixed with <code>classpath:</code>. Takes precedence over
   * {@link #value}.
   */
  private String eval;
}
