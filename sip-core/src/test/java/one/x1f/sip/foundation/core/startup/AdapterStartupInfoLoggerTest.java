package one.x1f.sip.foundation.core.startup;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatNoException;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.context.ApplicationContext;
import org.springframework.core.env.MapPropertySource;
import org.springframework.core.env.StandardEnvironment;

@ExtendWith(OutputCaptureExtension.class)
class AdapterStartupInfoLoggerTest {

  @Test
  void WHEN_beans_cannot_be_retrieved_THEN_startup_info_is_logged_with_notes(
      CapturedOutput output) {
    var applicationContext = mock(ApplicationContext.class);
    when(applicationContext.getEnvironment()).thenReturn(new StandardEnvironment());
    when(applicationContext.getBeanProvider(any(Class.class)))
        .thenThrow(new IllegalStateException("broken context"));

    var startupInfoLogger = new AdapterStartupInfoLogger(applicationContext);

    assertThatNoException().isThrownBy(startupInfoLogger::logStartupInfo);
    assertThat(output)
        .contains("SIP Framework - Adapter started and ready")
        .contains("Build info       not available")
        .contains("The adapter structure could not be determined (IllegalStateException")
        .doesNotContain("Could not create the adapter startup info");
  }

  @Test
  void WHEN_environment_cannot_be_read_THEN_only_headline_is_logged(CapturedOutput output) {
    var applicationContext = mock(ApplicationContext.class);
    when(applicationContext.getEnvironment()).thenThrow(new IllegalStateException("no env"));
    when(applicationContext.getBeanProvider(any(Class.class)))
        .thenThrow(new IllegalStateException("broken context"));

    var startupInfoLogger = new AdapterStartupInfoLogger(applicationContext);

    assertThatNoException().isThrownBy(startupInfoLogger::logStartupInfo);
    assertThat(output)
        .contains("SIP Framework - Adapter started and ready")
        .contains("Could not create the adapter startup info: IllegalStateException: no env");
  }

  @Test
  void WHEN_startup_info_is_disabled_THEN_only_headline_is_logged(CapturedOutput output) {
    var environment = new StandardEnvironment();
    environment
        .getPropertySources()
        .addFirst(
            new MapPropertySource(
                "test",
                Map.of(
                    AdapterStartupInfoLogger.ENABLED_PROPERTY,
                    "false",
                    "spring.application.name",
                    "my-adapter")));
    var applicationContext = mock(ApplicationContext.class);
    when(applicationContext.getEnvironment()).thenReturn(environment);
    when(applicationContext.getBeanProvider(any(Class.class)))
        .thenThrow(new IllegalStateException("broken context"));

    new AdapterStartupInfoLogger(applicationContext).logStartupInfo();

    assertThat(output)
        .contains("SIP Framework - Adapter my-adapter started and ready")
        .doesNotContain("STRUCTURE");
  }
}
