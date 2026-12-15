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

/**
 * Coordinates a request: locking, dispatching each event to its handler, and logging.
 *
 * <p>Writing and reading hold the same lock, so a batch is applied as one unit and a reader never
 * sees it half done. Events are logged after the lock is released.
 */
@Service
public class PositionBookServiceImpl implements PositionBookService {

	private final PositionBookRepository repository;
	private final TradeAuditLogger auditLogger;
	private final Map<TradeAction, TradeEventHandler> handlers = new EnumMap<>(TradeAction.class);
	private final Object lock = new Object();

	public PositionBookServiceImpl(PositionBookRepository repository, List<TradeEventHandler> handlers,
			TradeAuditLogger auditLogger) {
		this.repository = repository;
		this.auditLogger = auditLogger;
		handlers.forEach(handler -> handler.supportedActions()
				.forEach(action -> this.handlers.put(action, handler)));
		if (this.handlers.size() != TradeAction.values().length) {
			throw new IllegalStateException("Every trade action needs a handler, found " + this.handlers.keySet());
		}
	}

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

	@Override
	public Position getPosition(PositionKey key) {
		synchronized (lock) {
			return repository.findPosition(key).orElseThrow(() -> {
				auditLogger.notFound(key);
				return new PositionNotFoundException(
						ErrorMessages.POSITION_NOT_FOUND.formatted(key.account(), key.security()));
			});
		}
	}

	private BatchResult apply(List<TradeRequest> requests) {
		synchronized (lock) {
			TradeBatch batch = new TradeBatch(repository);
			requests.forEach(request -> handlers.get(request.action()).handle(request, batch));
			List<AppliedEvent> applied = batch.commit();
			// Read the touched positions while still holding the lock.
			List<Position> positions = applied.stream()
					.map(change -> change.event().key())
					.distinct()
					.map(key -> repository.findPosition(key).orElseThrow())
					.toList();
			return new BatchResult(applied, positions);
		}
	}

}
