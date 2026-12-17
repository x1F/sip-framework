package one.x1f.sip.foundation.testkit.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

/**
 * Base paths the Test Kit uses to call the adapter. sip-testkit-default-config.yaml builds them
 * from the servlet context paths, so an adapter normally does not set them.
 */
@Data
@Configuration
@ConfigurationProperties("sip.adapter")
public class AdapterConfigurationProperties {
  /**
   * Base path the Test Kit uses to call the adapter's REST endpoints. Defaults to
   * ${server.servlet.context-path}${camel.servlet.mapping.context-path}.
   */
  private String camelEndpointContextPath;

  /**
   * Base path the Test Kit uses to call the adapter's SOAP services. Defaults to
   * ${server.servlet.context-path}${cxf.path}.
   */
  private String camelCxfEndpointContextPath;
}
