/**
 * SIP Test Kit, which tests an adapter based on test case definitions while mocking all external
 * endpoints.
 *
 * <p>To run the test cases, create a test class in the adapter that extends {@link SIPBatchTest}.
 * The test cases are defined in a YAML file with the sections {@code WHEN-execute}, {@code
 * WITH-mocks} and {@code THEN-expect}.
 *
 * @see one.x1f.sip.foundation.testkit.configurationproperties.models
 */
package one.x1f.sip.foundation.testkit;
