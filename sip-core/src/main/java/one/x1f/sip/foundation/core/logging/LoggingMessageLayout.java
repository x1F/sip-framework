package one.x1f.sip.foundation.core.logging;

import static one.x1f.sip.foundation.core.proxies.ProcessorProxy.TEST_MODE_HEADER;

import ch.qos.logback.classic.PatternLayout;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.classic.spi.LoggingEvent;
import ch.qos.logback.core.Layout;
import org.apache.logging.log4j.ThreadContext;
import org.mapstruct.factory.Mappers;

/**
 * A {@link PatternLayout} that decorates log messages for test-mode requests.
 *
 * <p>When test mode is enabled through the Log4j {@code ThreadContext}, the message is prefixed
 * with {@code [SIP TEST]}. The logging event is cloned before modification to preserve the original
 * event.
 *
 * @param <E> event type
 */
@SuppressWarnings("java:S2326")
public class LoggingMessageLayout<E> extends PatternLayout implements Layout<ILoggingEvent> {

  @Override
  public String doLayout(ILoggingEvent event) {
    LoggingEvent cloneEvent = Mappers.getMapper(EventLogCloner.class).mapWithNoMessage(event);
    var message = event.getMessage();
    if (isTestMode()) {
      message = String.format("[SIP TEST] %s", message);
    }

    cloneEvent.setMessage(message);
    return super.doLayout(cloneEvent);
  }

  private boolean isTestMode() {
    return Boolean.parseBoolean(ThreadContext.get(TEST_MODE_HEADER));
  }
}
