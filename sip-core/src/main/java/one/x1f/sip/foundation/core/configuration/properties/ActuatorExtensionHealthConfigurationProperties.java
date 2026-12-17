package one.x1f.sip.foundation.core.configuration.properties;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

/**
 * Configuration properties of the SIP health indicators.
 *
 * <p>The framework reads these keys through conditions, not through this class. It only describes
 * them, so that the configuration metadata for IDEs contains them.
 */
@Data
@Configuration
@ConfigurationProperties("sip.core.actuator.extensions.health")
public class ActuatorExtensionHealthConfigurationProperties {
  /**
   * Registers the SIP health indicators for external endpoints (HTTP(S), JMS, FTP, SFTP and FTPS).
   * Requires the actuator health endpoint to be available.
   */
  private boolean enabled = true;
}
