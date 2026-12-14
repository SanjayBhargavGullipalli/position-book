package com.positionbook.service;

import com.positionbook.api.generated.ActionDto;
import com.positionbook.api.generated.PositionDto;
import com.positionbook.api.generated.TradeEventDto;
import com.positionbook.api.generated.TradeEventRequestDto;
import com.positionbook.api.generated.TradeEventsResponseDto;
import com.positionbook.exception.InvalidTradeException;
import com.positionbook.exception.PositionNotFoundException;
import com.positionbook.exception.TradeConflictException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Keeps the position book in memory.
 *
 * <p>Writing and reading are synchronized: a batch is applied as one unit, and a reader never
 * sees it half done. Trade events are logged after the lock is released.
 */
@Service
public class InMemoryPositionBookService implements PositionBookService {

	private static final Logger log = LoggerFactory.getLogger(InMemoryPositionBookService.class);

	/** A position is identified by account and security together. */
	private record PositionKey(String account, String security) {
	}

	/** One applied event. Immutable, unlike the generated DTOs. */
	private record Event(long id, ActionDto action, PositionKey key, long quantity) {

		/** How much this BUY or SELL changes the position. */
		long signedQuantity() {
			return action == ActionDto.SELL ? -quantity : quantity;
		}

	}

	private record Position(long quantity, List<Event> events) {
	}

	/** An event together with the position quantity it led to. */
	private record Change(Event event, long quantityAfter) {
	}

	/** What one request did: its changes, and the touched positions as they were right after it. */
	private record Result(List<Change> changes, List<PositionDto> positions) {
	}

	private final Map<PositionKey, Position> positions = new HashMap<>();

	/** Every BUY and SELL by trade ID, so that a cancel can find its original. */
	private final Map<Long, Event> trades = new HashMap<>();

	private final Set<Long> cancelledIds = new HashSet<>();

	@Override
	public TradeEventsResponseDto processTradeEvents(List<TradeEventRequestDto> requests) {
		Result result;
		try {
			result = applyAll(requests);
		} catch (InvalidTradeException | TradeConflictException e) {
			log.warn("Rejected batch of {} trade events: {}", requests.size(), e.getMessage());
			throw e;
		}
		result.changes().forEach(change -> log.debug("Trade {} {} {} on {}/{}, position now {}",
				change.event().id(), change.event().action(), change.event().quantity(),
				change.event().key().account(), change.event().key().security(), change.quantityAfter()));
		log.info("Applied {} trade events", result.changes().size());
		if (log.isDebugEnabled()) {
			result.positions().forEach(position -> log.debug("{}", describe(position)));
		}
		return new TradeEventsResponseDto(result.positions());
	}

	private synchronized Result applyAll(List<TradeEventRequestDto> requests) {
		// Work on a staging area first, so that a failing event leaves the book untouched.
		Batch batch = new Batch();
		requests.forEach(batch::apply);
		List<Change> changes = batch.commit();
		// Copy the touched positions while still holding the lock.
		Set<PositionKey> touched = new LinkedHashSet<>();
		changes.forEach(change -> touched.add(change.event().key()));
		return new Result(changes, touched.stream().map(key -> toDto(key, positions.get(key))).toList());
	}

	@Override
	public synchronized PositionDto getPosition(String account, String security) {
		Position position = positions.get(new PositionKey(account, security));
		if (position == null) {
			log.debug("No position for {}/{}", account, security);
			throw new PositionNotFoundException(
					"No position for account " + account + " and security " + security);
		}
		return toDto(new PositionKey(account, security), position);
	}

	private static PositionDto toDto(PositionKey key, Position position) {
		List<TradeEventDto> events = new ArrayList<>(position.events().stream()
				.map(InMemoryPositionBookService::toDto)
				.toList());
		return new PositionDto(key.account(), key.security(), position.quantity(), events);
	}

	/** A position and its drilldown, laid out as in the sample event streams. */
	private static String describe(PositionDto position) {
		StringBuilder text = new StringBuilder("Position %s %s %d".formatted(
				position.getAccount(), position.getSecurity(), position.getQuantity()));
		position.getEvents().forEach(event -> text.append("%n    [id: %d, %s, %s, %s, %d]".formatted(
				event.getId(), event.getAction(), event.getAccount(), event.getSecurity(), event.getQuantity())));
		return text.toString();
	}

	private static TradeEventDto toDto(Event event) {
		return new TradeEventDto(event.id(), event.action(), event.key().account(),
				event.key().security(), event.quantity());
	}

	/** The changes one request would make. Nothing reaches the book until {@link #commit()}. */
	private class Batch {

		private final Map<Long, Event> newTrades = new HashMap<>();
		private final Set<Long> newCancelledIds = new HashSet<>();
		private final Map<PositionKey, Long> newQuantities = new HashMap<>();
		private final List<Change> changes = new ArrayList<>();

		void apply(TradeEventRequestDto request) {
			if (request.getAction() == ActionDto.CANCEL) {
				cancel(request.getId());
			} else {
				trade(request);
			}
		}

		private void trade(TradeEventRequestDto request) {
			long id = request.getId();
			Long quantity = request.getQuantity();
			if (quantity == null || quantity < 1) {
				throw new InvalidTradeException("Trade id " + id + ": quantity must be 1 or more");
			}
			if (findTrade(id) != null) {
				throw new TradeConflictException("Trade id " + id + " has already been used");
			}
			Event event = new Event(id, request.getAction(),
					new PositionKey(request.getAccount(), request.getSecurity()), quantity);
			newTrades.put(id, event);
			record(event, event.signedQuantity());
		}

		/** Only the ID counts: the other fields of a cancel are meaningless. */
		private void cancel(long id) {
			Event original = findTrade(id);
			if (original == null) {
				throw new InvalidTradeException("Trade id " + id + ": there is no trade to cancel");
			}
			if (cancelledIds.contains(id) || !newCancelledIds.add(id)) {
				throw new TradeConflictException("Trade id " + id + " has already been cancelled");
			}
			record(new Event(id, ActionDto.CANCEL, original.key(), 0), -original.signedQuantity());
		}

		private Event findTrade(long id) {
			Event staged = newTrades.get(id);
			return staged != null ? staged : trades.get(id);
		}

		private void record(Event event, long change) {
			Position current = positions.get(event.key());
			long before = newQuantities.getOrDefault(event.key(),
					current == null ? 0L : current.quantity());
			long after;
			try {
				after = Math.addExact(before, change);
			} catch (ArithmeticException e) {
				throw new InvalidTradeException("Trade id " + event.id() + ": position quantity overflow");
			}
			newQuantities.put(event.key(), after);
			changes.add(new Change(event, after));
		}

		List<Change> commit() {
			trades.putAll(newTrades);
			cancelledIds.addAll(newCancelledIds);
			for (Change change : changes) {
				Event event = change.event();
				Position current = positions.get(event.key());
				List<Event> history = current == null ? new ArrayList<>() : current.events();
				history.add(event);
				positions.put(event.key(), new Position(change.quantityAfter(), history));
			}
			return changes;
		}

	}

}
