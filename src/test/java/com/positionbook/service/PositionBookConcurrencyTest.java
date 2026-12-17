package com.positionbook.service;

import com.positionbook.exception.TradeConflictException;
import com.positionbook.model.TradeRequest;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.stream.IntStream;

import static org.assertj.core.api.Assertions.assertThat;
import static com.positionbook.model.TradeAction.BUY;
import static com.positionbook.model.TradeAction.CANCEL;
import static com.positionbook.model.TradeAction.SELL;

/**
 * Tests thread safety: many threads use the service at once, and the lock must keep the data correct.
 *
 * @author Sanjay Bhargav Gullipalli
 */
class PositionBookConcurrencyTest extends ServiceTestSupport {

	/**
	 * 2,000 BUYs of 1 from eight threads give exactly 2,000 and 2,000 events.
	 */
	@Test
	void noTradeIsLost() throws Exception {
		runInParallel(IntStream.rangeClosed(1, 2000)
				.<Callable<Object>>mapToObj(id -> () -> apply(event(id, BUY, "ACC1", "SEC1", 1)))
				.toList());

		assertThat(position("ACC1", "SEC1").quantity()).isEqualTo(2000);
		assertThat(position("ACC1", "SEC1").events()).hasSize(2000);
	}

	/**
	 * Each request buys 10 and sells 10, so any reader must always see zero.
	 */
	@Test
	void aReaderNeverSeesHalfARequest() throws Exception {
		apply(event(1, BUY, "ACC1", "SEC1", 1), event(1, CANCEL, "ACC1", "SEC1", 0));
		List<Callable<Object>> tasks = new ArrayList<>();
		for (int i = 1; i <= 500; i++) {
			int id = i * 10;
			tasks.add(() -> apply(event(id, BUY, "ACC1", "SEC1", 10), event(id + 1, SELL, "ACC1", "SEC1", 10)));
			tasks.add(() -> {
				assertThat(position("ACC1", "SEC1").quantity()).isZero();
				return null;
			});
		}

		runInParallel(tasks);
	}

	/**
	 * Runs the tasks on eight threads and returns their results. The first failure is rethrown.
	 */
	private List<Object> runInParallel(List<Callable<Object>> tasks) throws Exception {
		List<Object> results = new ArrayList<>();
		try (var executor = Executors.newFixedThreadPool(8)) {
			for (Future<Object> result : executor.invokeAll(tasks)) {
				results.add(result.get());
			}
		}
		return results;
	}

	/** True if the request was applied, false if it was refused as a conflict. */
	private boolean tryApply(TradeRequest... requests) {
		try {
			apply(requests);
			return true;
		} catch (TradeConflictException e) {
			return false;
		}
	}

	/**
	 * The ID is claimed inside the lock, so of many requests that race with the same correlation ID
	 * exactly one wins and the rest are conflicts.
	 */
	@Test
	void onlyOneOfManyRacingRequestsWinsACorrelationId() throws Exception {
		List<Callable<Object>> tasks = IntStream.range(0, 20)
				.<Callable<Object>>mapToObj(i -> () -> tryApply(event(77, BUY, "ACC1", "SEC1", i + 1)))
				.toList();

		List<Object> results = runInParallel(tasks);

		assertThat(results).containsOnlyOnce(true).hasSize(20);
		assertThat(position("ACC1", "SEC1").events()).hasSize(1);
	}

	/**
	 * A trade can be cancelled only once, even if many cancels arrive at the same moment.
	 */
	@Test
	void onlyOneOfManyRacingCancelsTakesEffect() throws Exception {
		apply(event(1, BUY, "ACC1", "SEC1", 5));
		List<Callable<Object>> tasks = IntStream.range(0, 10)
				.<Callable<Object>>mapToObj(i -> () -> tryApply(event(1, CANCEL, "ACC1", "SEC1", 0)))
				.toList();

		List<Object> results = runInParallel(tasks);

		assertThat(results).containsOnlyOnce(true).hasSize(10);
		assertThat(position("ACC1", "SEC1").quantity()).isZero();
		assertThat(position("ACC1", "SEC1").events()).hasSize(2);
	}

	/**
	 * Many identical requests racing, as retries do, are all accepted and the trade is applied once.
	 */
	@Test
	void identicalRacingRequestsApplyTheTradeOnce() throws Exception {
		List<Callable<Object>> tasks = IntStream.range(0, 20)
				.<Callable<Object>>mapToObj(i -> () -> tryApply(event(78, BUY, "ACC1", "SEC1", 5)))
				.toList();

		List<Object> results = runInParallel(tasks);

		assertThat(results).containsOnly(true);
		assertThat(position("ACC1", "SEC1").quantity()).isEqualTo(5);
		assertThat(position("ACC1", "SEC1").events()).hasSize(1);
	}

}
