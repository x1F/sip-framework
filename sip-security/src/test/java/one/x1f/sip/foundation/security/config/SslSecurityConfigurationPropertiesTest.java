package one.x1f.sip.foundation.security.config;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.util.Map;
import one.x1f.sip.foundation.security.config.SslSecurityConfigurationProperties.ClientAuth;
import org.junit.jupiter.api.Test;
import org.springframework.boot.context.properties.bind.Binder;
import org.springframework.boot.env.YamlPropertySourceLoader;
import org.springframework.core.env.MapPropertySource;
import org.springframework.core.env.StandardEnvironment;
import org.springframework.core.io.ClassPathResource;

class SslSecurityConfigurationPropertiesTest {

  @Test
  void When_BindingShippedDefaults_Expect_SslDisabledAndNoClientAuth() throws IOException {
    // act
    SslSecurityConfigurationProperties subject = bind(Map.of());

    // assert
    assertThat(subject.isEnabled()).isFalse();
    assertThat(subject.getServer().getClientAuth()).isEqualTo(ClientAuth.NONE);
    assertThat(subject.getClient().isEnabled()).isFalse();
  }

  @Test
  void When_BindingAdapterSettings_Expect_ClientKeysDefaultToServerKeys() throws IOException {
    // act
    SslSecurityConfigurationProperties subject =
        bind(
            Map.of(
                "sip.security.ssl.server.client-auth", "need",
                "sip.security.ssl.server.key-store", "classpath:keystore.p12",
                "sip.security.ssl.server.key-alias", "springboot"));

    // assert
    assertThat(subject.getServer().getClientAuth()).isEqualTo(ClientAuth.NEED);
    assertThat(subject.getClient().getKeyStore()).isEqualTo("classpath:keystore.p12");
    assertThat(subject.getClient().getKeyAlias()).isEqualTo("springboot");
  }

  @Test
  void When_BindingUpperCaseClientAuth_Expect_EnumValue() throws IOException {
    // act
    SslSecurityConfigurationProperties subject =
        bind(Map.of("sip.security.ssl.server.client-auth", "WANT"));

    // assert
    assertThat(subject.getServer().getClientAuth()).isEqualTo(ClientAuth.WANT);
  }

  private static SslSecurityConfigurationProperties bind(Map<String, Object> adapterProperties)
      throws IOException {
    StandardEnvironment environment = new StandardEnvironment();
    environment.getPropertySources().addLast(new MapPropertySource("adapter", adapterProperties));
    new YamlPropertySourceLoader()
        .load("sipSecurityDefaults", new ClassPathResource("sip-security-default-config.yaml"))
        .forEach(environment.getPropertySources()::addLast);
    return Binder.get(environment)
        .bind("sip.security.ssl", SslSecurityConfigurationProperties.class)
        .get();
  }
}
