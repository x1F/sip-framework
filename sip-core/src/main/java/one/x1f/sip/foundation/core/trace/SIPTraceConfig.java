package one.x1f.sip.foundation.core.trace;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Configuration;

/** Configuration class to read from property file */
@Getter
@Setter
@Configuration
@EnableConfigurationProperties
@ConfigurationProperties(prefix = "sip.core.tracing")
public class SIPTraceConfig {

  /** Turns on Camel tracing with the SIP tracers, and adds the traceSet header to exchanges. */
  private boolean enabled = false;

  /** Writes every traced step to the log through Camel's default tracer. */
  private boolean log = true;

  /** Additional log output of the SIP tracers. */
  private SIPTraceConfigLogging logging = new SIPTraceConfigLogging();

  @Getter
  @Setter
  public static class SIPTraceConfigLogging {
    /** Reserved for the basic tracer. No part of the framework reads it in this release. */
    private boolean basic = true;

    /**
     * Logs one line when a message enters and when it leaves a connector, with the integration
     * scenario id and connector id.
     */
    private boolean connector = false;

    /**
     * Logs one line when a message enters and when it leaves a connector processor, with the
     * integration scenario id, connector id, extension name and the method's annotations.
     */
    private boolean connectorExtension = false;
  }
}
