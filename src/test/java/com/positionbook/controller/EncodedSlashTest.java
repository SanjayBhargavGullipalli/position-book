package com.positionbook.controller;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Tests on a real server, because the embedded server rejects an encoded slash before Spring sees
 * the request. MockMvc does not go through it.
 *
 * @author Sanjay Bhargav Gullipalli
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class EncodedSlashTest {

	@LocalServerPort
	private int port;

	/**
	 * An encoded slash in the account or security, in any spelling, gives a JSON problem response and not
	 * an HTML error page.
	 */
	@ParameterizedTest
	@ValueSource(strings = {"AC%2FC1/SEC1", "ACC1/SE%2FC1", "AC%2fC1/SEC1", "AC%252FC1/SEC1", "%2F/SEC1"})
	void anEncodedSlashGivesAJsonError(String path) throws Exception {
		HttpResponse<String> response = HttpClient.newHttpClient().send(
				HttpRequest.newBuilder(URI.create("http://localhost:" + port + "/api/v1/positions/" + path)).build(),
				HttpResponse.BodyHandlers.ofString());

		assertThat(response.statusCode()).as(response.body()).isEqualTo(400);
		assertThat(response.headers().firstValue("Content-Type"))
				.hasValueSatisfying(type -> assertThat(type).contains("application/problem+json"));
	}

}
