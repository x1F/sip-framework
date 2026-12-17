package one.x1f.sip.foundation.core.util;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertTimeoutPreemptively;

import java.io.IOException;
import java.time.Duration;
import org.junit.jupiter.api.Test;
import org.springframework.core.io.ClassPathResource;

class MarkdownUtilTest {

  @Test
  void GIVEN_classpath_markdown_WHEN_embedding_image_files_VERIFY_result_contains_embedded_image()
      throws IOException {
    final var markdownString =
        MarkdownUtil.readMarkdownFileAndEmbedLocalImages(
            new ClassPathResource("markdown/markdown-embed.md"));

    assertThat(markdownString)
        .isNotBlank()
        .contains("Karte_Odenwaldexpress.png", "/this/file/does/not/exist.jpg")
        .doesNotContain("OdenwaldexpressMudau.jpg", "Commented text type");
  }

  @Test
  void GIVEN_image_with_title_WHEN_embedding_image_files_VERIFY_result_contains_embedded_image()
      throws IOException {
    final var markdownString =
        MarkdownUtil.readMarkdownFileAndEmbedLocalImages(
            new ClassPathResource("markdown/markdown-embed-title.md"));

    assertThat(markdownString)
        .contains("![Bahnhof](data:")
        .doesNotContain("OdenwaldexpressMudau.jpg");
  }

  @Test
  void
      GIVEN_unclosed_image_link_with_many_spaces_WHEN_embedding_VERIFY_no_catastrophic_backtracking() {
    final var markdown = "![a](" + " ".repeat(50_000) + "x";

    assertTimeoutPreemptively(
        Duration.ofSeconds(2),
        () ->
            assertThat(
                    MarkdownUtil.readMarkdownFileAndEmbedLocalImages(
                        new ByteArrayClassPathResource(markdown)))
                .isEqualTo(markdown));
  }

  /** In-memory markdown, resolved like a classpath resource */
  private static class ByteArrayClassPathResource extends ClassPathResource {
    private final String content;

    ByteArrayClassPathResource(String content) {
      super("markdown/in-memory.md");
      this.content = content;
    }

    @Override
    public String getContentAsString(java.nio.charset.Charset charset) {
      return content;
    }
  }
}
