package one.x1f.sip.foundation.core.startup;

import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.context.annotation.ComponentScan;

/**
 * Registers the beans under one.x1f.sip.foundation.core.startup, which log the adapter info once
 * the adapter has started.
 *
 * <p>The beans are always registered, so that the start of the adapter is always logged.
 * sip.core.startup-info.enabled only controls whether the details are included.
 */
@AutoConfiguration
@ComponentScan
public class StartupInfoAutoConfig {}
