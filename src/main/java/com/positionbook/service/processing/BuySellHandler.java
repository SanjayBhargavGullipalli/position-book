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
 * always positive, and the action decides the direction.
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
	 * Rejects a missing or too small quantity (400) and a reused correlation ID (409),
	 * then stages the event.
	 */
	@Override
	public void handle(TradeRequest request, TradeBatch batch) {
		Long quantity = request.quantity();
		if (quantity == null || quantity < 1) {
			throw new InvalidTradeException(ErrorMessages.QUANTITY_TOO_SMALL.formatted(request.correlationId()));
		}
		if (batch.findTrade(request.correlationId()).isPresent()) {
			throw new TradeConflictException(ErrorMessages.CORRELATION_ID_ALREADY_USED.formatted(request.correlationId()));
		}
		TradeEvent event = new TradeEvent(batch.nextOrderNumber(), request.correlationId(), request.action(), request.key(), quantity);
		batch.stage(event, event.signedQuantity());
	}

}
