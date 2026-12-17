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
 * The correlation ID finds the trade. The account and security of a cancel must match that trade,
 * and the quantity is meaningless.
 *
 * @author Sanjay Bhargav Gullipalli
 */
@Component
public class CancelHandler implements TradeEventHandler {

	/**
	 * CANCEL.
	 */
	@Override
	public Set<TradeAction> supportedActions() {
		return Set.of(TradeAction.CANCEL);
	}

	/**
	 * Finds the original BUY or SELL by correlation ID (400 if there is none), refuses an account or
	 * security that differs from the original's (400) and a second cancel (409). Then stages a CANCEL that reverses the original on the original's position.
	 */
	@Override
	public void handle(TradeRequest request, TradeStaging batch) {
		long id = request.correlationId();
		TradeEvent original = batch.findTrade(id).orElseThrow(
				() -> new InvalidTradeException(ErrorMessages.NO_TRADE_TO_CANCEL.formatted(id)));
		if (!original.key().equals(request.key())) {
			throw new InvalidTradeException(ErrorMessages.CANCEL_KEY_MISMATCH.formatted(id));
		}
		if (batch.isCancelled(id)) {
			throw new TradeConflictException(ErrorMessages.TRADE_ALREADY_CANCELLED.formatted(id));
		}
		batch.stage(new TradeEvent(id, TradeAction.CANCEL, original.key(), 0), -original.signedQuantity());
	}

}
