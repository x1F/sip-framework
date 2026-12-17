package one.x1f.sip.foundation.core.startup;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.ApplicationContext;
import org.springframework.context.event.EventListener;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

/**
 * Logs the adapter info once the adapter has started: the adapter and build details, the active SIP
 * modules and the structure of connector groups, integration scenarios, composite processes and
 * connectors.
 *
 * <p>The info is only meant for reading, so creating it must never stop the adapter. Every part is
 * created separately, and a part that fails is replaced by a note.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class AdapterStartupInfoLogger {

  static final String ENABLED_PROPERTY = "sip.core.startup-info.enabled";

  private static final String STARTED = "SIP Framework - Adapter started and ready";
  private static final String STARTED_WITH_NAME = "SIP Framework - Adapter %s started and ready";

  private final ApplicationContext applicationContext;

  /** Logs the adapter info. Runs after the other listeners of the {@link ApplicationReadyEvent}. */
  @Order(Ordered.LOWEST_PRECEDENCE)
  @EventListener(ApplicationReadyEvent.class)
  public void logStartupInfo() {
    String headline = STARTED;
    try {
      var details = new AdapterDetails(applicationContext);
      headline = details.title().map(STARTED_WITH_NAME::formatted).orElse(STARTED);
      if (isEnabled()) {
        log.info("{}{}", headline, render(details));
      } else {
        log.info(headline);
      }
    } catch (Exception | LinkageError e) {
      log.info(headline);
      log.warn("Could not create the adapter startup info: {}", StartupInfoText.describe(e));
      log.debug("Could not create the adapter startup info", e);
    }
  }

  private boolean isEnabled() {
    return applicationContext.getEnvironment().getProperty(ENABLED_PROPERTY, Boolean.class, true);
  }

  private String render(AdapterDetails details) {
    var text = new StartupInfoText();
    text.doubleRule();
    text.heading("Adapter");
    text.section("adapter details", details::writeTo);
    text.rule();
    text.heading("Structure");
    text.section(
        "adapter structure",
        structure -> new AdapterStructure(applicationContext).writeTo(structure));
    text.doubleRule();
    return text.toString();
  }
}
