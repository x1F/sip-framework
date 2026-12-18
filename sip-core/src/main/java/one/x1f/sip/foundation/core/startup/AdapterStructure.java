package one.x1f.sip.foundation.core.startup;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.Comparator;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import one.x1f.sip.foundation.core.declarative.ConnectorRegistry;
import one.x1f.sip.foundation.core.declarative.DeclarationsRegistry;
import one.x1f.sip.foundation.core.declarative.DeclarativeElement;
import one.x1f.sip.foundation.core.declarative.RouteRole;
import one.x1f.sip.foundation.core.declarative.RoutesRegistry;
import one.x1f.sip.foundation.core.declarative.connector.ConnectorDefinition;
import one.x1f.sip.foundation.core.declarative.connector.ConnectorType;
import one.x1f.sip.foundation.core.declarative.connectorgroup.ConnectorGroupDefinition;
import one.x1f.sip.foundation.core.declarative.connectorgroup.DefaultConnectorGroup;
import one.x1f.sip.foundation.core.declarative.dto.EndpointInfo;
import one.x1f.sip.foundation.core.declarative.dto.ProcessorInfo;
import one.x1f.sip.foundation.core.declarative.dto.ProcessorType;
import one.x1f.sip.foundation.core.declarative.process.CompositeProcessDefinition;
import one.x1f.sip.foundation.core.declarative.scenario.IntegrationScenarioBase;
import one.x1f.sip.foundation.core.declarative.scenario.IntegrationScenarioDefinition;
import one.x1f.sip.foundation.core.startup.StartupInfoText.Node;
import org.apache.camel.CamelContext;
import org.apache.camel.util.URISupport;
import org.springframework.context.ApplicationContext;

/**
 * Structure of the adapter in the startup info: which integration scenarios exist, which connectors
 * and composite processes provide and consume them, which endpoints the connectors use, and in
 * which order their extensions run. Also lists the connector groups, the composite processes and
 * the elements that are disabled.
 */
final class AdapterStructure {

  private static final String ARROW = " → ";
  private static final Comparator<String> ID_ORDER =
      Comparator.nullsLast(String.CASE_INSENSITIVE_ORDER);

  private final ApplicationContext applicationContext;
  private final DeclarationsRegistry declarations;
  private final RoutesRegistry routes;
  private final ConnectorRegistry connectorRegistry;
  private final CamelContext camelContext;

  AdapterStructure(ApplicationContext applicationContext) {
    this.applicationContext = applicationContext;
    this.declarations =
        applicationContext.getBeanProvider(DeclarationsRegistry.class).getIfUnique();
    this.routes = applicationContext.getBeanProvider(RoutesRegistry.class).getIfUnique();
    this.connectorRegistry =
        applicationContext.getBeanProvider(ConnectorRegistry.class).getIfUnique();
    this.camelContext = applicationContext.getBeanProvider(CamelContext.class).getIfUnique();
  }

  void writeTo(StartupInfoText text) {
    if (declarations == null) {
      text.entry(
          "Not available, the declarative structure is turned off"
              + " (sip.core.declarativestructure.enabled)");
      return;
    }
    text.section("summary", t -> t.entry(summary()));
    text.section(
        "integration scenarios",
        t -> {
          t.blank();
          t.tree("Integration scenarios", sorted(declarations.getScenarios(), this::scenarioNode));
        });
    text.section(
        "connector groups",
        t -> {
          t.blank();
          t.tree("Connector groups", sorted(declarations.getConnectorGroups(), this::groupNode));
        });
    text.section(
        "composite processes",
        t -> {
          if (!declarations.getProcesses().isEmpty()) {
            t.blank();
            t.tree("Composite processes", sorted(declarations.getProcesses(), this::processNode));
          }
        });
    text.section(
        "disabled elements",
        t -> {
          var disabled = disabledElements();
          if (!disabled.isEmpty()) {
            t.blank();
            t.tree("Disabled", disabled);
          }
        });
  }

  private String summary() {
    var connectors = declarations.getConnectors();
    long inbound =
        connectors.stream().filter(c -> c.getConnectorType() == ConnectorType.IN).count();
    return String.join(
        ", ",
        count(declarations.getConnectorGroups().size(), "connector group", "connector groups"),
        count(declarations.getScenarios().size(), "integration scenario", "integration scenarios"),
        count(declarations.getProcesses().size(), "composite process", "composite processes"),
        count(connectors.size(), "connector", "connectors")
            + " (%d inbound, %d outbound)".formatted(inbound, connectors.size() - inbound));
  }

