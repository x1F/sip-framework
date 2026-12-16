package one.x1f.sip.foundation.testkit.config;

import static one.x1f.sip.foundation.testkit.util.TestKitHelper.parseExchangeProperties;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import one.x1f.sip.foundation.testkit.configurationproperties.TestCaseDefinition;
import one.x1f.sip.foundation.testkit.configurationproperties.models.EndpointProperties;
import one.x1f.sip.foundation.testkit.workflow.TestExecutionStatus;
import one.x1f.sip.foundation.testkit.workflow.reporting.model.MockReport;
import org.apache.camel.CamelContext;
import org.apache.camel.Exchange;
import org.apache.commons.collections4.IterableUtils;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class TestExecutionStatusFactory {
  private final CamelContext camelContext;

  TestExecutionStatus generateTestReport(TestCaseDefinition testCaseDefinition) {
    String testName = testCaseDefinition.getTitle();
    return new TestExecutionStatus()
        .setTestName(testName)
        .setExpectedAdapterResponse(getExpectedAdapterResponse(testCaseDefinition))
        .setMockReports(getMockReports(testCaseDefinition));
  }

  private Map<String, MockReport> getMockReports(TestCaseDefinition testCaseDefinition) {
    List<EndpointProperties> expectedEndpointResponses =
        expectedEndpointResponses(testCaseDefinition);
    Map<String, MockReport> reportMap = new HashMap<>();
    expectedEndpointResponses.forEach(
        endpointProperty ->
            reportMap.put(
                endpointProperty.getEndpointId(),
                new MockReport()
                    .setExpected(parseExchangeProperties(endpointProperty, camelContext))));
    return reportMap;
  }

  private Exchange getExpectedAdapterResponse(TestCaseDefinition testCaseDefinition) {
    String startingEndpoint = testCaseDefinition.getWhenExecute().getEndpointId();
    String startingConnector = testCaseDefinition.getWhenExecute().getConnectorId();
    EndpointProperties endpointProperties =
        IterableUtils.find(
            testCaseDefinition.getThenExpect(),
            endpoint ->
                isSameId(startingEndpoint, endpoint.getEndpointId())
                    || isSameId(startingConnector, endpoint.getConnectorId()));
    return parseExchangeProperties(endpointProperties, camelContext);
  }

  private List<EndpointProperties> expectedEndpointResponses(
      TestCaseDefinition testCaseDefinition) {
    String expectedAdapterResponseId = testCaseDefinition.getWhenExecute().getEndpointId();
    String expectedAdapterConnectorId = testCaseDefinition.getWhenExecute().getConnectorId();
    return testCaseDefinition.getThenExpect().isEmpty()
        ? new ArrayList<>()
        : testCaseDefinition.getThenExpect().stream()
            .filter(
                endpointProperties ->
                    !isSameId(expectedAdapterResponseId, endpointProperties.getEndpointId())
                        && !isSameId(
                            expectedAdapterConnectorId, endpointProperties.getConnectorId()))
            .toList();
  }

  // connectorId is only set if declarative structure is used, so a missing id never matches
  private static boolean isSameId(String expectedId, String actualId) {
    return expectedId != null && expectedId.equals(actualId);
  }
}
