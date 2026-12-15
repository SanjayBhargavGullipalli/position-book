package com.positionbook.service;

import ch.qos.logback.classic.Level;
import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.read.ListAppender;
import com.positionbook.exception.InvalidTradeException;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.slf4j.LoggerFactory;

import static com.positionbook.model.TradeAction.BUY;
import static com.positionbook.model.TradeAction.CANCEL;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * @author Sanjay Bhargav Gullipalli
 */
class TradeAuditLoggerTest extends ServiceTestSupport {

	private final Logger logger = (Logger) LoggerFactory.getLogger(TradeAuditLogger.class);
	private final ListAppender<ILoggingEvent> appender = new ListAppender<>();
	private Level originalLevel;

	@BeforeEach
	void captureLog() {
		originalLevel = logger.getLevel();
		logger.setLevel(Level.DEBUG);
		appender.start();
		logger.addAppender(appender);
	}

	@AfterEach
	void restoreLog() {
		logger.detachAppender(appender);
		logger.setLevel(originalLevel);
	}

	@Test
	void logsEachEventAndTheDrilldownAtDebug() {
		apply(event(1, BUY, "ACC1", "SEC1", 100));

		assertThat(appender.list).extracting(ILoggingEvent::getFormattedMessage).containsExactly(
				"Event 1 (correlation id 1) BUY 100 on ACC1/SEC1, position now 100",
				"Applied 1 trade events",
				"Position ACC1 SEC1 100" + System.lineSeparator() + "    [seq: 1, correlation id: 1, BUY, ACC1, SEC1, 100]");
	}

	@Test
	void logsOnlyTheSummaryAtInfo() {
		logger.setLevel(Level.INFO);

		apply(event(1, BUY, "ACC1", "SEC1", 100));

		assertThat(appender.list).extracting(ILoggingEvent::getFormattedMessage)
				.containsExactly("Applied 1 trade events");
	}

	@Test
	void warnsWithTheReasonWhenARequestIsRejected() {
		assertThatThrownBy(() -> apply(event(9, CANCEL, "ACC1", "SEC1", 0)))
				.isInstanceOf(InvalidTradeException.class);

		assertThat(appender.list).singleElement().satisfies(entry -> {
			assertThat(entry.getLevel()).isEqualTo(Level.WARN);
			assertThat(entry.getFormattedMessage())
					.isEqualTo("Rejected batch of 1 trade events: Correlation id 9: there is no trade to cancel");
		});
	}

}
