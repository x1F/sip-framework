package one.x1f.sip.foundation.testkit.workflow.reporting.model;

import lombok.Getter;

/** Outcome of the validation of an endpoint in a test report */
public enum EndpointValidationOutcome {
  /** Validation was successful */
  SUCCESSFUL("successful"),
  /** Validation failed */
  UNSUCCESSFUL("unsuccessful"),
  /** Validation was not executed */
  SKIPPED("skipped");

  @Getter private String name;

  EndpointValidationOutcome(String name) {
    this.name = name;
  }

  @Override
  public String toString() {
    return name;
  }
}
