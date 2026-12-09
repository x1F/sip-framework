package one.x1f.sip.foundation.core.logging;

import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.classic.spi.LoggingEvent;
import ch.qos.logback.core.pattern.PatternLayoutEncoderBase;

/** A {@link PatternLayoutEncoderBase} configured with {@link LoggingMessageLayout}. */
public class SIPPatternLayoutEncoder extends PatternLayoutEncoderBase<ILoggingEvent> {

  @Override
  public void start() {
    LoggingMessageLayout<LoggingEvent> patternLayout = new LoggingMessageLayout<>();
    patternLayout.setOutputPatternAsHeader(outputPatternAsHeader);
    patternLayout.setPattern(getPattern());
    patternLayout.setContext(context);
    patternLayout.start();
    this.layout = patternLayout;
    super.start();
  }
}
