package one.x1f.sip.foundation.core.configuration.properties;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

/**
 * Configuration properties of the adapter routes actuator endpoint.
 *
 * <p>The framework reads these keys through conditions, not through this class. It only describes
 * them, so that the configuration metadata for IDEs contains them.
 */
@Data
@Configuration
@ConfigurationProperties("sip.core.actuator.adapter-routes")
public class ActuatorConfigurationProperties {
  /**
   * Registers the /actuator/adapterroutes endpoint, which lists the routes and starts, stops,
   * suspends, resumes or resets them.
   */
  private boolean enabled = true;
}
