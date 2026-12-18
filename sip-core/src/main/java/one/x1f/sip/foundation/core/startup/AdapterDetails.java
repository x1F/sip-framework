package one.x1f.sip.foundation.core.startup;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.TreeMap;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import java.util.stream.StreamSupport;
import lombok.extern.slf4j.Slf4j;
import one.x1f.sip.foundation.core.annotation.SIPFeature;
import org.apache.camel.CamelContext;
import org.springframework.boot.SpringBootVersion;
import org.springframework.boot.info.BuildProperties;
import org.springframework.boot.info.GitProperties;
import org.springframework.context.ApplicationContext;
import org.springframework.core.io.ClassPathResource;
import org.springframework.core.io.support.PropertiesLoaderUtils;
import org.springframework.util.ClassUtils;

/**
 * Adapter details of the startup info: name, version and build of the adapter, the runtime, and the
 * active SIP modules and features.
 *
 * <p>The build details come from META-INF/build-info.properties, which the build-info goal of the
 * spring-boot-maven-plugin creates. Additional build properties, like <code>commit</code> or <code>
 * sha</code>, are listed as well. If META-INF/build-info.properties does not contain a commit, it
 * is taken from git.properties, if available.
 */
@Slf4j
final class AdapterDetails {

  private static final String UNKNOWN = "unknown";
  private static final String SIP_FRAMEWORK_VERSION_KEY = "sipFrameworkVersion";
  private static final String COMMIT_KEY = "commit";
  private static final String SHA_KEY = "sha";
  private static final Set<String> STANDARD_BUILD_KEYS =
      Set.of("group", "artifact", "name", "version", "time", SIP_FRAMEWORK_VERSION_KEY);
  private static final Map<String, String> BUILD_KEY_LABELS =
      Map.of(COMMIT_KEY, "Build commit", SHA_KEY, "Build SHA");
  private static final String SIP_CORE_POM_PROPERTIES =
      "META-INF/maven/one.x1f.sip.foundation/sip-core/pom.properties";

  /** SIP modules with the auto-configuration that is registered if the module is active. */
  private static final Map<String, String> SIP_MODULES = new LinkedHashMap<>();

  static {
    SIP_MODULES.put("sip-core", "one.x1f.sip.foundation.core.SIPCoreAutoConfiguration");
    SIP_MODULES.put("sip-security", "one.x1f.sip.foundation.security.SIPSecurityAutoConfiguration");
    SIP_MODULES.put(
        "sip-soap-starter", "one.x1f.sip.foundation.soap.autoconfigure.SipSoapAutoConfiguration");
    SIP_MODULES.put("sip-test-kit", "one.x1f.sip.foundation.testkit.SIPTestKitAutoConfiguration");
  }

  private final ApplicationContext applicationContext;
  private final Optional<BuildProperties> build;
  private final Optional<GitProperties> git;

  AdapterDetails(ApplicationContext applicationContext) {
    this.applicationContext = applicationContext;
    this.build = optionalBean(applicationContext, BuildProperties.class);
    this.git = optionalBean(applicationContext, GitProperties.class);
  }

  /**
   * Returns the name of the adapter: the project name from the build info, or
   * spring.application.name.
   *
   * @return name of the adapter
   */
  String name() {
    return build
        .map(properties -> firstResolved(properties.getName(), properties.getArtifact()))
        .or(
            () ->
                Optional.ofNullable(
                    applicationContext.getEnvironment().getProperty("spring.application.name")))
        .orElse(UNKNOWN);
  }

  /**
   * Returns the version of the adapter from the build info.
   *
   * @return version of the adapter
   */
  String version() {
    return build.map(BuildProperties::getVersion).map(AdapterDetails::resolved).orElse(UNKNOWN);
  }

  /**
   * Returns name and version of the adapter, leaving out what is unknown.
   *
   * @return name and version, or empty if both are unknown
   */
  Optional<String> title() {
    return Optional.of(
            Stream.of(name(), version())
                .filter(part -> !UNKNOWN.equals(part))
                .collect(Collectors.joining(" ")))
        .filter(title -> !title.isEmpty());
  }

  void writeTo(StartupInfoText text) {
    text.property("Name", this::name);
    text.property("Version", this::version);
    text.property("SIP Framework", this::sipFrameworkVersion);
    if (build.isEmpty()) {
      text.property(
          "Build info",
          () ->
              "not available, add the build-info goal of the spring-boot-maven-plugin to the pom.xml");
    }
    text.property(
        "Build time", () -> build.map(BuildProperties::getTime).map(Object::toString).orElse(null));
    text.section(
        "build details",
        t -> buildProperties().forEach((label, value) -> t.property(label, () -> value)));
    text.property("Runtime", this::runtime);
    text.property("Active profiles", this::profiles);
    text.property("SIP modules", this::sipModules);
    text.property("SIP features", this::sipFeatures);
  }

  private String sipFrameworkVersion() {
    return build
        .map(properties -> resolved(properties.get(SIP_FRAMEWORK_VERSION_KEY)))
        .or(AdapterDetails::sipCoreVersionFromPom)
        .or(() -> Optional.ofNullable(SIPFeature.class.getPackage().getImplementationVersion()))
        .orElse(UNKNOWN);
  }

