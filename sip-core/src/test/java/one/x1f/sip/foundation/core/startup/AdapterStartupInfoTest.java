package one.x1f.sip.foundation.core.startup;

import static org.assertj.core.api.Assertions.assertThat;

import one.x1f.sip.foundation.core.apps.declarative.ProcessOrchestrationAdapter;
import org.apache.camel.test.spring.junit5.CamelSpringBootTest;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.test.annotation.DirtiesContext;

@CamelSpringBootTest
@SpringBootTest(classes = {ProcessOrchestrationAdapter.class})
@ExtendWith(OutputCaptureExtension.class)
@DirtiesContext
class AdapterStartupInfoTest {

  @Autowired private AdapterStartupInfoLogger startupInfoLogger;

  @Test
  void WHEN_adapter_is_started_THEN_adapter_details_and_structure_are_logged(
      CapturedOutput output) {
    startupInfoLogger.logStartupInfo();

    assertThat(output)
        .contains("started and ready")
        .contains("SIP modules      sip-core")
        .contains("Runtime          Java ")
        .contains(
            "1 connector group, 3 integration scenarios, 1 composite process, 6 connectors"
                + " (3 inbound, 3 outbound)")
        .contains(
            "getPartnerDebtByName  (request PartnerNameRequest, response DebtResponse, custom"
                + " orchestration)",
            "consumed by",
            "composite process GetCustomerDebtByNameOrchestrator  (calls getPartnerByName,"
                + " getPartnerDebtById)",
            "composite process GetCustomerDebtByNameOrchestrator  (serves getPartnerDebtByName)",
            "Composite processes",
            "GetCustomerDebtByNameOrchestrator  serves scenario getPartnerDebtByName, calls"
                + " getPartnerByName, getPartnerDebtById",
            "Connector groups",
            "inbound  GetPartnerByNameInConnector → getPartnerByName",
            "outbound getPartnerByNameOutConnector ← getPartnerByName",
            "endpoint  log://getPartnerByNameOutConnector");
  }
}
