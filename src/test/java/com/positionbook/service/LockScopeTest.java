package com.positionbook.service;

import com.positionbook.exception.PositionNotFoundException;
import com.positionbook.model.PositionKey;
import com.positionbook.repository.InMemoryPositionBookRepository;
import com.positionbook.service.processing.BuySellHandler;
import com.positionbook.service.processing.CancelHandler;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;

import static com.positionbook.model.TradeAction.BUY;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Tests that logging does not hold the lock. The logger used here reads the book from another thread
 * while it is called, and that read can only finish if the lock is free.
 *
 * @author Sanjay Bhargav Gullipalli
 */
class LockScopeTest {

	/**
	 * A read of an unknown position is logged after the lock is released.
	 */
	@Test
	void aMissIsLoggedOutsideTheLock() throws Exception {
		AtomicBoolean lockWasFree = new AtomicBoolean();
		ExecutorService other = Executors.newSingleThreadExecutor();
		try {
			PositionBookServiceImpl[] holder = new PositionBookServiceImpl[1];
			TradeAuditLogger probe = new TradeAuditLogger() {
				@Override
				void notFound(PositionKey key) {
					try {
						lockWasFree.set(other.submit(() -> holder[0].getPosition(new PositionKey("ACC1", "SEC1")))
								.get(2, TimeUnit.SECONDS) != null);
					} catch (Exception e) {
						lockWasFree.set(false);
					}
				}
			};
			holder[0] = new PositionBookServiceImpl(new InMemoryPositionBookRepository(),
					List.of(new BuySellHandler(), new CancelHandler()), probe);
			holder[0].processTradeEvents(List.of(ServiceTestSupport.event(1, BUY, "ACC1", "SEC1", 1)));

			assertThatThrownBy(() -> holder[0].getPosition(new PositionKey("NONE", "NONE")))
					.isInstanceOf(PositionNotFoundException.class);

			assertThat(lockWasFree).isTrue();
		} finally {
			other.shutdownNow();
		}
	}

}
