package com.positionbook.service;

import com.positionbook.constants.ErrorMessages;
import com.positionbook.exception.InvalidTradeException;
import com.positionbook.exception.PositionNotFoundException;
import com.positionbook.exception.TradeConflictException;
import com.positionbook.model.AppliedEvent;
import com.positionbook.model.BatchResult;
import com.positionbook.model.Position;
import com.positionbook.model.PositionKey;
import com.positionbook.model.TradeAction;
import com.positionbook.model.TradeRequest;
import com.positionbook.repository.PositionBookRepository;
import com.positionbook.service.processing.TradeBatch;
import com.positionbook.service.processing.TradeEventHandler;
import org.springframework.stereotype.Service;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Writing and reading hold the same lock, so a reader never sees half a request. Logging happens
 * after the lock is released.
 *
 * @author Sanjay Bhargav Gullipalli
 */
@Service
public class PositionBookServiceImpl implements PositionBookService {

	private final PositionBookRepository repository;
	private final TradeAuditLogger auditLogger;
	private final Map<TradeAction, TradeEventHandler> handlers = new EnumMap<>(TradeAction.class);
	private final Object lock = new Object();

	/**
	 * Registers each handler for the actions it supports. Start-up fails if an action has no handler,
	 * so a missing one cannot turn into an error at run time.
	 */
	public PositionBookServiceImpl(PositionBookRepository repository, List<TradeEventHandler> handlers,
			TradeAuditLogger auditLogger) {
		this.repository = repository;
		this.auditLogger = auditLogger;
		handlers.forEach(handler -> handler.supportedActions().forEach(action -> {
			if (this.handlers.putIfAbsent(action, handler) != null) {
				throw new IllegalStateException("More than one handler for action " + action);
			}
		}));
		if (this.handlers.size() != TradeAction.values().length) {
			throw new IllegalStateException("Every trade action needs a handler, found " + this.handlers.keySet());
		}
	}

	/**
	 * Applies the batch under the lock, then logs the outcome after the lock is released,
	 * so logging never holds up other requests.
	 */
	@Override
	public BatchResult processTradeEvents(List<TradeRequest> requests) {
		BatchResult result;
		try {
			result = apply(requests);
		} catch (InvalidTradeException | TradeConflictException e) {
			auditLogger.rejected(requests.size(), e.getMessage());
			throw e;
		}
		auditLogger.applied(result);
		return result;
	}

	/**
	 * Reads under the same lock as writes, so a reader never sees half a request. A miss is logged
	 * after the lock is released.
	 */
	@Override
	public Position getPosition(PositionKey key) {
		Optional<Position> found;
		synchronized (lock) {
			found = repository.findPosition(key);
		}
		return found.orElseThrow(() -> {
			auditLogger.notFound(key);
			return new PositionNotFoundException(
					ErrorMessages.POSITION_NOT_FOUND.formatted(key.account(), key.security()));
		});
	}

	/**
	 * Runs each event through its handler on a staged batch, saves only if every event passed, and
	 * reads the touched positions before the lock is released.
	 */
	private BatchResult apply(List<TradeRequest> requests) {
		synchronized (lock) {
			TradeBatch batch = new TradeBatch(repository);
			requests.forEach(request -> handlers.get(request.action()).handle(request, batch));
			List<AppliedEvent> applied = batch.commit();
			// Read the touched positions while still holding the lock.
			List<Position> positions = batch.touchedKeys().stream()
					.map(key -> repository.findPosition(key).orElseThrow())
					.toList();
			return new BatchResult(applied, positions);
		}
	}

}
