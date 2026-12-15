package com.positionbook.service;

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
 * @author Sanjay Bhargav Gullipalli
 */
class PositionBookConcurrencyTest extends ServiceTestSupport {

	@Test
	void noTradeIsLost() throws Exception {
		runInParallel(IntStream.rangeClosed(1, 2000)
				.<Callable<Object>>mapToObj(id -> () -> apply(event(id, BUY, "ACC1", "SEC1", 1)))
				.toList());

		assertThat(position("ACC1", "SEC1").quantity()).isEqualTo(2000);
		assertThat(position("ACC1", "SEC1").events()).hasSize(2000);
	}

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

	private void runInParallel(List<Callable<Object>> tasks) throws Exception {
		try (var executor = Executors.newFixedThreadPool(8)) {
			for (Future<Object> result : executor.invokeAll(tasks)) {
				result.get();
			}
		}
	}

}
