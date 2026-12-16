package com.positionbook;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Entry point of the Position Book application. Starts Spring Boot, which scans this package
 * and wires the controller, service and repository together.
 *
 * @author Sanjay Bhargav Gullipalli
 */
@SpringBootApplication
public class PositionBookApplication {

	/**
	 * Starts the embedded web server, on port 8080 unless configured otherwise.
	 */
	public static void main(String[] args) {
		SpringApplication.run(PositionBookApplication.class, args);
	}

}