  private Node scenarioNode(IntegrationScenarioDefinition scenario) {
    var providers =
        sorted(
            declarations.getProvidersForScenario(scenario),
            provider ->
                provider instanceof CompositeProcessDefinition process
                    ? new Node(
                        "composite process "
                            + process.getId()
                            + "  (serves "
                            + idOf(
                                declarations.getCompositeProcessProviderDefinition(process.getId()))
                            + ")")
                    : elementNode(provider));
    var consumers =
        sorted(
            declarations.getConsumersForScenario(scenario),
            consumer ->
                consumer instanceof CompositeProcessDefinition process
                    ? new Node(
                        "composite process "
                            + process.getId()
                            + "  (calls "
                            + consumedScenarios(process)
                            + ")")
                    : elementNode(consumer));
    return new Node(
        scenario.getId() + "  (" + models(scenario) + orchestration(scenario) + ")",
        List.of(new Node("provided by", providers), new Node("consumed by", consumers)));
  }

  private static String models(IntegrationScenarioDefinition scenario) {
    return "request "
        + scenario.getRequestModelClass().getSimpleName()
        + scenario
            .getResponseModelClass()
            .map(model -> ", response " + model.getSimpleName())
            .orElse(", no response");
  }

  /** Marks scenarios that define their own orchestration instead of the default one. */
  private static String orchestration(IntegrationScenarioDefinition scenario) {
    return overridesGetOrchestrator(scenario.getClass()) ? ", custom orchestration" : "";
  }

  private static boolean overridesGetOrchestrator(Class<?> type) {
    for (Class<?> current = type;
        current != null && current != IntegrationScenarioBase.class && current != Object.class;
        current = current.getSuperclass()) {
      if (Stream.of(current.getDeclaredMethods())
          .anyMatch(m -> m.getName().equals("getOrchestrator") && m.getParameterCount() == 0)) {
        return true;
      }
    }
    return false;
  }

  private Node elementNode(Object element) {
    return element instanceof ConnectorDefinition connector
        ? connectorNode(connector)
        : new Node(element.getClass().getSimpleName());
  }

  private Node connectorNode(ConnectorDefinition connector) {
    boolean inbound = connector.getConnectorType() == ConnectorType.IN;
    var details = new ArrayList<Node>();
    endpoint(connector).ifPresent(endpoint -> details.add(new Node("endpoint  " + endpoint)));

    var endpointProcessors = processors(connector, RouteRole.EXTERNAL_ENDPOINT);
    boolean marshal = hasType(endpointProcessors, ProcessorType.MARSHALLER);
    boolean unmarshal = hasType(endpointProcessors, ProcessorType.UNMARSHALLER);
    var requestChain = new ArrayList<String>();
    var responseChain = new ArrayList<String>();
    if (inbound && unmarshal) {
      requestChain.add("unmarshal");
    }
    requestChain.addAll(
        labels(
            processors(connector, RouteRole.CONNECTOR_REQUEST_ORCHESTRATION),
            ProcessorType.REQUEST));
    if (!inbound && marshal) {
      requestChain.add("marshal");
    }
    if (!inbound && unmarshal) {
      responseChain.add("unmarshal");
    }
    responseChain.addAll(
        labels(
            processors(connector, RouteRole.CONNECTOR_RESPONSE_ORCHESTRATION),
            ProcessorType.RESPONSE));
    if (inbound && marshal) {
      responseChain.add("marshal");
    }
    if (!requestChain.isEmpty()) {
      details.add(new Node("request   " + String.join(ARROW, requestChain)));
    }
    if (!responseChain.isEmpty()) {
      details.add(new Node("response  " + String.join(ARROW, responseChain)));
    }
    return new Node(
        (inbound ? "inbound connector " : "outbound connector ")
            + connector.getId()
            + "  [group "
            + connector.getConnectorGroupId()
            + "]",
        details);
  }

  /**
   * Returns the external endpoint of a connector, as registered when its routes were built. Falls
   * back to the endpoints Camel reports for the connector's routes.
   */
  private Optional<String> endpoint(ConnectorDefinition connector) {
    var registered =
        processors(connector, RouteRole.EXTERNAL_ENDPOINT).stream()
            .filter(p -> p.getType() == ProcessorType.ENTRY || p.getType() == ProcessorType.EXIT)
            .map(ProcessorInfo::getLabel)
            .toList();
    var endpoints =
        registered.isEmpty() && routes != null
            ? routes.getExternalEndpointInfosForConnector(connector).stream()
                .filter(info -> Boolean.TRUE.equals(info.getPrimary()))
                .map(EndpointInfo::getCamelEndpointUri)
                .toList()
            : registered;
    return Optional.of(
            endpoints.stream()
                .filter(uri -> uri != null && !uri.isBlank())
                .map(this::resolvePlaceholders)
                .map(AdapterStructure::sanitize)
                .distinct()
                .collect(Collectors.joining(", ")))
        .filter(uri -> !uri.isEmpty());
  }

  private String resolvePlaceholders(String uri) {
    if (camelContext == null || !uri.contains("{{")) {
      return uri;
    }
    try {
      return camelContext.resolvePropertyPlaceholders(uri);
    } catch (RuntimeException e) {
      return uri;
    }
  }

