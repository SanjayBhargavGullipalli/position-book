package com.positionbook.service.processing;

import com.positionbook.constants.ErrorMessages;
import com.positionbook.exception.InvalidTradeException;
import com.positionbook.exception.TradeConflictException;
import com.positionbook.model.TradeAction;
import com.positionbook.model.TradeEvent;
import com.positionbook.model.TradeRequest;
import org.springframework.stereotype.Component;

import java.util.Set;

/**
 * Handles BUY and SELL. The quantity must be 1 or more and the correlation ID unused. The quantity is
 * always positive, and the action decides the direction. A trade identical to a saved one is a
 * replay of that trade, for example a retry after a lost response, and is accepted without being
 * applied again.
 *
 * @author Sanjay Bhargav Gullipalli
 */
@Component
public class BuySellHandler implements TradeEventHandler {

	/**
	 * BUY and SELL.
	 */
	@Override
	public Set<TradeAction> supportedActions() {
		return Set.of(TradeAction.BUY, TradeAction.SELL);
	}

	/**
	 * Rejects a missing or too small quantity (400) and a correlation ID used by a different trade (409).
	 * An exact replay of a saved trade changes nothing. Otherwise stages the event.
	 */
	@Override
	public void handle(TradeRequest request, TradeStaging batch) {
		Long quantity = request.quantity();
		if (quantity == null || quantity < 1) {
			throw new InvalidTradeException(ErrorMessages.QUANTITY_TOO_SMALL.formatted(request.correlationId()));
		}
		TradeEvent event = new TradeEvent(request.correlationId(), request.action(), request.key(), quantity);
		if (batch.replay(event)) {
			return;
		}
		if (batch.findTrade(request.correlationId()).isPresent()) {
			throw new TradeConflictException(ErrorMessages.CORRELATION_ID_ALREADY_USED.formatted(request.correlationId()));
		}
		batch.stage(event, event.signedQuantity());
	}

}
