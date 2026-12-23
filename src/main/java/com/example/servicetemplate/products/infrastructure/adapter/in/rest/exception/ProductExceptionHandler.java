package com.example.servicetemplate.products.infrastructure.adapter.in.rest.exception;

import java.util.List;

import com.example.servicetemplate.products.application.exception.DuplicateProductSkuException;
import com.example.servicetemplate.products.application.exception.InvalidProductQueryException;
import com.example.servicetemplate.products.application.exception.ProductNotFoundException;
import com.example.servicetemplate.products.application.exception.StaleProductVersionException;
import com.example.servicetemplate.products.domain.exception.InvalidProductException;
import com.example.servicetemplate.products.infrastructure.adapter.in.rest.exception.enums.ProductErrorCodeEnum;
import com.example.servicetemplate.shared.infrastructure.adapter.in.web.exception.dto.ValidationErrorRes;
import com.example.servicetemplate.shared.infrastructure.adapter.in.web.exception.enums.CommonErrorCodeEnum;

import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@Order(Ordered.HIGHEST_PRECEDENCE)
@RestControllerAdvice(basePackages = "com.example.servicetemplate.products.infrastructure.adapter.in.rest")
class ProductExceptionHandler {
    @ExceptionHandler(ProductNotFoundException.class)
    ProblemDetail handleNotFound(ProductNotFoundException exception) {
        return problem(HttpStatus.NOT_FOUND, exception.getMessage(), ProductErrorCodeEnum.PRODUCT_NOT_FOUND);
    }

    // Report the SKU conflict without exposing persistence details.
    @ExceptionHandler(DuplicateProductSkuException.class)
    ProblemDetail handleDuplicateSku(DuplicateProductSkuException exception) {
        return problem(HttpStatus.CONFLICT, exception.getMessage(), ProductErrorCodeEnum.DUPLICATE_PRODUCT_SKU);
    }

    @ExceptionHandler(StaleProductVersionException.class)
    ProblemDetail handleConcurrentUpdate(StaleProductVersionException exception) {
        return problem(
                HttpStatus.CONFLICT,
                "The product was changed by another request. Read it again and retry.",
                ProductErrorCodeEnum.PRODUCT_CONCURRENT_UPDATE
        );
    }

    @ExceptionHandler(InvalidProductException.class)
    ProblemDetail handleInvalidProduct(InvalidProductException exception) {
        return invalid(exception.getField(), exception.getMessage());
    }

    @ExceptionHandler(InvalidProductQueryException.class)
    ProblemDetail handleInvalidQuery(InvalidProductQueryException exception) {
        return invalid(exception.getField(), exception.getMessage());
    }

    private static ProblemDetail invalid(String field, String message) {
        var problem = problem(HttpStatus.BAD_REQUEST, "Invalid request content.", CommonErrorCodeEnum.VALIDATION_ERROR);
        problem.setProperty("errors", List.of(new ValidationErrorRes(field, message)));
        return problem;
    }

    private static ProblemDetail problem(HttpStatus status, String detail, Enum<?> code) {
        var problem = ProblemDetail.forStatusAndDetail(status, detail);
        problem.setProperty("code", code.name());
        return problem;
    }
}
