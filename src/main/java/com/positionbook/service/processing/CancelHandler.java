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
 * Only the correlation ID counts: the other fields of a cancel are meaningless.
 *
 * @author Sanjay Bhargav Gullipalli
 */
@Component
public class CancelHandler implements TradeEventHandler {

	@Override
	public Set<TradeAction> supportedActions() {
		return Set.of(TradeAction.CANCEL);
	}

	@Override
	public void handle(TradeRequest request, TradeBatch batch) {
		long id = request.correlationId();
		TradeEvent original = batch.findTrade(id).orElseThrow(
				() -> new InvalidTradeException(ErrorMessages.NO_TRADE_TO_CANCEL.formatted(id)));
		if (batch.isCancelled(id)) {
			throw new TradeConflictException(ErrorMessages.TRADE_ALREADY_CANCELLED.formatted(id));
		}
		batch.stage(new TradeEvent(batch.nextSequence(), id, TradeAction.CANCEL, original.key(), 0), -original.signedQuantity());
	}

}