  /** Additional build properties, plus commit and SHA from git.properties if they are missing. */
  private Map<String, String> buildProperties() {
    var additional =
        new TreeMap<String, String>(Comparator.comparing(AdapterDetails::buildKeyRank));
    build.ifPresent(
        properties ->
            StreamSupport.stream(properties.spliterator(), false)
                .filter(entry -> !STANDARD_BUILD_KEYS.contains(entry.getKey()))
                .filter(entry -> resolved(entry.getValue()) != null)
                .forEach(entry -> additional.put(entry.getKey(), entry.getValue())));
    git.ifPresent(
        properties -> {
          if (!additional.containsKey(COMMIT_KEY) && properties.getShortCommitId() != null) {
            additional.put(COMMIT_KEY, withBranch(properties.getShortCommitId(), properties));
          }
          if (!additional.containsKey(SHA_KEY) && properties.getCommitId() != null) {
            additional.put(SHA_KEY, properties.getCommitId());
          }
        });

    var labelled = new LinkedHashMap<String, String>();
    additional.forEach(
        (key, value) -> labelled.put(BUILD_KEY_LABELS.getOrDefault(key, "Build " + key), value));
    return labelled;
  }

  /** Sorts commit and SHA first, and the other build properties by name. */
  private static String buildKeyRank(String key) {
    return switch (key) {
      case COMMIT_KEY -> "0";
      case SHA_KEY -> "1";
      default -> "2" + key;
    };
  }

  private static String withBranch(String commit, GitProperties properties) {
    String branch = properties.getBranch();
    return branch == null ? commit : commit + " (branch " + branch + ")";
  }

  private String runtime() {
    var parts = new ArrayList<String>();
    parts.add("Java " + Runtime.version() + vendor());
    parts.add("Spring Boot " + SpringBootVersion.getVersion());
    optionalBean(applicationContext, CamelContext.class)
        .ifPresent(camelContext -> parts.add("Apache Camel " + camelContext.getVersion()));
    return String.join(", ", parts);
  }

  private static String vendor() {
    String vendor = System.getProperty("java.vendor");
    return vendor == null ? "" : " (" + vendor + ")";
  }

  private String profiles() {
    var environment = applicationContext.getEnvironment();
    String[] profiles = environment.getActiveProfiles();
    if (profiles.length == 0) {
      return String.join(", ", environment.getDefaultProfiles()) + " (no active profile)";
    }
    return String.join(", ", profiles);
  }

  private String sipModules() {
    var active = new ArrayList<String>();
    var inactive = new ArrayList<String>();
    var classLoader = applicationContext.getClassLoader();
    SIP_MODULES.forEach(
        (module, autoConfiguration) -> {
          if (!ClassUtils.isPresent(autoConfiguration, classLoader)) {
            return;
          }
          var type = ClassUtils.resolveClassName(autoConfiguration, classLoader);
          if (applicationContext.getBeanNamesForType(type, true, false).length > 0) {
            active.add(module);
          } else {
            inactive.add(module);
          }
        });
    String modules = active.isEmpty() ? "none" : String.join(", ", active);
    return inactive.isEmpty()
        ? modules
        : modules + " (on the classpath, but not active: " + String.join(", ", inactive) + ")";
  }

  private String sipFeatures() {
    String features =
        Arrays.stream(applicationContext.getBeanNamesForAnnotation(SIPFeature.class))
            .map(bean -> applicationContext.findAnnotationOnBean(bean, SIPFeature.class))
            .filter(Objects::nonNull)
            .map(AdapterDetails::describeFeature)
            .distinct()
            .sorted()
            .collect(Collectors.joining(", "));
    return features.isEmpty() ? "none" : features;
  }

  private static String describeFeature(SIPFeature feature) {
    return feature.name()
        + " "
        + Arrays.stream(feature.versions())
            .mapToObj(version -> "v" + version)
            .collect(Collectors.joining("/"));
  }

  private static Optional<String> sipCoreVersionFromPom() {
    var resource =
        new ClassPathResource(SIP_CORE_POM_PROPERTIES, AdapterDetails.class.getClassLoader());
    if (!resource.exists()) {
      return Optional.empty();
    }
    try {
      return Optional.ofNullable(
          resolved(PropertiesLoaderUtils.loadProperties(resource).getProperty("version")));
    } catch (IOException e) {
      log.debug("Could not read {}", SIP_CORE_POM_PROPERTIES, e);
      return Optional.empty();
    }
  }

  private static <T> Optional<T> optionalBean(ApplicationContext context, Class<T> type) {
    try {
      return Optional.ofNullable(context.getBeanProvider(type).getIfUnique());
    } catch (Exception | LinkageError e) {
      log.debug("Could not get the {} for the startup info", type.getSimpleName(), e);
      return Optional.empty();
    }
  }

  private static String firstResolved(String... values) {
    return Arrays.stream(values)
        .map(AdapterDetails::resolved)
        .filter(Objects::nonNull)
        .findFirst()
        .orElse(null);
  }

  /**
   * Returns the value, or <code>null</code> if it is empty or an unresolved Maven placeholder, like
   * <code>${env.GIT_COMMIT}</code> when the build did not set the variable.
   */
  private static String resolved(String value) {
    if (value == null || value.isBlank() || value.contains("${")) {
      return null;
    }
    return value;
  }
}
