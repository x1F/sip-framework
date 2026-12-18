package one.x1f.sip.foundation.core.configuration.properties;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

/**
 * Configuration properties of the adapter info that is logged once the adapter has started.
 *
 * <p>The framework reads these keys from the environment, not through this class. It only describes
 * them, so that the configuration metadata for IDEs contains them.
 */
@Data
@Configuration
@ConfigurationProperties("sip.core.startup-info")
public class StartupInfoConfigurationProperties {
  /**
   * Logs the adapter, build and runtime details, the active SIP modules and the structure of
   * connector groups, integration scenarios, composite processes and connectors once the adapter
   * has started. If turned off, only a single line is logged.
   */
  private boolean enabled = true;
}
