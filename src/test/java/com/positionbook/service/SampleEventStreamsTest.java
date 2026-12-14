package com.positionbook.service;

import org.junit.jupiter.api.Test;

import static com.positionbook.model.TradeAction.BUY;
import static com.positionbook.model.TradeAction.CANCEL;
import static com.positionbook.model.TradeAction.SELL;

/** The four sample event streams from the problem statement. */
class SampleEventStreamsTest extends ServiceTestSupport {

	@Test
	void buyingSecurities() {
		apply(event(1, BUY, "ACC1", "SEC1", 100), event(2, BUY, "ACC1", "SEC1", 50));

		assertPosition("ACC1", "SEC1", 150, "1 BUY 100", "2 BUY 50");
	}

	@Test
	void buyingDifferentSecurities() {
		apply(event(3, BUY, "ACC1", "SEC1", 12), event(4, BUY, "ACC1", "SECXYZ", 50),
				event(5, BUY, "ACC2", "SECXYZ", 33), event(6, BUY, "ACC1", "SEC1", 20));

		assertPosition("ACC1", "SEC1", 32, "3 BUY 12", "6 BUY 20");
		assertPosition("ACC1", "SECXYZ", 50, "4 BUY 50");
		assertPosition("ACC2", "SECXYZ", 33, "5 BUY 33");
	}

	@Test
	void buyingAndSellingSecurities() {
		apply(event(10, BUY, "ACC1", "SEC1", 100), event(11, SELL, "ACC1", "SEC1", 50));

		assertPosition("ACC1", "SEC1", 50, "10 BUY 100", "11 SELL 50");
	}

	@Test
	void cancellingEvents() {
		apply(event(21, BUY, "ACC1", "SEC1", 100), event(21, CANCEL, "ACC1", "SEC1", 0),
				event(22, BUY, "ACC1", "SEC1", 5));

		assertPosition("ACC1", "SEC1", 5, "21 BUY 100", "21 CANCEL 0", "22 BUY 5");
	}

}
