package one.x1f.sip.foundation.core.logging;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import one.x1f.sip.foundation.core.proxies.AddProxyInterceptStrategy;
import org.apache.camel.*;
import org.apache.camel.spi.InterceptStrategy;
import org.springframework.stereotype.Component;

/**
 * Camel intercept strategy for log processors.
 *
 * <p>This strategy is ordered before {@link AddProxyInterceptStrategy}. Currently, it does not wrap
 * or otherwise modify intercepted processors.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class LogProcessorInterceptStrategy implements InterceptStrategy, Ordered {

  @Override
  public Processor wrapProcessorInInterceptors(
      CamelContext context, NamedNode definition, Processor target, Processor nextTarget) {
    // Target can be a Camel's wrapped processor (WrapProcessor)
    // e.g. Processor originalProcessor = CamelHelper.unwrapProcessor(target);
    return target;
  }

  @Override
  public int getOrder() {
    return 1;
  }
}
