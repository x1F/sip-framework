package one.x1f.sip.foundation.core.configuration.properties;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

/**
 * Configuration properties of the SIP details in the actuator info endpoint.
 *
 * <p>The framework reads these keys through conditions, not through this class. It only describes
 * them, so that the configuration metadata for IDEs contains them.
 */
@Data
@Configuration
@ConfigurationProperties("sip.core.actuator.extensions.info")
public class ActuatorExtensionInfoConfigurationProperties {
  /**
   * Adds the adapter name, adapter version, SIP Framework version and the adapter's Markdown files
   * to /actuator/info. Requires the actuator info endpoint to be available.
   */
  private boolean enabled = true;
}
