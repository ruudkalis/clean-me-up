package com.effcode.clean.me.rest.error;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.junit.jupiter.MockitoExtension;
import org.slf4j.LoggerFactory;
import org.springframework.http.converter.HttpMessageNotReadableException;

import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.read.ListAppender;

@ExtendWith(MockitoExtension.class)
class GlobalExceptionHandlerLoggingTest {

  @InjectMocks
  private GlobalExceptionHandler handler;

  @Test
  void handleMalformedJson_doesNotLogRequestBody() {
    Logger logger = (Logger) LoggerFactory.getLogger(GlobalExceptionHandler.class);
    logger.setLevel(ch.qos.logback.classic.Level.DEBUG);
    ListAppender<ILoggingEvent> appender = new ListAppender<>();
    appender.start();
    logger.addAppender(appender);

    try {
      handler.handleMalformedJson(
          new HttpMessageNotReadableException("{\"adr\":\"secret@example.com\"}", null));

      assertThat(appender.list).hasSize(1);
      assertThat(appender.list.get(0).getLevel().toString()).isEqualTo("DEBUG");
      assertThat(appender.list.get(0).getFormattedMessage()).isEqualTo("Malformed request body");
      assertThat(appender.list.get(0).getFormattedMessage()).doesNotContain("secret@example.com");
      assertThat(appender.list.get(0).getThrowableProxy()).isNull();
    } finally {
      logger.detachAppender(appender);
    }
  }

}
