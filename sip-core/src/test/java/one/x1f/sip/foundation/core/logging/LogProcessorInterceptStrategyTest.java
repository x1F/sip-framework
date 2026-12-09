package one.x1f.sip.foundation.core.logging;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;

import org.apache.camel.CamelContext;
import org.apache.camel.Processor;
import org.apache.camel.processor.WrapProcessor;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Answers;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class LogProcessorInterceptStrategyTest {
  private static LogProcessorInterceptStrategy subject;

  @Mock(answer = Answers.RETURNS_DEEP_STUBS)
  private static CamelContext camelContext;

  @BeforeAll
  static void setup() {
    subject = new LogProcessorInterceptStrategy();
  }

  @Test
  void When_ProcessorIsNotLogProcessor_Expect_ProcessorIsNotChanged() {
    // arrange
    Processor notLogProcessor = mock(Processor.class);

    // act
    Processor processor =
        subject.wrapProcessorInInterceptors(camelContext, null, notLogProcessor, null);

    // assert
    assertThat(processor).isEqualTo(notLogProcessor);
  }

  @Test
  void When_ProcessorIsWrappedNotLogProcessor_Expect_ProcessorIsNotChanged() {
    // arrange
    Processor notLogProcessor = mock(WrapProcessor.class);

    // act
    Processor processor =
        subject.wrapProcessorInInterceptors(camelContext, null, notLogProcessor, null);

    // assert
    assertThat(processor).isEqualTo(notLogProcessor);
  }
}
