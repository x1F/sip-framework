package one.x1f.sip.foundation.testkit.util;

import static one.x1f.sip.foundation.core.declarative.RoutesRegistry.SIP_ENDPOINT_PROCESSOR_SUFFIX;
import static one.x1f.sip.foundation.core.proxies.ProcessorProxy.TEST_MODE_HEADER;
import static one.x1f.sip.foundation.testkit.workflow.whenphase.routeinvoker.RouteInvoker.TEST_NAME_HEADER;
import static one.x1f.sip.foundation.testkit.workflow.whenphase.routeinvoker.impl.DirectRouteInvoker.CONNECTOR_ID_EXCHANGE_PROPERTY;
import static org.apache.camel.builder.ExchangeBuilder.anExchange;

import java.io.Serial;
import java.util.List;
import lombok.extern.slf4j.Slf4j;
import one.x1f.sip.foundation.core.util.SIPExchangeHelper;
import one.x1f.sip.foundation.core.util.exception.SIPFrameworkException;
import one.x1f.sip.foundation.testkit.configurationproperties.models.EndpointProperties;
import one.x1f.sip.foundation.testkit.configurationproperties.models.PayloadProperties;
import one.x1f.sip.foundation.testkit.workflow.givenphase.Mock;
import one.x1f.sip.foundation.testkit.workflow.thenphase.result.ValidationResult;
import org.apache.camel.*;
import org.apache.camel.builder.ExchangeBuilder;
import org.apache.camel.component.jackson3.JacksonDataFormat;
import org.apache.camel.model.*;
import org.apache.camel.model.dataformat.JsonDataFormat;
import org.apache.commons.lang3.StringUtils;
import org.graalvm.polyglot.Context;
import org.graalvm.polyglot.PolyglotException;
import org.graalvm.polyglot.ResourceLimits;
import org.graalvm.polyglot.Value;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.json.JsonMapper;

/** Utility class that changes the {@link Exchange} */
@Slf4j
public class TestKitHelper extends SIPExchangeHelper {
  @Serial private static final long serialVersionUID = 1L;

  /**
   * Prefix that marks an expected body or header value as a JavaScript validation script instead of
   * a literal value
   */
  public static final String EVAL_PREFIX = "eval:";

  private static final ResourceLimits SCRIPT_LIMITS =
      ResourceLimits.newBuilder().statementLimit(1_000_000, null).build();

  /**
   * Get route id from the {@link Exchange}
   *
   * @param exchange that should be mapped
   * @return route id
   */
  public static String getRouteId(Exchange exchange) {
    var endpointId = exchange.getProperty(Mock.ENDPOINT_ID_EXCHANGE_PROPERTY, String.class);
    return endpointId != null ? endpointId.replace(SIP_ENDPOINT_PROCESSOR_SUFFIX, "") : null;
  }

  /**
   * Get camel endpoint based on exchange route id
   *
   * @param exchange for fetching the route id
   * @param camelContext in which endpoints are defined
   * @return {@link Endpoint}
   */
  public static Endpoint resolveEndpoint(Exchange exchange, CamelContext camelContext) {
    Route route = resolveRoute(exchange, camelContext);
    if (route == null) {
      throw SIPFrameworkException.init("Endpoint with id %s was not found", getRouteId(exchange));
    }
    return route.getEndpoint();
  }

  /**
   * Get camel route based on exchange route id
   *
   * @param exchange for fetching the route id
   * @param camelContext in which routes are defined
   * @return {@link Route}
   */
  public static Route resolveRoute(Exchange exchange, CamelContext camelContext) {
    return camelContext.getRoute(getRouteId(exchange));
  }

  /**
   * Get camel consumer based on exchange route id
   *
   * @param exchange for fetching the route id
   * @param camelContext in which consumers are defined
   * @return {@link Route}
   */
  public static Consumer resolveConsumer(Exchange exchange, CamelContext camelContext) {
    return resolveRoute(exchange, camelContext).getConsumer();
  }

  /**
   * Create exchange from test definition
   *
   * @param properties with route id and payload for exchange body
   * @param camelContext camel context
   * @return {@link Exchange}
   */
  public static Exchange parseExchangeProperties(
      EndpointProperties properties, CamelContext camelContext) {
    if (properties == null) {
      return anExchange(camelContext).build();
    }
    ExchangeBuilder exchangeBuilder =
        anExchange(camelContext)
            .withBody(getValueOrEval(properties.getRequestMessage().getEvaluatedBody()));
    properties
        .getRequestMessage()
        .getHeaders()
        .forEach(
            (key, value) -> {
              var evaluated = getValueOrEval(value);
              exchangeBuilder.withHeader(key, evaluated);
            });
    exchangeBuilder.withProperty(Mock.ENDPOINT_ID_EXCHANGE_PROPERTY, properties.getEndpointId());
    exchangeBuilder.withProperty(CONNECTOR_ID_EXCHANGE_PROPERTY, properties.getConnectorId());
    return exchangeBuilder.build();
  }

  /**
   * Create exchange from test definition and evaluate scripts.
   *
   * <p>In contrast to {@link #parseExchangeProperties(EndpointProperties, CamelContext)}, payloads
   * defined via <code>eval</code> are evaluated immediately using {@link #evaluateScript(String)},
   * and the result is placed in the body or header of the exchange.
   *
   * @param properties with route id and payload for exchange body
   * @param camelContext camel context
   * @return {@link Exchange}
   */
  public static Exchange parseAndEvaluateExchangeProperties(
      EndpointProperties properties, CamelContext camelContext) {
    if (properties == null) {
      return anExchange(camelContext).build();
    }
    ExchangeBuilder exchangeBuilder =
        anExchange(camelContext)
            .withBody(getValueOrEvaluateScript(properties.getRequestMessage().getEvaluatedBody()));
    properties
        .getRequestMessage()
        .getHeaders()
        .forEach(
            (key, value) -> {
              var evaluated = getValueOrEvaluateScript(value);
              exchangeBuilder.withHeader(key, evaluated);
            });
    exchangeBuilder.withProperty(Mock.ENDPOINT_ID_EXCHANGE_PROPERTY, properties.getEndpointId());
    exchangeBuilder.withProperty(CONNECTOR_ID_EXCHANGE_PROPERTY, properties.getConnectorId());
    return exchangeBuilder.build();
  }

