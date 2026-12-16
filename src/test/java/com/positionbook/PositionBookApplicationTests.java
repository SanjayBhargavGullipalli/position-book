package com.positionbook;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

/**
 * Smoke test: the whole application context starts, so a wiring mistake fails the build.
 *
 * @author Sanjay Bhargav Gullipalli
 */
@SpringBootTest
class PositionBookApplicationTests {

	/**
	 * Passes if Spring can create every bean.
	 */
	@Test
	void contextLoads() {
	}

}
