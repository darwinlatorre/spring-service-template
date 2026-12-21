package com.example.servicetemplate.products.infrastructure.adapter.in.rest.exception;

import java.util.List;

import com.example.servicetemplate.products.application.exception.DuplicateProductSkuException;
import com.example.servicetemplate.products.application.exception.ProductNotFoundException;
import com.example.servicetemplate.products.domain.exception.InvalidProductException;
import com.example.servicetemplate.shared.infrastructure.adapter.in.web.exception.CommonErrorCode;
import com.example.servicetemplate.shared.infrastructure.adapter.in.web.exception.dto.ValidationErrorRes;

import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@Order(Ordered.HIGHEST_PRECEDENCE)
@RestControllerAdvice(basePackages = "com.example.servicetemplate.products.infrastructure.adapter.in.rest")
class ProductExceptionHandler {
    @ExceptionHandler(ProductNotFoundException.class)
    ProblemDetail handleNotFound(ProductNotFoundException exception) {
        return problem(HttpStatus.NOT_FOUND, exception.getMessage(), ProductErrorCode.PRODUCT_NOT_FOUND);
    }

    // Report the SKU conflict without exposing persistence details.
    @ExceptionHandler(DuplicateProductSkuException.class)
    ProblemDetail handleDuplicateSku(DuplicateProductSkuException exception) {
        return problem(HttpStatus.CONFLICT, exception.getMessage(), ProductErrorCode.DUPLICATE_PRODUCT_SKU);
    }

    @ExceptionHandler(OptimisticLockingFailureException.class)
    ProblemDetail handleConcurrentUpdate(OptimisticLockingFailureException exception) {
        return problem(
                HttpStatus.CONFLICT,
                "The product was changed by another request. Retry the update.",
                ProductErrorCode.PRODUCT_CONCURRENT_UPDATE
        );
    }

    @ExceptionHandler(InvalidProductException.class)
    ProblemDetail handleInvalidProduct(InvalidProductException exception) {
        var problem = problem(HttpStatus.BAD_REQUEST, "Invalid request content.", CommonErrorCode.VALIDATION_ERROR);
        problem.setProperty("errors", List.of(new ValidationErrorRes(exception.getField(), exception.getMessage())));
        return problem;
    }

    private static ProblemDetail problem(HttpStatus status, String detail, Enum<?> code) {
        var problem = ProblemDetail.forStatusAndDetail(status, detail);
        problem.setProperty("code", code.name());
        return problem;
    }
}
