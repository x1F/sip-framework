package one.x1f.sip.foundation.core.declarative.process;

import java.util.List;
import one.x1f.sip.foundation.core.declarative.annotation.CompositeProcess;
import one.x1f.sip.foundation.core.declarative.orchestration.Orchestrator;
import one.x1f.sip.foundation.core.declarative.orchestration.process.CompositeProcessOrchestrationInfo;
import one.x1f.sip.foundation.core.declarative.scenario.IntegrationScenarioDefinition;
import one.x1f.sip.foundation.core.declarative.utils.DeclarativeReflectionUtils;
import one.x1f.sip.foundation.core.util.exception.SIPFrameworkInitializationException;

/**
 * Base class for a composite process definition.
 *
 * <p>Adapter developers should extend this class and annotate it with @{@link CompositeProcess}.
 *
 * @see CompositeProcess
 */
public class CompositeProcessBase implements CompositeProcessDefinition {

  /**
   * Returns the orchestrator for this composite process.
   *
   * <p>Adapter developers must override this method, typically by returning an orchestrator created
   * with {@link
   * one.x1f.sip.foundation.core.declarative.orchestration.process.ProcessOrchestrator#forOrchestrationDsl(java.util.function.Consumer)
   * ProcessOrchestrator.forOrchestrationDsl(...)}. The default implementation throws an exception
   * during initialization of the adapter.
   *
   * @return orchestrator for this composite process
   */
  public Orchestrator<CompositeProcessOrchestrationInfo> getOrchestrator() {
    throw SIPFrameworkInitializationException.init(
        "Orchestration needs to be defined for the process '%s' declared in the class '%s'. Please @Override the getOrchestrator() method.",
        getId(), getClass().getName());
  }

  private final CompositeProcess processAnnotation =
      DeclarativeReflectionUtils.getAnnotationOrThrow(CompositeProcess.class, this);

  public final String getId() {
    return processAnnotation.processId();
  }

  public List<Class<? extends IntegrationScenarioDefinition>> getConsumerDefinitions() {
    return List.of(processAnnotation.consumers());
  }

  public Class<? extends IntegrationScenarioDefinition> getProviderDefinition() {
    return processAnnotation.provider();
  }

  public String getPathToDocumentationResource() {
    return processAnnotation.pathToDocumentationResource();
  }
}
