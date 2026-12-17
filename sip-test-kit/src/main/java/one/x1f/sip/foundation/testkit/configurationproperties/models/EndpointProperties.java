package one.x1f.sip.foundation.testkit.configurationproperties.models;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/** Class that defines an element of a test. Each element holds a {@link MessageProperties} */
@Data
@AllArgsConstructor
@NoArgsConstructor
public class EndpointProperties {
  private String endpointId;

  private String connectorId;

  private MessageProperties requestMessage = new MessageProperties();

  /**
   * Sets the message sent to the adapter, used for the {@code with} key in {@code WHEN-execute}
   *
   * @param message Message to set
   */
  public void setWith(MessageProperties message) {
    this.setRequestMessage(message);
  }

  /**
   * Sets the message returned by a mock, used for the {@code returning} key in {@code WITH-mocks}
   *
   * @param message Message to set
   */
  public void setReturning(MessageProperties message) {
    this.setRequestMessage(message);
  }

  /**
   * Sets the expected message, used for the {@code having} key in {@code THEN-expect}
   *
   * @param message Message to set
   */
  public void setHaving(MessageProperties message) {
    this.setRequestMessage(message);
  }
}
