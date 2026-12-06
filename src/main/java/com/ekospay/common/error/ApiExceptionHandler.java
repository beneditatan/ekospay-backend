package com.ekospay.common.error;

import com.ekospay.owner.OwnerEmailAlreadyExistsException;
import com.ekospay.property.OwnerNotFoundException;
import com.ekospay.room.PropertyNotFoundException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;
import tools.jackson.core.JacksonException;

@RestControllerAdvice
public class ApiExceptionHandler extends ResponseEntityExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(ApiExceptionHandler.class);

    @Override
    protected ResponseEntity<Object> handleHttpMessageNotReadable(
            HttpMessageNotReadableException exception, HttpHeaders headers,
            HttpStatusCode status, WebRequest request) {
        if (exception.getCause() instanceof JacksonException jackson) {
            var path = jackson.getPath();
            var index = path.stream().mapToInt(JacksonException.Reference::getIndex)
                    .filter(value -> value >= 0).findFirst();
            if (index.isPresent()) {
                var problem = ProblemDetail.forStatusAndDetail(status, "Invalid request entry.");
                problem.setProperty("errors", java.util.List.of(new IndexedInputError(
                        index.getAsInt(), path.getLast().getPropertyName(), "Invalid value.")));
                return handleExceptionInternal(exception, problem, headers, status, request);
            }
        }
        return super.handleHttpMessageNotReadable(exception, headers, status, request);
    }

    private record IndexedInputError(int index, String field, String message) {}

    @Override
    protected ResponseEntity<Object> handleMethodArgumentNotValid(
            MethodArgumentNotValidException exception, HttpHeaders headers,
            HttpStatusCode status, WebRequest request) {
        ProblemDetail problem = exception.getBody();
        problem.setProperty("errors", exception.getBindingResult().getFieldErrors().stream()
                .map(error -> new ValidationError(error.getField(), error.getDefaultMessage()))
                .toList());
        return handleExceptionInternal(exception, problem, headers, status, request);
    }

    @ExceptionHandler(OwnerEmailAlreadyExistsException.class)
    ProblemDetail handleDuplicateOwnerEmail(OwnerEmailAlreadyExistsException exception) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, exception.getMessage());
    }

    @ExceptionHandler(OwnerNotFoundException.class)
    ProblemDetail handleOwnerNotFound(OwnerNotFoundException exception) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, exception.getMessage());
    }

    @ExceptionHandler(PropertyNotFoundException.class)
    ProblemDetail handlePropertyNotFound(PropertyNotFoundException exception) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, exception.getMessage());
    }

    @ExceptionHandler(RuntimeException.class)
    ProblemDetail handleUnexpectedRuntimeException(RuntimeException exception) {
        log.error("Unexpected error while handling an API request", exception);
        return ProblemDetail.forStatusAndDetail(
                HttpStatus.INTERNAL_SERVER_ERROR,
                "An unexpected error occurred."
        );
    }

    private record ValidationError(String field, String message) {
    }
}
