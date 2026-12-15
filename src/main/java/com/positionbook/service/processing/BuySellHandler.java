package com.positionbook.service.processing;

import com.positionbook.constants.ErrorMessages;
import com.positionbook.exception.InvalidTradeException;
import com.positionbook.exception.TradeConflictException;
import com.positionbook.model.TradeAction;
import com.positionbook.model.TradeEvent;
import com.positionbook.model.TradeRequest;
import org.springframework.stereotype.Component;

import java.util.Set;

/** BUY adds to a position and SELL takes from it. Each needs a new trade ID. */
@Component
public class BuySellHandler implements TradeEventHandler {

	@Override
	public Set<TradeAction> supportedActions() {
		return Set.of(TradeAction.BUY, TradeAction.SELL);
	}

	@Override
	public void handle(TradeRequest request, TradeBatch batch) {
		Long quantity = request.quantity();
		if (quantity == null || quantity < 1) {
			throw new InvalidTradeException(ErrorMessages.QUANTITY_TOO_SMALL.formatted(request.id()));
		}
		if (batch.findTrade(request.id()).isPresent()) {
			throw new TradeConflictException(ErrorMessages.TRADE_ID_ALREADY_USED.formatted(request.id()));
		}
		TradeEvent event = new TradeEvent(request.id(), request.action(), request.key(), quantity);
		batch.stage(event, event.signedQuantity());
	}

}
