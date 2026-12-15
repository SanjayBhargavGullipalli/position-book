package com.positionbook.service.processing;

import com.positionbook.model.TradeAction;
import com.positionbook.model.TradeRequest;

import java.util.Set;

/**
 * @author Sanjay Bhargav Gullipalli
 */
public interface TradeEventHandler {

	Set<TradeAction> supportedActions();

	void handle(TradeRequest request, TradeBatch batch);

}
