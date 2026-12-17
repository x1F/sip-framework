/**
 * Authentication of incoming HTTP requests.
 *
 * <p>Requests are authenticated by the {@link CompositeAuthenticationFilter}, which requires all
 * authentication providers configured for an endpoint to succeed. Providers extend {@link
 * SIPAuthenticationProvider} and are enabled via the {@code sip.security.authentication}
 * configuration.
 *
 * @see one.x1f.sip.foundation.security.authentication.basic
 * @see one.x1f.sip.foundation.security.authentication.x509
 */
package one.x1f.sip.foundation.security.authentication;