  /** Removes the query and masks credentials, so that no secrets end up in the log. */
  static String sanitize(String uri) {
    int query = uri.indexOf('?');
    return URISupport.sanitizeUri(query < 0 ? uri : uri.substring(0, query));
  }

  private List<ProcessorInfo> processors(ConnectorDefinition connector, RouteRole role) {
    if (routes == null || connectorRegistry == null) {
      return List.of();
    }
    return routes.getRoutesInfo(connector).stream()
        .filter(route -> role.getExternalName().equals(route.getRouteRole()))
        .map(route -> connectorRegistry.getProcessorExtensions(route.getRouteId()))
        .filter(Objects::nonNull)
        .flatMap(Collection::stream)
        .sorted(Comparator.comparingInt(ProcessorInfo::getOrder))
        .toList();
  }

  private static boolean hasType(List<ProcessorInfo> processors, ProcessorType type) {
    return processors.stream().anyMatch(p -> p.getType() == type);
  }

  private static List<String> labels(List<ProcessorInfo> processors, ProcessorType type) {
    return processors.stream()
        .filter(p -> p.getType() == type)
        .map(ProcessorInfo::getLabel)
        .toList();
  }

  private Node groupNode(ConnectorGroupDefinition group) {
    var connectors =
        declarations.getConnectors().stream()
            .filter(connector -> group.getId().equals(connector.getConnectorGroupId()))
            .sorted(
                Comparator.comparing(ConnectorDefinition::getScenarioId, ID_ORDER)
                    .thenComparing(ConnectorDefinition::getConnectorType)
                    .thenComparing(ConnectorDefinition::getId, ID_ORDER))
            .map(
                connector ->
                    Node.safely(
                        () ->
                            new Node(
                                connector.getConnectorType() == ConnectorType.IN
                                    ? "inbound  "
                                        + connector.getId()
                                        + " → "
                                        + connector.getScenarioId()
                                    : "outbound "
                                        + connector.getId()
                                        + " ← "
                                        + connector.getScenarioId()),
                        idOf(connector)))
            .toList();
    String implicit =
        group instanceof DefaultConnectorGroup ? "  (created implicitly, no @ConnectorGroup)" : "";
    return new Node(group.getId() + implicit, connectors);
  }

  private Node processNode(CompositeProcessDefinition process) {
    return new Node(
        process.getId()
            + "  serves scenario "
            + idOf(declarations.getCompositeProcessProviderDefinition(process.getId()))
            + ", calls "
            + consumedScenarios(process));
  }

  private String consumedScenarios(CompositeProcessDefinition process) {
    return declarations.getCompositeProcessConsumerDefinitions(process.getId()).stream()
        .map(AdapterStructure::idOf)
        .sorted(ID_ORDER)
        .collect(Collectors.joining(", "));
  }

  /**
   * Lists the declared elements that the registry does not contain, because they or their scenario
   * or connector group are annotated with @Disabled.
   */
  private List<Node> disabledElements() {
    Set<Object> active = Collections.newSetFromMap(new IdentityHashMap<>());
    active.addAll(declarations.getConnectorGroups());
    active.addAll(declarations.getScenarios());
    active.addAll(declarations.getProcesses());
    active.addAll(declarations.getConnectors());
    var disabled =
        applicationContext.getBeansOfType(DeclarativeElement.class, true, false).values().stream()
            .filter(element -> !active.contains(element))
            .filter(element -> kindOf(element) != null)
            .toList();
    return sorted(disabled, element -> new Node(kindOf(element) + " " + idOf(element)));
  }

  private static String kindOf(DeclarativeElement element) {
    if (element instanceof ConnectorDefinition) {
      return "connector";
    } else if (element instanceof IntegrationScenarioDefinition) {
      return "integration scenario";
    } else if (element instanceof CompositeProcessDefinition) {
      return "composite process";
    } else if (element instanceof ConnectorGroupDefinition) {
      return "connector group";
    }
    return null;
  }

  /**
   * Creates the nodes for the elements, sorted by id. An element that cannot be described is
   * replaced by a note, so that the other elements are still listed.
   */
  private static <T> List<Node> sorted(
      Collection<? extends T> elements, Function<T, Node> factory) {
    return elements.stream()
        .sorted(Comparator.comparing(AdapterStructure::idOf, ID_ORDER))
        .map(element -> Node.safely(() -> factory.apply(element), idOf(element)))
        .toList();
  }

  private static String idOf(Object element) {
    if (element instanceof DeclarativeElement declarativeElement) {
      try {
        return declarativeElement.getId();
      } catch (RuntimeException e) {
        // fall through to the class name
      }
    }
    return element.getClass().getSimpleName();
  }

  private static String count(int count, String singular, String plural) {
    return count + " " + (count == 1 ? singular : plural);
  }
}
