package com.positionbook.service.processing;

import com.positionbook.model.TradeAction;
import com.positionbook.model.TradeRequest;

import java.util.Set;

/**
 * Handles one kind of trade event (the Strategy pattern). The service picks the handler by action,
 * so supporting a new action only needs a new handler.
 *
 * @author Sanjay Bhargav Gullipalli
 */
public interface TradeEventHandler {

	/**
	 * The actions this handler takes. Each action must belong to exactly one handler.
	 */
	Set<TradeAction> supportedActions();

	/**
	 * Checks the rules for one request and stages its effect on the batch. It throws if a rule is
	 * broken. Nothing is stored until the batch is committed.
	 */
	void handle(TradeRequest request, TradeStaging staging);

}
