package com.positionbook.exception;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.validation.FieldError;
import org.springframework.validation.method.ParameterErrors;
import org.springframework.validation.method.ParameterValidationResult;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;
import tools.jackson.core.JacksonException;
import tools.jackson.core.exc.InputCoercionException;
import tools.jackson.core.exc.StreamConstraintsException;
import tools.jackson.core.exc.StreamReadException;
import tools.jackson.databind.exc.UnrecognizedPropertyException;

import java.util.ArrayList;
import java.util.List;

/**
 * Turns every error into an RFC 9457 problem response, as described in the Swagger file.
 *
 * <p>The base class covers Spring's own errors, such as an unsupported content type.
 * Rejected trades are already logged by the service, so they are not logged again here.
 */
@RestControllerAdvice
public class GlobalExceptionHandler extends ResponseEntityExceptionHandler {

	private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

	@ExceptionHandler(InvalidTradeException.class)
	public ProblemDetail invalidTrade(InvalidTradeException ex) {
		return ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, ex.getMessage());
	}

	@ExceptionHandler(TradeConflictException.class)
	public ProblemDetail tradeConflict(TradeConflictException ex) {
		return ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, ex.getMessage());
	}

	@ExceptionHandler(PositionNotFoundException.class)
	public ProblemDetail positionNotFound(PositionNotFoundException ex) {
		return ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, ex.getMessage());
	}

	/** Anything unforeseen: log the full detail, but tell the caller nothing internal. */
	@ExceptionHandler(Exception.class)
	public ProblemDetail unexpected(Exception ex) {
		log.error("Unexpected error", ex);
		return ProblemDetail.forStatusAndDetail(HttpStatus.INTERNAL_SERVER_ERROR, "An unexpected error occurred");
	}

	/** A field or path value broke a validation rule. */
	@Override
	protected ResponseEntity<Object> handleHandlerMethodValidationException(HandlerMethodValidationException ex,
			HttpHeaders headers, HttpStatusCode status, WebRequest request) {
		if (status.is5xxServerError()) {
			log.error("Response validation failed", ex);
			return super.handleHandlerMethodValidationException(ex, headers, status, request);
		}
		List<String> errors = new ArrayList<>();
		ex.getParameterValidationResults().forEach(result -> addErrors(result, errors));
		return rejected(ex, "Validation failed", errors.stream().sorted().toList(), headers, status, request);
	}

	/** The body could not be turned into trade events at all. */
	@Override
	protected ResponseEntity<Object> handleHttpMessageNotReadable(HttpMessageNotReadableException ex,
			HttpHeaders headers, HttpStatusCode status, WebRequest request) {
		Throwable cause = ex.getCause();
		if (ex.getMostSpecificCause() instanceof StreamConstraintsException) {
			return rejected(ex, "Request is too large", List.of(), headers, status, request);
		}
		if (cause instanceof InputCoercionException) {
			return rejected(ex, "A number is out of range", List.of(), headers, status, request);
		}
		if (cause instanceof StreamReadException) {
			return rejected(ex, "Request body is not valid JSON", List.of(), headers, status, request);
		}
		if (cause instanceof JacksonException jackson && !jackson.getPath().isEmpty()) {
			return rejected(ex, "Validation failed", List.of(describe(jackson)), headers, status, request);
		}
		return rejected(ex, "Request body must be a list of trade events", List.of(), headers, status, request);
	}

	private ResponseEntity<Object> rejected(Exception ex, String detail, List<String> errors,
			HttpHeaders headers, HttpStatusCode status, WebRequest request) {
		log.warn("Rejected request: {} {}", detail, errors);
		ProblemDetail problem = ProblemDetail.forStatusAndDetail(status, detail);
		if (!errors.isEmpty()) {
			problem.setProperty("errors", errors);
		}
		return handleExceptionInternal(ex, problem, headers, status, request);
	}

	/** Produces lines such as {@code events[0].account: must not be null}. */
	private static void addErrors(ParameterValidationResult result, List<String> errors) {
		String name = result.getMethodParameter().getParameterName();
		if (result.getContainerIndex() != null) {
			name += "[" + result.getContainerIndex() + "]";
		}
		if (result instanceof ParameterErrors object) {
			for (FieldError error : object.getFieldErrors()) {
				errors.add(name + "." + error.getField() + ": " + error.getDefaultMessage());
			}
		} else {
			for (var error : result.getResolvableErrors()) {
				errors.add(name + ": " + error.getDefaultMessage());
			}
		}
	}

	private static String describe(JacksonException ex) {
		StringBuilder path = new StringBuilder("events");
		String field = null;
		for (JacksonException.Reference reference : ex.getPath()) {
			field = reference.getPropertyName();
			path.append(field == null ? "[" + reference.getIndex() + "]" : "." + field);
		}
		String reason;
		if (ex instanceof UnrecognizedPropertyException) {
			reason = "unknown field";
		} else if ("action".equals(field)) {
			reason = "must be BUY, SELL or CANCEL";
		} else {
			reason = "has an invalid value";
		}
		return path + ": " + reason;
	}

}
