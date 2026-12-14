package com.positionbook.service.processing;

import com.positionbook.exception.InvalidTradeException;
import com.positionbook.exception.TradeConflictException;
import com.positionbook.model.TradeAction;
import com.positionbook.model.TradeEvent;
import com.positionbook.model.TradeRequest;
import org.springframework.stereotype.Component;

import java.util.Set;

/**
 * CANCEL reverses an earlier BUY or SELL.
 *
 * <p>Only the trade ID counts: the other fields of a cancel are meaningless.
 */
@Component
public class CancelHandler implements TradeEventHandler {

	@Override
	public Set<TradeAction> supportedActions() {
		return Set.of(TradeAction.CANCEL);
	}

	@Override
	public void handle(TradeRequest request, TradeBatch batch) {
		long id = request.id();
		TradeEvent original = batch.findTrade(id).orElseThrow(
				() -> new InvalidTradeException("Trade id " + id + ": there is no trade to cancel"));
		if (batch.isCancelled(id)) {
			throw new TradeConflictException("Trade id " + id + " has already been cancelled");
		}
		batch.stage(new TradeEvent(id, TradeAction.CANCEL, original.key(), 0), -original.signedQuantity());
	}

}
