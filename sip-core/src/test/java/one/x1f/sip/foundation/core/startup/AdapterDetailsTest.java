package one.x1f.sip.foundation.core.startup;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Properties;
import org.junit.jupiter.api.Test;
import org.springframework.boot.info.BuildProperties;
import org.springframework.boot.info.GitProperties;
import org.springframework.context.support.GenericApplicationContext;

class AdapterDetailsTest {

  @Test
  void WHEN_build_info_contains_commit_and_sha_THEN_they_are_listed() {
    var build = new Properties();
    build.setProperty("name", "my-adapter");
    build.setProperty("version", "1.2.3");
    build.setProperty("time", "2026-12-17T08:15:30Z");
    build.setProperty("sipFrameworkVersion", "5.0.0");
    build.setProperty("commit", "3f2a9c1");
    build.setProperty("sha", "3f2a9c1e5b7d");
    build.setProperty("pipeline", "${env.PIPELINE_ID}");

    var text = render(build, null);

    assertThat(text)
        .contains("Name             my-adapter")
        .contains("Version          1.2.3")
        .contains("SIP Framework    5.0.0")
        .contains("Build time       2026-12-17T08:15:30Z")
        .contains("Build commit     3f2a9c1")
        .contains("Build SHA        3f2a9c1e5b7d")
        .doesNotContain("pipeline")
        .doesNotContain("Build info");
    assertThat(text.indexOf("Build commit")).isLessThan(text.indexOf("Build SHA"));
  }

  @Test
  void WHEN_build_info_has_no_commit_THEN_commit_from_git_properties_is_listed() {
    var build = new Properties();
    build.setProperty("name", "my-adapter");
    build.setProperty("version", "1.2.3");
    var git = new Properties();
    git.setProperty("branch", "main");
    git.setProperty("commit.id", "3f2a9c1e5b7d0000000000000000000000000000");
    git.setProperty("commit.id.abbrev", "3f2a9c1");

    var text = render(build, git);

    assertThat(text)
        .contains("Build commit     3f2a9c1 (branch main)")
        .contains("Build SHA        3f2a9c1e5b7d0000000000000000000000000000");
  }

  @Test
  void WHEN_name_and_version_are_known_THEN_title_contains_both() {
    var build = new Properties();
    build.setProperty("name", "my-adapter");
    build.setProperty("version", "1.2.3");

    assertThat(new AdapterDetails(context(build, null)).title()).contains("my-adapter 1.2.3");
  }

  private static String render(Properties build, Properties git) {
    var text = new StartupInfoText();
    new AdapterDetails(context(build, git)).writeTo(text);
    return text.toString();
  }

  private static GenericApplicationContext context(Properties build, Properties git) {
    var context = new GenericApplicationContext();
    context.registerBean(BuildProperties.class, () -> new BuildProperties(build));
    if (git != null) {
      context.registerBean(GitProperties.class, () -> new GitProperties(git));
    }
    context.refresh();
    return context;
  }
}
