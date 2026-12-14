package com.positionbook.service;

import com.positionbook.model.BatchResult;
import com.positionbook.model.Position;
import com.positionbook.model.PositionKey;
import com.positionbook.model.TradeEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

/** Everything the position book writes to the log, so the service stays about behaviour. */
@Component
public class TradeAuditLogger {

	private static final Logger log = LoggerFactory.getLogger(TradeAuditLogger.class);

	void applied(BatchResult result) {
		result.appliedEvents().forEach(applied -> {
			TradeEvent event = applied.event();
			log.debug("Trade {} {} {} on {}/{}, position now {}", event.id(), event.action(), event.quantity(),
					event.key().account(), event.key().security(), applied.quantityAfter());
		});
		log.info("Applied {} trade events", result.appliedEvents().size());
		if (log.isDebugEnabled()) {
			result.positions().forEach(position -> log.debug("{}", describe(position)));
		}
	}

	void rejected(int eventCount, String reason) {
		log.warn("Rejected batch of {} trade events: {}", eventCount, reason);
	}

	void notFound(PositionKey key) {
		log.debug("No position for {}/{}", key.account(), key.security());
	}

	/** A position and its drilldown, laid out as in the sample event streams. */
	private static String describe(Position position) {
		StringBuilder text = new StringBuilder("Position %s %s %d".formatted(
				position.key().account(), position.key().security(), position.quantity()));
		position.events().forEach(event -> text.append("%n    [id: %d, %s, %s, %s, %d]".formatted(
				event.id(), event.action(), event.key().account(), event.key().security(), event.quantity())));
		return text.toString();
	}

}
