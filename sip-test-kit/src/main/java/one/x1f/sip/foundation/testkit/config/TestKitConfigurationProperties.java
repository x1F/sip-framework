package one.x1f.sip.foundation.testkit.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

/**
 * Configuration properties of the Test Kit.
 *
 * <p>The Test Kit reads these keys through conditions and the environment, not through this class.
 * It describes them, so that the configuration metadata for IDEs contains them.
 */
@Data
@Configuration
@ConfigurationProperties("sip.testkit")
public class TestKitConfigurationProperties {
  /** Turns the Test Kit on or off. */
  private boolean enabled = true;

  /** Classpath location of the file with the test case definitions that a batch test runs. */
  private String testCasesPath = "test-case-definition.yml";
}
