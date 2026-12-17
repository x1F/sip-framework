package one.x1f.sip.foundation.core.configuration.properties;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

/**
 * Configuration properties of the scheduled health check of external endpoints.
 *
 * <p>The framework reads these keys through conditions and the scheduler, not through this class.
 * It only describes them, so that the configuration metadata for IDEs contains them.
 */
@Data
@Configuration
@ConfigurationProperties("sip.core.metrics.external-endpoint-health-check")
public class HealthCheckConfigurationProperties {
  /** Runs the health checks of external endpoints on a schedule. */
  private boolean enabled = true;

  /** Schedule of the health checks. */
  private Scheduler scheduler = new Scheduler();

  @Data
  public static class Scheduler {
    /** Time between the end of one scheduled check and the start of the next, in milliseconds. */
    private long fixedDelay = 900000;

    /** Time from startup to the first scheduled check, in milliseconds. */
    private long initialDelay = 5000;
  }
}
