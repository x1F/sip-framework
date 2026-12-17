package one.x1f.sip.foundation.soap.utils;

import static org.apache.camel.language.constant.ConstantLanguage.constant;

import one.x1f.sip.foundation.core.declarative.model.MarshallerDefinition;
import org.apache.camel.component.cxf.common.message.CxfConstants;
import org.apache.camel.spi.DataFormat;
import org.apache.commons.lang3.StringUtils;

/**
 * Factory for {@link MarshallerDefinition}s that prepare a request for a SOAP service call via
 * Camel CXF.
 *
 * <p>Used by {@link
 * one.x1f.sip.foundation.soap.declarative.connector.SoapOperationOutboundConnectorBase}.
 */
public interface OutboundSOAPMarshallerDefinition extends MarshallerDefinition {

  /**
   * Creates a marshaller definition that sets the SOAP operation to call and marshals the body with
   * the given data format. If an address is given, it overrides the destination address of the SOAP
   * endpoint.
   *
   * @param dataFormat Data format used to marshal the body
   * @param operationName Name of the SOAP operation to call
   * @param address Address of the SOAP service, ignored if empty
   * @return Marshaller definition
   */
  static MarshallerDefinition forDataFormatWithOperationAndAddress(
      final DataFormat dataFormat, String operationName, String address) {
    return route -> {
      if (StringUtils.isNotEmpty(address)) {
        route.setHeader(CxfConstants.DESTINATION_OVERRIDE_URL, constant(address));
      }
      forDataFormatWithOperation(dataFormat, operationName).accept(route);
    };
  }

  /**
   * Creates a marshaller definition that sets the SOAP operation to call and marshals the body with
   * the given data format.
   *
   * @param dataFormat Data format used to marshal the body
   * @param operationName Name of the SOAP operation to call
   * @return Marshaller definition
   */
  static MarshallerDefinition forDataFormatWithOperation(
      final DataFormat dataFormat, String operationName) {
    return route ->
        route.setHeader(CxfConstants.OPERATION_NAME, constant(operationName)).marshal(dataFormat);
  }
}
