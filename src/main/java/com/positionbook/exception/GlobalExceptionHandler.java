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
 * Turns errors into RFC 9457 problem responses. The base class covers Spring's own errors,
 * such as an unsupported content type.
 */
@RestControllerAdvice
public class GlobalExceptionHandler extends ResponseEntityExceptionHandler {

	private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

	@ExceptionHandler(InvalidTradeException.class)
	public ProblemDetail invalidTrade(InvalidTradeException ex) {
		return problem(HttpStatus.BAD_REQUEST, ex.getMessage());
	}

	@ExceptionHandler(TradeConflictException.class)
	public ProblemDetail tradeConflict(TradeConflictException ex) {
		return problem(HttpStatus.CONFLICT, ex.getMessage());
	}

	@ExceptionHandler(PositionNotFoundException.class)
	public ProblemDetail positionNotFound(PositionNotFoundException ex) {
		return problem(HttpStatus.NOT_FOUND, ex.getMessage());
	}

	@ExceptionHandler(Exception.class)
	public ProblemDetail unexpected(Exception ex) {
		log.error(ErrorMessages.UNEXPECTED_ERROR, ex);
		return problem(HttpStatus.INTERNAL_SERVER_ERROR, ErrorMessages.UNEXPECTED_ERROR);
	}

	/** A field or path value broke a validation rule. */
	@Override
	protected ResponseEntity<Object> handleHandlerMethodValidationException(HandlerMethodValidationException ex,
			HttpHeaders headers, HttpStatusCode status, WebRequest request) {
		List<String> errors = ex.getParameterValidationResults().stream()
				.flatMap(GlobalExceptionHandler::describe)
				.sorted()
				.toList();
		return badRequest(ex, ErrorMessages.VALIDATION_FAILED, errors, headers, request);
	}

	/** The body could not be read, for example broken JSON or a value of the wrong type. */
	@Override
	protected ResponseEntity<Object> handleHttpMessageNotReadable(HttpMessageNotReadableException ex,
			HttpHeaders headers, HttpStatusCode status, WebRequest request) {
		if (ex.getCause() instanceof DatabindException cause && !cause.getPath().isEmpty()) {
			return badRequest(ex, ErrorMessages.VALIDATION_FAILED, List.of(describe(cause)), headers, request);
		}
		return badRequest(ex, ErrorMessages.INVALID_BODY, List.of(), headers, request);
	}

	private ResponseEntity<Object> badRequest(Exception ex, String detail, List<String> errors,
			HttpHeaders headers, WebRequest request) {
		log.warn("Rejected request: {} {}", detail, errors);
		ProblemDetail problem = problem(HttpStatus.BAD_REQUEST, detail);
		if (!errors.isEmpty()) {
			problem.setProperty("errors", errors);
		}
		return handleExceptionInternal(ex, problem, headers, HttpStatus.BAD_REQUEST, request);
	}

	private static ProblemDetail problem(HttpStatus status, String detail) {
		return ProblemDetail.forStatusAndDetail(status, detail);
	}
	
	private static Stream<String> describe(ParameterValidationResult result) {
		Integer index = result.getContainerIndex();
		String name = result.getMethodParameter().getParameterName() + (index == null ? "" : "[" + index + "]");
		return result.getResolvableErrors().stream().map(error -> {
			String field = error instanceof FieldError fieldError ? "." + fieldError.getField() : "";
			return name + field + ": " + error.getDefaultMessage();
		});
	}

	/** Names the field that could not be read, such as {@code events[0].quantity}. */
	private static String describe(DatabindException ex) {
		StringBuilder path = new StringBuilder("events");
		ex.getPath().forEach(step -> path.append(step.getPropertyName() == null
				? "[" + step.getIndex() + "]"
				: "." + step.getPropertyName()));
		return path + ": " + ErrorMessages.INVALID_VALUE;
	}

}
