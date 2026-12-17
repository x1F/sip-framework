package one.x1f.sip.foundation.core.startup;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class AdapterStructureTest {

  @Test
  void WHEN_endpoint_contains_credentials_THEN_they_are_not_shown() {
    assertThat(AdapterStructure.sanitize("ftp://admin:secret@example.com/inbox?password=other"))
        .doesNotContain("secret")
        .doesNotContain("other")
        .contains("example.com/inbox");
  }

  @Test
  void WHEN_endpoint_has_no_query_THEN_it_is_shown_unchanged() {
    assertThat(AdapterStructure.sanitize("file://target/greetings"))
        .isEqualTo("file://target/greetings");
  }
}
