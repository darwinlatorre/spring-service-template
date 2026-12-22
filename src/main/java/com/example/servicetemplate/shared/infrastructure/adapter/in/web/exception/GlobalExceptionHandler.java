package com.example.servicetemplate.shared.infrastructure.adapter.in.web.exception;

import com.example.servicetemplate.shared.infrastructure.adapter.in.web.exception.enums.CommonErrorCodeEnum;
import com.example.servicetemplate.shared.infrastructure.adapter.in.web.exception.mapper.ValidationErrorMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

@Order(Ordered.LOWEST_PRECEDENCE)
@RestControllerAdvice
@RequiredArgsConstructor
@Slf4j
class GlobalExceptionHandler extends ResponseEntityExceptionHandler {
    private final ValidationErrorMapper validationErrorMapper;

    @Override
    protected ResponseEntity<Object> handleMethodArgumentNotValid(
            MethodArgumentNotValidException exception,
            HttpHeaders headers,
            HttpStatusCode status,
            WebRequest request) {
        var errors = exception.getBindingResult().getAllErrors().stream()
                .map(validationErrorMapper::toResponse)
                .toList();
        var problem = exception.getBody();
        problem.setProperty("code", CommonErrorCodeEnum.VALIDATION_ERROR.name());
        problem.setProperty("errors", errors);
        return super.handleMethodArgumentNotValid(
                exception,
                headers,
                status,
                request
        );
    }

    /**
     * Every exception that Spring MVC maps ends here, including server errors that
     * nobody else would log.
     */
    @Override
    protected ResponseEntity<Object> handleExceptionInternal(
            Exception exception,
            Object body,
            HttpHeaders headers,
            HttpStatusCode status,
            WebRequest request) {
        return super.handleExceptionInternal(
                exception,
                status.is5xxServerError() ? unexpectedFailure(exception, status) : body,
                headers,
                status,
                request
        );
    }

    @ExceptionHandler(Exception.class)
    ProblemDetail handleUnexpected(Exception exception) throws Exception {
        if (exception instanceof AccessDeniedException || exception instanceof AuthenticationException) {
            throw exception;
        }
        return unexpectedFailure(exception, HttpStatus.INTERNAL_SERVER_ERROR);
    }

    private static ProblemDetail unexpectedFailure(Exception exception, HttpStatusCode status) {
        log.error("Unhandled request failure", exception);
        var problem = ProblemDetail.forStatusAndDetail(status, "An unexpected error occurred.");
        problem.setProperty("code", CommonErrorCodeEnum.INTERNAL_ERROR.name());
        return problem;
    }
}
