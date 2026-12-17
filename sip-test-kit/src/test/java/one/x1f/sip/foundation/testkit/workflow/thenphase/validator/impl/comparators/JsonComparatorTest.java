package one.x1f.sip.foundation.testkit.workflow.thenphase.validator.impl.comparators;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;

class JsonComparatorTest {

  private final JsonComparator subject = new JsonComparator();

  @Test
  void When_compare_With_SameContentInDifferentOrder_Expect_Equal() {
    // act
    ComparatorResult result = subject.compare("{\"a\":1,\"b\":\"x\"}", "{\"b\":\"x\",\"a\":1}");

    // assert
    assertThat(result.getStatus()).isTrue();
  }

  @Test
  void When_compare_With_DifferentValue_Expect_NotEqualWithDifference() {
    // act
    ComparatorResult result = subject.compare("{\"a\":1}", "{\"a\":2}");

    // assert
    assertThat(result.getStatus()).isFalse();
    assertThat(result.getFailureDescription()).contains("a=(1, 2)");
  }

  @Test
  void When_compare_With_NoJson_Expect_IncompatibleStringComparator() {
    // act + assert
    assertThatThrownBy(() -> subject.compare("plain text", "{\"a\":1}"))
        .isInstanceOf(IncompatibleStringComparator.class);
  }
}
