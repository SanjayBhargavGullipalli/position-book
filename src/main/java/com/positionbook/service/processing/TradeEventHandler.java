package com.positionbook.service.processing;

import com.positionbook.model.TradeAction;
import com.positionbook.model.TradeRequest;

import java.util.Set;

/** The business rules for one or more kinds of trade event. */
public interface TradeEventHandler {

	Set<TradeAction> supportedActions();

	/** Validates the request against the batch and stages its effect. */
	void handle(TradeRequest request, TradeBatch batch);

}
