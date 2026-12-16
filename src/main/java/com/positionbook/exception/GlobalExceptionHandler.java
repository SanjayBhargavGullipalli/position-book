package com.positionbook.exception;

import com.positionbook.constants.ErrorMessages;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.validation.FieldError;
import org.springframework.validation.method.ParameterValidationResult;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;
import tools.jackson.databind.DatabindException;

import java.util.List;
import java.util.stream.Stream;

/**
 * Turns exceptions into RFC 9457 problem responses with the right status. Validation and unreadable
 * body errors are customised to name the field. Anything unexpected becomes a generic 500.
 *
 * @author Sanjay Bhargav Gullipalli
 */
@RestControllerAdvice
public class GlobalExceptionHandler extends ResponseEntityExceptionHandler {

	private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

	/**
	 * A rule was broken, for example a quantity below 1. Responds with 400.
	 */
	@ExceptionHandler(InvalidTradeException.class)
	public ProblemDetail invalidTrade(InvalidTradeException ex) {
		return problem(HttpStatus.BAD_REQUEST, ex.getMessage());
	}

	/**
	 * The trade clashes with stored data, for example a reused correlation ID. Responds with 409.
	 */
	@ExceptionHandler(TradeConflictException.class)
	public ProblemDetail tradeConflict(TradeConflictException ex) {
		return problem(HttpStatus.CONFLICT, ex.getMessage());
	}

	/**
	 * No position exists for the account and security. Responds with 404.
	 */
	@ExceptionHandler(PositionNotFoundException.class)
	public ProblemDetail positionNotFound(PositionNotFoundException ex) {
		return problem(HttpStatus.NOT_FOUND, ex.getMessage());
	}

	/**
	 * Last resort. The cause is logged with its stack trace, and the client gets only a generic
	 * message, so internal details are never leaked.
	 */
	@ExceptionHandler(Exception.class)
	public ProblemDetail unexpected(Exception ex) {
		log.error(ErrorMessages.UNEXPECTED_ERROR, ex);
		return problem(HttpStatus.INTERNAL_SERVER_ERROR, ErrorMessages.UNEXPECTED_ERROR);
	}

	/**
	 * Reports every failed constraint, for example events[0].action: must not be null.
	 * The lines are sorted so the response is the same every time.
	 */
	@Override
	protected ResponseEntity<Object> handleHandlerMethodValidationException(HandlerMethodValidationException ex,
			HttpHeaders headers, HttpStatusCode status, WebRequest request) {
		List<String> errors = ex.getParameterValidationResults().stream()
				.flatMap(GlobalExceptionHandler::describe)
				.sorted()
				.toList();
		return badRequest(ex, ErrorMessages.VALIDATION_FAILED, errors, headers, request);
	}

	/**
	 * The body is not valid JSON of the expected shape. If Jackson knows which field failed it is
	 * named, otherwise a general message is given.
	 */
	@Override
	protected ResponseEntity<Object> handleHttpMessageNotReadable(HttpMessageNotReadableException ex,
			HttpHeaders headers, HttpStatusCode status, WebRequest request) {
		if (ex.getCause() instanceof DatabindException cause && !cause.getPath().isEmpty()) {
			return badRequest(ex, ErrorMessages.VALIDATION_FAILED, List.of(describe(cause)), headers, request);
		}
		return badRequest(ex, ErrorMessages.INVALID_BODY, List.of(), headers, request);
	}

	/**
	 * Logs the rejection and builds the 400 response. The errors list is added only if there are any.
	 */
	private ResponseEntity<Object> badRequest(Exception ex, String detail, List<String> errors,
			HttpHeaders headers, WebRequest request) {
		log.warn("Rejected request: {} {}", detail, errors);
		ProblemDetail problem = problem(HttpStatus.BAD_REQUEST, detail);
		if (!errors.isEmpty()) {
			problem.setProperty("errors", errors);
		}
		return handleExceptionInternal(ex, problem, headers, HttpStatus.BAD_REQUEST, request);
	}

	/**
	 * Creates the problem body for a status and a detail.
	 */
	private static ProblemDetail problem(HttpStatus status, String detail) {
		return ProblemDetail.forStatusAndDetail(status, detail);
	}

	/**
	 * Turns one failed parameter into lines such as events[0].account: must not be null.
	 */
	private static Stream<String> describe(ParameterValidationResult result) {
		Integer index = result.getContainerIndex();
		String name = result.getMethodParameter().getParameterName() + (index == null ? "" : "[" + index + "]");
		return result.getResolvableErrors().stream().map(error -> {
			String field = error instanceof FieldError fieldError ? "." + fieldError.getField() : "";
			return name + field + ": " + error.getDefaultMessage();
		});
	}

	/**
	 * Builds the path to the field that could not be read, for example events[0].quantity: is not valid.
	 */
	private static String describe(DatabindException ex) {
		StringBuilder path = new StringBuilder("events");
		ex.getPath().forEach(step -> path.append(step.getPropertyName() == null
				? "[" + step.getIndex() + "]"
				: "." + step.getPropertyName()));
		return path + ": " + ErrorMessages.INVALID_VALUE;
	}

}
