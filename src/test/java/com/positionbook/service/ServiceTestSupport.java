package com.positionbook.service;

import com.positionbook.exception.PositionNotFoundException;
import com.positionbook.model.BatchResult;
import com.positionbook.model.Position;
import com.positionbook.model.PositionKey;
import com.positionbook.model.TradeAction;
import com.positionbook.model.TradeEvent;
import com.positionbook.model.TradeRequest;
import com.positionbook.repository.InMemoryPositionBookRepository;
import com.positionbook.service.processing.BuySellHandler;
import com.positionbook.service.processing.CancelHandler;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** A real service on an empty book, created again for every test. */
abstract class ServiceTestSupport {

	protected final PositionBookService book = new PositionBookServiceImpl(new InMemoryPositionBookRepository(),
			List.of(new BuySellHandler(), new CancelHandler()), new TradeAuditLogger());

	protected static TradeRequest event(long id, TradeAction action, String account, String security, long quantity) {
		return new TradeRequest(id, action, new PositionKey(account, security), quantity);
	}

	protected BatchResult apply(TradeRequest... requests) {
		return book.processTradeEvents(List.of(requests));
	}

	protected Position position(String account, String security) {
		return book.getPosition(new PositionKey(account, security));
	}

	/** Each history entry reads "id action quantity". */
	protected void assertPosition(String account, String security, long quantity, String... history) {
		Position position = position(account, security);
		assertThat(position.quantity()).isEqualTo(quantity);
		assertThat(position.events()).extracting(ServiceTestSupport::summary).containsExactly(history);
	}

	protected void assertNoPosition(String account, String security) {
		assertThatThrownBy(() -> position(account, security)).isInstanceOf(PositionNotFoundException.class);
	}

	private static String summary(TradeEvent event) {
		return event.id() + " " + event.action() + " " + event.quantity();
	}

}
