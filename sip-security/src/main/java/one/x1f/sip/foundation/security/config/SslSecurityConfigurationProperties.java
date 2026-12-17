package one.x1f.sip.foundation.security.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

/**
 * Configuration properties of the SSL settings of sip-security.
 *
 * <p>sip-security-default-config.yaml maps these keys onto the server.ssl keys of Spring Boot and
 * the camel.ssl.config keys of Camel. The framework does not read the keys through this class. It
 * describes them, so that the configuration metadata for IDEs contains them.
 */
@Data
@Configuration
@ConfigurationProperties("sip.security.ssl")
public class SslSecurityConfigurationProperties {
  /** Turns on SSL for the adapter's HTTP server. */
  private boolean enabled = false;

  /** SSL settings of the adapter's HTTP server. */
  private Server server = new Server();

  /**
   * SSL settings for outgoing calls of Camel's https component. Each key defaults to the matching
   * server key.
   */
  private Client client = new Client();

  /** Whether the HTTP server asks for client certificates. */
  public enum ClientAuth {
    /** Client certificates are not requested. */
    NONE,
    /** Client certificates are requested, but not required. */
    WANT,
    /** Client certificates are required. */
    NEED
  }

  @Data
  public static class Server {
    /** Whether the server asks for client certificates. */
    private ClientAuth clientAuth = ClientAuth.NONE;

    /** Location of the server keystore. */
    private String keyStore;

    /** Password of the server keystore. */
    private String keyStorePassword;

    /** Type of the server keystore, for example PKCS12 or JKS. */
    private String keyStoreType;

    /** Alias of the key in the server keystore. */
    private String keyAlias;

    /** Password of the key in the server keystore. */
    private String keyPassword;
  }

  @Data
  public static class Client {
    /**
     * Makes Camel's https component use the client keystore for outgoing calls. When false, SIP
     * leaves the SSL settings of that component alone.
     */
    private boolean enabled = false;

    /**
     * Location of the client keystore. Also used as the truststore for outgoing calls. Defaults to
     * sip.security.ssl.server.key-store.
     */
    private String keyStore;

    /** Password of the client keystore. Defaults to sip.security.ssl.server.key-store-password. */
    private String keyStorePassword;

    /** Type of the client keystore. Defaults to sip.security.ssl.server.key-store-type. */
    private String keyStoreType;

    /** Alias of the key in the client keystore. Defaults to sip.security.ssl.server.key-alias. */
    private String keyAlias;

    /**
     * Password of the key in the client keystore. Defaults to sip.security.ssl.server.key-password.
     */
    private String keyPassword;
  }
}