  private static String getValueOrEval(PayloadProperties payloadProperties) {
    String jsScript = payloadProperties.getEval();
    if (StringUtils.isNotEmpty(jsScript)) {
      return EVAL_PREFIX + jsScript;
    }
    return payloadProperties.getValue();
  }

  private static String getValueOrEvaluateScript(PayloadProperties payloadProperties) {
    String jsScript = payloadProperties.getEval();
    if (StringUtils.isNotEmpty(jsScript)) {
      return evaluateScript(jsScript);
    }
    return payloadProperties.getValue();
  }

  /**
   * Evaluates a JavaScript expression using the GraalVM polyglot engine, without access to the host
   * environment.
   *
   * @param jsScript JavaScript expression
   * @return Result of the script as string, or <code>null</code> if the script returns no value
   * @throws SIPFrameworkException if the script fails or returns an unsupported type
   */
  public static String evaluateScript(String jsScript) {
    try (Context context =
        Context.newBuilder()
            .allowAllAccess(false)
            .option("engine.WarnInterpreterOnly", "false")
            .build()) {
      Value value = context.eval("js", jsScript);
      if (value == null || value.isNull()) {
        return null;
      }
      if (value.isBoolean()) {
        return String.valueOf(value.asBoolean());
      }
      if (value.isNumber()) {
        if (value.fitsInInt()) return String.valueOf(value.asInt());
        if (value.fitsInLong()) return String.valueOf(value.asLong());
        return String.valueOf(value.asDouble());
      }
      if (value.isString()) {
        return value.asString();
      }
      return value.toString();

    } catch (PolyglotException e) {
      throw SIPFrameworkException.init(
          "Script threw an exception [%s]: %s", e.getMessage(), jsScript, e);
    } catch (ClassCastException | UnsupportedOperationException e) {
      throw SIPFrameworkException.init(
          "Script returned an unexpected type [%s]: %s", e.getMessage(), jsScript, e);
    }
  }

  public static ValidationResult evaluateValidationScript(String jsScript, String input) {
    try (Context context =
        Context.newBuilder("js")
            .allowAllAccess(false)
            .resourceLimits(SCRIPT_LIMITS)
            .option("engine.WarnInterpreterOnly", "false")
            .build()) {
      context.getBindings("js").putMember("input", input);
      Value value = context.eval("js", jsScript);
      if (value.isString()) {
        return new ValidationResult(true, value.asString());
      }
      if (!value.isBoolean()) {
        return new ValidationResult(
            false, "Validation script must return string or boolean, but returned: " + value);
      }
      boolean passed = value.asBoolean();
      return new ValidationResult(
          passed, passed ? "Validation script returned true" : "Validation script returned false");
    } catch (PolyglotException e) {
      return new ValidationResult(false, e.getMessage());
    }
  }

  /**
   * Checks if header is Test Kit specific header
   *
   * @param key of header for checking
   * @return boolean
   */
  public static boolean isTestKitHeader(String key) {
    return key.equals(TEST_NAME_HEADER) || key.equals(TEST_MODE_HEADER);
  }

  /**
   * Converts the JSON body of the exchange to an instance of the given class and sets it as new
   * body.
   *
   * @param inputExchange which body is converted from json to pojo
   * @param mapper for json unmarshalling
   * @param requestModelClass model of the pojo class
   */
  public static void unmarshallExchangeBodyFromJson(
      Exchange inputExchange, JsonMapper mapper, Class<?> requestModelClass) {
    try {
      String jsonPayload = inputExchange.getMessage().getBody(String.class);
      inputExchange.getMessage().setBody(mapper.readValue(jsonPayload, requestModelClass));
    } catch (JacksonException e) {
      throw new SIPFrameworkException(e);
    }
  }

  /**
   * Determines the type a route unmarshals JSON to, by looking for a JSON unmarshal step within the
   * first choice of the route.
   *
   * @param routeDef Route definition to inspect
   * @return Unmarshal type, or <code>null</code> if none is found
   */
  public static Class<?> extractUnmarshalClass(RouteDefinition routeDef) {
    for (ProcessorDefinition<?> output : routeDef.getOutputs()) {
      if (output instanceof ChoiceDefinition choiceDef) {
        return findUnmarshalType(choiceDef.getOutputs());
      }
    }
    return null;
  }

  private static Class<?> findUnmarshalType(List<ProcessorDefinition<?>> outputs) {
    for (ProcessorDefinition<?> output : outputs) {
      if (output instanceof UnmarshalDefinition unmarshalDef) {
        return extractUnmarshalType(unmarshalDef.getDataFormatType());
      }
    }
    return null;
  }

  private static Class<?> extractUnmarshalType(DataFormatDefinition dfDef) {
    if (dfDef instanceof JsonDataFormat jsonDf) {
      return jsonDf.getUnmarshalType();
    }
    if (dfDef != null && dfDef.getDataFormat() instanceof JacksonDataFormat jacksonDf) {
      return jacksonDf.getUnmarshalType();
    }
    return null;
  }
}
